package com.ascon.automation.console;

import com.ascon.automation.core.BrowserInfo;
import com.ascon.automation.core.ExecutionManager;
import com.ascon.automation.core.ResultCollector;
import com.ascon.automation.models.TestCaseResult;
import com.ascon.automation.models.TestStatus;
import com.ascon.automation.models.TestStep;
import com.ascon.automation.models.TestType;
import com.ascon.automation.reporting.ReportManager;
import com.ascon.automation.utils.BrowserDiagnostics;
import com.ascon.automation.utils.ScreenshotManager;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.microsoft.playwright.*;
import com.microsoft.playwright.options.ServiceWorkerPolicy;
import com.microsoft.playwright.options.LoadState;
import com.microsoft.playwright.options.WaitUntilState;

import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

public final class WebsiteChecks {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final int MAX_PAGES = 6;
    private static final int NAVIGATION_TIMEOUT = 12000;
    private static final String REDIRECT_HEADER = "x-qa-studio-location";

    private static final String READ_PAGE = """
            () => {
              const visible = element => Boolean(element.getClientRects().length)
                  && getComputedStyle(element).visibility === 'visible';
              const text = value => (value || '').replace(/\\s+/g, ' ').trim().slice(0, 160);
              const heading = [...document.querySelectorAll('h1, h2')]
                  .filter(visible).map(el => text(el.textContent)).find(Boolean) || '';
              const fields = [...document.querySelectorAll('form input, form select, form textarea')]
                  .filter(el => visible(el) && !['hidden','submit','reset','button'].includes(el.type))
                  .map(el => text(el.getAttribute('aria-label') || el.labels?.[0]?.textContent
                       || el.getAttribute('placeholder') || el.name)).filter(Boolean);
              const links = [...document.querySelectorAll('nav a[href], [role="navigation"] a[href], a[href]')]
                  .filter(visible)
                  .sort((a,b) => Number(Boolean(b.closest('nav,[role="navigation"]')))
                      - Number(Boolean(a.closest('nav,[role="navigation"]'))))
                  .slice(0, 60).map(el => ({url:el.href, label:text(el.textContent) || el.href}));
              return {title:text(document.title), heading, fields:[...new Set(fields)].slice(0, 12), links};
            }
            """;

    private enum Check { PAGE, TITLE, HEADING, FIELD, LINK }

    private record TestCase(String id, String module, String url, Check kind, String title,
                            String action, String expected, String value) {}

    private record Plan(String url, List<TestCase> cases, List<String> notes) {}

    private record Job(String url, String planFile, List<String> caseIds, boolean ignoreHttpsErrors) {}

    private record Outcome(boolean passed, String actual) {}

    private WebsiteChecks() {}

    public static void main(String[] args) throws Exception {
        Path jobFile = Path.of(System.getProperty("qa.studio.job"));
        Job job = JSON.readValue(jobFile.toFile(), Job.class);
        URI target = webAddress(job.url());
        try (Playwright playwright = Playwright.create();
             Browser browser = playwright.chromium().launch();
             BrowserContext context = browser.newContext(new Browser.NewContextOptions()
                     .setIgnoreHTTPSErrors(job.ignoreHttpsErrors())
                     .setServiceWorkers(ServiceWorkerPolicy.BLOCK)
                     .setAcceptDownloads(false)
                     .setViewportSize(1440, 900))) {
            BrowserInfo.record("chromium", browser.version());
            context.route("**/*", route -> loadReadOnly(route, target));
            context.routeWebSocket("**/*", WebSocketRoute::close);
            Page page = context.newPage();
            if (job.caseIds() == null) {
                Plan plan = discover(page, target);
                JSON.writerWithDefaultPrettyPrinter().writeValue(Path.of(job.planFile()).toFile(), plan);
                System.out.println("[DISCOVERY] " + plan.cases().size() + " test cases drafted");
            } else {
                Plan plan = JSON.readValue(Path.of(job.planFile()).toFile(), Plan.class);
                run(page, target, plan, new HashSet<>(job.caseIds()));
            }
        }
    }

