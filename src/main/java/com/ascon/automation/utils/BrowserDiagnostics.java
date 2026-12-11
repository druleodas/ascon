package com.ascon.automation.utils;

import com.ascon.automation.config.ConfigManager;
import com.ascon.automation.core.ExecutionManager;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.microsoft.playwright.*;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.BufferedWriter;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.UUID;
import java.util.function.Consumer;

public final class BrowserDiagnostics implements AutoCloseable {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final int PREVIEW_ROWS = 12;

    private record Event(String time, String category, String detail) {}

    private final Page page;
    private final Path directory;
    private final BufferedWriter log;
    private final ArrayDeque<Event> console = new ArrayDeque<>();
    private final ArrayDeque<Event> network = new ArrayDeque<>();
    private boolean writeFailed;
    private boolean browserError;

    private final Consumer<ConsoleMessage> onConsole = message ->
            record(console, "console." + message.type(), message.text());
    private final Consumer<String> onError = message -> {
        browserError = true;
        record(console, "page.error", message);
    };
    private final Consumer<Request> onRequest = request ->
            record(network, "request", request.method() + " " + url(request.url()));
    private final Consumer<Response> onResponse = response -> {
        browserError |= response.status() >= 500;
        record(network, "response", response.status() + " "
                + response.request().method() + " " + url(response.url()));
    };
    private final Consumer<Request> onFailure = request ->
            record(network, "request.failed", request.method() + " " + url(request.url())
                    + " " + request.failure());

    private BrowserDiagnostics(Page page, Path directory) throws IOException {
        this.page = page;
        this.directory = directory;
        Files.createDirectories(directory);
        log = Files.newBufferedWriter(directory.resolve("browser.jsonl"));
        page.onConsoleMessage(onConsole);
        page.onPageError(onError);
        page.onRequest(onRequest);
        page.onResponse(onResponse);
        page.onRequestFailed(onFailure);
    }

    public static BrowserDiagnostics start(Page page, String caseId) {
        Path run = ExecutionManager.getExecutionDirectory();
        if (page == null || page.isClosed() || run == null) return null;
        String name = caseId.replaceAll("[^A-Za-z0-9_-]", "_");
        try {
            return new BrowserDiagnostics(page, run.resolve("logs/browser")
                    .resolve(name + "-" + UUID.randomUUID()));
        } catch (IOException e) {
            System.err.println("[DIAGNOSTICS] Could not open browser evidence: " + e.getClass().getSimpleName());
            return null;
        }
    }

    private void record(ArrayDeque<Event> preview, String category, String detail) {
        Event event = new Event(Instant.now().toString(), category, safeText(detail, preview == console));
        if (preview.size() == PREVIEW_ROWS) preview.removeFirst();
        preview.addLast(event);
        if (writeFailed) return;

        try {
            log.write(JSON.writeValueAsString(event));
            log.newLine();
            log.flush();
        } catch (IOException e) {
            writeFailed = true;
            System.err.println("[DIAGNOSTICS] Browser log could not be written: " + e.getClass().getSimpleName());
        }
    }

    public String finish(Throwable failure, boolean failed) {
        if (failure != null) {
            record(console, "test.exception", failure.getClass().getName());
            for (StackTraceElement frame : failure.getStackTrace()) {
                if (frame.getClassName().startsWith("com.ascon.automation.")) {
                    record(console, "test.stack", frame.toString());
                }
            }
        }
        if (failed || browserError) {
            try {
                savePreview();
            } catch (IOException e) {
                System.err.println("[DIAGNOSTICS] Browser preview could not be saved: " + e.getClass().getSimpleName());
            }
        }
        return ExecutionManager.getExecutionDirectory().relativize(directory).toString().replace('\\', '/');
    }

    private void savePreview() throws IOException {
        int width = 1280;
        int rowHeight = 23;
        int rows = Math.max(1, console.size()) + Math.max(1, network.size());
        BufferedImage image = new BufferedImage(width,
                120 + rowHeight * (rows + 2), BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.setColor(new Color(245, 248, 252));
            graphics.fillRect(0, 0, width, image.getHeight());
            graphics.setColor(new Color(16, 33, 59));
            graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 23));
            graphics.drawString("Browser console and network evidence", 24, 34);
            graphics.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
            graphics.drawString("Recent events in UTC. Full captured timeline in browser.jsonl.", 24, 58);
            int y = drawEvents(graphics, "Console", console, 92, rowHeight);
            drawEvents(graphics, "Network", network, y + 16, rowHeight);
        } finally {
            graphics.dispose();
        }
        ImageIO.write(image, "png", directory.resolve("browser-evidence.png").toFile());
    }

    private int drawEvents(Graphics2D graphics, String title, ArrayDeque<Event> events,
                           int y, int rowHeight) {
        graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        graphics.drawString(title, 24, y);
        graphics.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        y += rowHeight;
        if (events.isEmpty()) {
            graphics.drawString("No events captured", 24, y);
            return y + rowHeight;
        }
        for (Event event : events) {
            String line = event.time() + "  " + event.category() + "  " + event.detail();
            if (line.length() > 150) line = line.substring(0, 147) + "...";
            graphics.drawString(line, 24, y);
            y += rowHeight;
        }
        return y;
    }

    private static String url(String value) {
        try {
            URI uri = URI.create(value);
            if (!"http".equals(uri.getScheme()) && !"https".equals(uri.getScheme())) {
                return "[non-HTTP URL]";
            }
            return uri.getScheme() + "://" + uri.getHost()
                    + (uri.getPort() == -1 ? "" : ":" + uri.getPort()) + uri.getRawPath();
        } catch (IllegalArgumentException e) {
            return "[invalid URL]";
        }
    }

    private static String safeText(String text, boolean redactUrls) {
        String sanitized = redactUrls ? text.replaceAll("(?i)https?://[^\\s]+", "[URL]") : text;
        sanitized = sanitized.replaceAll("(?i)\\bbearer\\s+[^,;\\s\"']+", "Bearer [redacted]");
        sanitized = sanitized.replaceAll(
                "(?i)((?:password|token|secret|authorization|cookie)[\"']?\\s*[:=]\\s*)"
                        + "(?:\"[^\"\\r\\n]*\"|'[^'\\r\\n]*'|[^,;\\s]+)",
                "$1[redacted]");
        sanitized = ConfigManager.redactCredentials(sanitized);
        String databasePassword = System.getenv("ASCON_DIAGNOSTICS_DB_PASSWORD");
        if (databasePassword != null && !databasePassword.isBlank()) sanitized = sanitized.replace(databasePassword, "[redacted]");
        sanitized = sanitized.replaceAll("\\s+", " ").trim();
        return sanitized.substring(0, Math.min(1000, sanitized.length()));
    }

    @Override
    public void close() {
        try {
            if (!page.isClosed()) {
                page.offConsoleMessage(onConsole);
                page.offPageError(onError);
                page.offRequest(onRequest);
                page.offResponse(onResponse);
                page.offRequestFailed(onFailure);
            }
        } finally {
            try {
                log.close();
            } catch (IOException e) {
                System.err.println("[DIAGNOSTICS] Browser log could not be closed: " + e.getClass().getSimpleName());
            }
        }
    }
}
