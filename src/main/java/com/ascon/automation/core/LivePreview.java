package com.ascon.automation.core;

import com.ascon.automation.pages.LoginPage;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.PlaywrightException;
import com.microsoft.playwright.options.BindingCallback;
import com.microsoft.playwright.options.ScreenshotType;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.concurrent.TimeUnit;

final class LivePreview {

    private static final String BINDING = "__asconCapturePreview";
    private static final long FRAME_INTERVAL = TimeUnit.MILLISECONDS.toNanos(750);

    private LivePreview() {
    }

    static void attach(Page page, Path file) {
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        LoginPage login = new LoginPage(page);
        var screenshot = new Page.ScreenshotOptions()
                .setPath(temporary)
                .setType(ScreenshotType.JPEG)
                .setQuality(65)
                .setTimeout(1000)
                .setMaskColor("#26342b")
                .setMask(List.of(login.getUsernameInput(), login.getPasswordInput(),
                        page.locator("input[type=password], input[autocomplete*=password i]")));

        // Playwright's synchronous Java API dispatches bindings on the test thread.
        page.exposeBinding(BINDING, new BindingCallback() {
            private long nextFrame = System.nanoTime();
            private boolean capturing;

            @Override
            public Object call(Source source, Object... arguments) {
                if (source.frame() != page.mainFrame() || capturing || System.nanoTime() - nextFrame < 0) {
                    return null;
                }
                capturing = true;
                try {
                    page.screenshot(screenshot);
                    Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                } catch (PlaywrightException | IOException ignored) {
                    // Navigation and teardown may interrupt a frame. Continue the test.
                } finally {
                    nextFrame = System.nanoTime() + FRAME_INTERVAL;
                    capturing = false;
                }
                return null;
            }
        });
        page.addInitScript("""
                if (window === window.top) {
                    const refreshPreview = async () => {
                        try { await window.__asconCapturePreview(); } catch {}
                        setTimeout(refreshPreview, 750);
                    };
                    setTimeout(refreshPreview, 150);
                }
                """);
    }
}