    private static Plan discover(Page page, URI target) throws Exception {
        Queue<URI> pending = new ArrayDeque<>();
        Set<URI> visited = new HashSet<>();
        Set<String> modules = new HashSet<>();
        List<TestCase> cases = new ArrayList<>();
        List<String> notes = new ArrayList<>();
        pending.add(target);
        while (!pending.isEmpty() && visited.size() < MAX_PAGES) {
            URI url = pending.remove();
            if (!visited.add(url)) continue;
            System.out.println("[DISCOVERY] Inspecting " + url);
            try {
                int status = open(page, target, url);
                if (status >= 400) throw new IllegalStateException("HTTP " + status);
                URI actualUrl = webAddress(page.url());
                if (!actualUrl.equals(url) && !visited.add(actualUrl)) continue;

                JsonNode view = inspect(page);
                String path = actualUrl.getPath();
                if (path.isBlank()) path = "/";
                String heading = view.path("heading").asText();
                String title = view.path("title").asText();
                String module = heading.isBlank() ? title : heading;
                if (module.isBlank()) module = path;
                if (!modules.add(module)) {
                    module += " · " + path;
                    if (!modules.add(module)) module += " · " + visited.size();
                }

                addCase(cases, module, actualUrl, Check.PAGE, "Page view loads",
                        "Open " + path, "The page returns a successful HTTP response", "");
                String expectedHeading = heading.isBlank()
                        ? "A primary page heading is visible" : "Heading matches “" + heading + "”";
                addCase(cases, module, actualUrl, Check.HEADING, "Page heading name",
                        "Read the primary visible heading", expectedHeading, heading);

                for (JsonNode link : view.path("links")) {
                    URI destination = addressOrNull(link.path("url").asText());
                    if (destination == null || !sameOrigin(target, destination) || destination.equals(actualUrl)) continue;
                    if (!isNavigation(destination)) continue;
                    if (pending.size() < MAX_PAGES * 2 && !visited.contains(destination)
                            && !pending.contains(destination)) pending.add(destination);
                }
            } catch (PlaywrightException | IllegalArgumentException | IllegalStateException failure) {
                if (cases.isEmpty()) {
                    throw new IllegalStateException("The target page could not be inspected. " + firstLine(failure), failure);
                }
                notes.add("Could not inspect " + url.getPath() + " · " + firstLine(failure));
            }
        }
        return new Plan(target.toString(), cases, notes);
    }

    private static void addCase(List<TestCase> cases, String module, URI url, Check kind,
                                String title, String action, String expected, String value) {
        cases.add(new TestCase("WEB-%03d".formatted(cases.size() + 1), module, url.toString(),
                kind, title, action, expected, value));
    }

    private static void run(Page page, URI target, Plan plan, Set<String> selected) throws Exception {
        List<TestCase> cases = plan.cases().stream().filter(test -> selected.contains(test.id())).toList();
        if (cases.isEmpty() || cases.size() != selected.size()) {
            throw new IllegalArgumentException("Select one or more cases from the generated plan.");
        }
        ExecutionManager.initialize();
        Set<String> capturedPages = new HashSet<>();
        for (TestCase test : cases) {
            LocalDateTime start = LocalDateTime.now();
            if (ExecutionManager.shouldSkipRemaining()) {
                recordResult(test, start, TestStatus.SKIP, ExecutionManager.SKIP_REMAINING_REASON, "", "");
                continue;
            }
            Throwable failure = null;
            Outcome outcome;
            String diagnosticsPath = "";
            String screenshot = "";
            BrowserDiagnostics diagnostics = BrowserDiagnostics.start(page, test.id());
            try {
                try {
                    outcome = verify(page, target, test);
                } catch (Exception exception) {
                    failure = exception;
                    outcome = new Outcome(false, firstLine(exception));
                }
                TestStatus status = outcome.passed() ? TestStatus.PASS : TestStatus.FAIL;
                if (diagnostics != null) diagnosticsPath = diagnostics.finish(failure, !outcome.passed());
                if (!outcome.passed() || capturedPages.add(test.url())) {
                    screenshot = ScreenshotManager.capture(page, test.id(), status);
                }
                recordResult(test, start, status, outcome.actual(), screenshot, diagnosticsPath);
            } finally {
                if (diagnostics != null) diagnostics.close();
            }
        }
        ExecutionManager.finish();
        ReportManager.generateAll();
        if (ResultCollector.getFailedCount() > 0) {
            throw new IllegalStateException(ResultCollector.getFailedCount() + " website check(s) failed.");
        }
    }

    private static void recordResult(TestCase test, LocalDateTime start, TestStatus status,
                                     String actual, String screenshot, String diagnosticsPath) {
        LocalDateTime end = LocalDateTime.now();
        var step = new TestStep(1, test.action(), test.expected(), actual, status, end);
        ResultCollector.addResult(new TestCaseResult(test.id(), test.module(), test.title(),
                TestType.FUNCTIONAL, "Target: " + test.url(), test.expected(), actual, status,
                start, end, Duration.between(start, end).toMillis(), screenshot,
                status == TestStatus.PASS ? "" : actual, List.of(step), diagnosticsPath));
    }

    private static Outcome verify(Page page, URI target, TestCase test) throws Exception {
        int status = open(page, target, webAddress(test.url()));
        if (status >= 400 || test.kind() == Check.PAGE) {
            return new Outcome(status < 400, "Page responded with HTTP " + status);
        }

        JsonNode view = inspect(page);
        return switch (test.kind()) {
            case TITLE, HEADING -> {
                String actual = view.path(test.kind() == Check.TITLE ? "title" : "heading").asText();
                boolean matches = !actual.isBlank() && (test.value().isBlank() || test.value().equals(actual));
                yield new Outcome(matches, actual.isBlank() ? "No matching text displayed" : actual);
            }
            case FIELD -> {
                boolean found = false;
                for (JsonNode field : view.path("fields")) found |= test.value().equals(field.asText());
                yield new Outcome(found, found ? "Form field is visible" : "Expected form field is missing");
            }
            case LINK -> {
                boolean found = false;
                for (JsonNode link : view.path("links")) found |= test.value().equals(link.path("url").asText());
                yield new Outcome(found, found ? "Navigation link is visible" : "Expected navigation link is missing");
            }
            case PAGE -> throw new IllegalStateException("Page response was already checked.");
        };
    }

    private static JsonNode inspect(Page page) {
        return JSON.valueToTree(page.evaluate(READ_PAGE));
    }

    private static int open(Page page, URI target, URI url) {
        URI next = url;
        for (int redirects = 0; redirects <= 4; redirects++) {
            if (!sameOrigin(target, next)) {
                throw new IllegalArgumentException("The page redirects to another origin. Scan the final URL directly.");
            }
            Response response = page.navigate(next.toString(), new Page.NavigateOptions()
                    .setWaitUntil(WaitUntilState.DOMCONTENTLOADED).setTimeout(NAVIGATION_TIMEOUT));
            if (response == null) return 200;
            String location = response.headerValue(REDIRECT_HEADER);
            if (location == null) {
                if (response.ok()) {
                    try {
                        page.waitForLoadState(LoadState.LOAD, new Page.WaitForLoadStateOptions().setTimeout(2500));
                    } catch (TimeoutError ignored) {
                        // Some apps keep loading secondary resources after the page is usable.
                    }
                }
                return response.status();
            }
            next = webAddress(next.resolve(location).toString());
        }
        throw new IllegalStateException("The page exceeded the redirect limit.");
    }

    private static void loadReadOnly(Route route, URI target) {
        Request request = route.request();
        URI address = addressOrNull(request.url());
        if (address == null || !sameOrigin(target, address)
                || !Set.of("GET", "HEAD").contains(request.method())) {
            route.abort();
            return;
        }
        APIResponse response;
        try {
            response = route.fetch(new Route.FetchOptions().setMaxRedirects(0).setTimeout(NAVIGATION_TIMEOUT - 1000));
        } catch (PlaywrightException failure) {
            route.abort();
            return;
        }
        try {
            String location = response.headers().get("location");
            if (location != null && response.status() >= 300 && response.status() < 400) {
                route.fulfill(new Route.FulfillOptions().setStatus(409)
                        .setHeaders(Map.of(REDIRECT_HEADER, location)).setBody("Redirect requires a new request"));
            } else {
                route.fulfill(new Route.FulfillOptions().setResponse(response));
            }
        } finally {
            response.dispose();
        }
    }

    private static URI addressOrNull(String url) {
        try {
            return webAddress(url);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static URI webAddress(String url) {
        URI address = URI.create(url).normalize();
        if (!Set.of("http", "https").contains(Objects.toString(address.getScheme(), ""))
                || address.getHost() == null || address.getUserInfo() != null) {
            throw new IllegalArgumentException("Enter an HTTP or HTTPS address without embedded credentials.");
        }
        return address;
    }

    private static boolean sameOrigin(URI first, URI second) {
        return first.getScheme().equals(second.getScheme())
                && first.getHost().equalsIgnoreCase(second.getHost())
                && port(first) == port(second);
    }

    private static int port(URI url) {
        if (url.getPort() >= 0) return url.getPort();
        return url.getScheme().equals("https") ? 443 : 80;
    }

    private static boolean isNavigation(URI destination) {
        String path = destination.getPath().toLowerCase(Locale.ROOT);
        return destination.getQuery() == null
                && !path.matches(".*(?:delete|remove|logout|sign[-_]?out|download).*")
                && (!path.matches(".*\\.[a-z0-9]{2,6}$") || path.matches(".*\\.(?:html?|php|aspx?)$"));
    }

    private static String firstLine(Throwable error) {
        String message = Objects.toString(error.getMessage(), error.getClass().getSimpleName());
        return message.lines().map(String::strip).filter(text -> !text.isBlank())
                .findFirst().orElse(error.getClass().getSimpleName());
    }
}
