package com.ascon.automation.reporting;

import com.ascon.automation.config.ConfigManager;
import com.ascon.automation.core.BrowserInfo;
import com.ascon.automation.core.ExecutionManager;
import com.ascon.automation.models.*;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.common.filespecification.PDComplexFileSpecification;
import org.apache.pdfbox.pdmodel.common.filespecification.PDEmbeddedFile;
import org.apache.pdfbox.pdmodel.font.*;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.pdmodel.interactive.action.PDActionGoTo;
import org.apache.pdfbox.pdmodel.interactive.annotation.PDAnnotationFileAttachment;
import org.apache.pdfbox.pdmodel.interactive.annotation.PDAnnotationLink;
import org.apache.pdfbox.pdmodel.interactive.annotation.PDBorderStyleDictionary;
import org.apache.pdfbox.pdmodel.interactive.documentnavigation.destination.PDPageXYZDestination;
import org.apache.pdfbox.pdmodel.interactive.documentnavigation.outline.PDDocumentOutline;
import org.apache.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem;

import java.awt.Color;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Executive PDF report.
 *
 * Layout:
 *  - Page 1+  : Executive summary (KPIs, overall result, coverage by type,
 *               module list with clickable rows, reading guide).
 *  - Per module: a dedicated page set with the module name in the header,
 *               its own summary, KPI cards, result bar, test-type breakdown,
 *               clickable test case rows, case details and screenshot evidence.
 *  - Bookmarks : flat list - Executive Summary + one entry per module.
 */
public class PdfReport implements ReportGenerator {

    /* ======================= PALETTE ======================= */

    private static final Color CHARCOAL = new Color(22, 27, 24);
    private static final Color AURORA_INK = new Color(23, 108, 72);
    private static final Color GREEN = new Color(22, 140, 85);
    private static final Color CRIMSON = new Color(197, 40, 79);
    private static final Color AMBER = new Color(146, 103, 34);
    private static final Color JADE = new Color(40, 131, 107);
    private static final Color PINE = new Color(83, 108, 94);
    private static final Color GRAY = new Color(86, 102, 95);
    private static final Color LIGHT = new Color(242, 246, 243);
    private static final Color BORDER = new Color(219, 230, 222);
    private static final Color AURORA = new Color(99, 230, 164);
    private static final Color SOFT_GRAY = new Color(195, 211, 202);

    private static final Color PASS_BG = new Color(225, 246, 235);
    private static final Color FAIL_BG = new Color(252, 231, 236);
    private static final Color SKIP_BG = new Color(255, 242, 217);
    private static final Color FAIL_ROW = new Color(255, 245, 248);

    private static final PDType1Font REGULAR =
            new PDType1Font(Standard14Fonts.FontName.HELVETICA);

    private static final PDType1Font BOLD =
            new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

    /* ======================= GEOMETRY ======================= */

    private static final float PAGE_WIDTH = PDRectangle.A4.getWidth();
    private static final float PAGE_HEIGHT = PDRectangle.A4.getHeight();

    private static final float MARGIN = 35;
    private static final float WIDTH = PAGE_WIDTH - 2 * MARGIN;
    private static final float BOTTOM = 50;
    private static final float CONTINUED_HEADER_HEIGHT = 30;
    private static final float HEADER_BODY_GAP = 26;
    private static final float SECTION_SPACE = 44;

    // Test case table column offsets (from left margin)
    private static final float COL_ID = 12;
    private static final float COL_SCENARIO = 112;
    private static final float COL_TYPE = WIDTH - 190;
    private static final float COL_TIME = WIDTH - 108;
    private static final float COL_RESULT = WIDTH - 50;

    // Summary table column positions (from left margin)
    private static final float S_NAME_W = 175;
    private static final float S_TOTAL = 205;   // centre
    private static final float S_PASS = 255;    // centre
    private static final float S_FAIL = 303;    // centre
    private static final float S_SKIP = 352;    // centre
    private static final float S_DIST = 395;    // left
    private static final float S_DIST_W = 70;

    private static final String SUMMARY_KEY = "__summary__";
    private static final int LOG_PREVIEW_EVENTS = 3;
    private static final ObjectMapper JSON = new ObjectMapper();

    private enum Mode { COVER, MODULE, CONTINUED }

    /* ======================= MODELS ======================= */

    private record Counts(long total, long pass, long fail,
                          long skip, long millis) {

        static Counts of(List<TestCaseResult> list) {
            long p = 0, f = 0, s = 0, m = 0;
            for (TestCaseResult r : list) {
                switch (r.status()) {
                    case PASS -> p++;
                    case FAIL -> f++;
                    case SKIP -> s++;
                }
                m += r.durationMillis();
            }
            return new Counts(list.size(), p, f, s, m);
        }

        double rate() {
            return total == 0 ? 0 : pass * 100.0 / total;
        }
    }

    private record Row(String name, long total, long pass,
                       long fail, long skip, double rate) { }

    private record Anchor(PDPage page, float top) { }

    private record CaseRow(TestCaseResult result, PDPage page, PDRectangle bounds) { }

    private record Link(PDPage page, PDRectangle bounds, String target, String description) { }

    private record BrowserEvidence(Path log, List<String> events, PDImageXObject snapshot,
                                   float snapshotWidth, float snapshotHeight) {
        float height() {
            return 27 + events.size() * 11 + (snapshot == null ? 0 : 17 + snapshotHeight);
        }
    }

    private record Verdict(String label, Color color) { }

    /* ======================= STATE ======================= */

    private PDDocument document;
    private PDPageContentStream stream;
    private PDPage page;
    private float y;

    private PDDocumentOutline outline;
    private final List<Link> links = new ArrayList<>();
    private final Map<String, Anchor> anchors = new HashMap<>();
    private final Map<String, PDComplexFileSpecification> browserLogs = new TreeMap<>();

    private String currentModule;
    private Counts currentCounts;

    /* ======================= ENTRY POINT ======================= */

    @Override
    public void generate(
            Path directory,
            List<TestCaseResult> results) throws Exception {

        Path file = directory.resolve("Ascon-Test-Report.pdf");

        links.clear();
        anchors.clear();
        browserLogs.clear();
        currentModule = null;
        currentCounts = null;

        try (PDDocument doc = new PDDocument()) {

            document = doc;
            outline = new PDDocumentOutline();

            try {

                newPage(Mode.COVER);

                anchors.put(SUMMARY_KEY, new Anchor(page, PAGE_HEIGHT));
                bookmark("Executive Summary", page, PAGE_HEIGHT, CHARCOAL, true);

                summaryPage(results);

                modulePages(directory, results);

            } finally {

                if (stream != null) {
                    stream.close();
                    stream = null;
                }
            }

            finishDocument();

            doc.save(file.toFile());
        }

        System.out.println("[REPORT] Executive PDF: " + file);
    }

    /* ======================= EXECUTIVE SUMMARY ======================= */

    private void summaryPage(List<TestCaseResult> results)
            throws IOException {

        Counts all = Counts.of(results);
        Map<String, List<TestCaseResult>> modules = groupByModule(results);

        section("Summary at a glance", CHARCOAL);

        paragraph(describe(all, modules.size(), true), 9.5f, CHARCOAL);
        y -= 4;

        kpis(all, true);
        resultPanel(all, "Overall result");
        attention(modules);

        ensureSpace(120);
        section("Test coverage by type", CHARCOAL);
        summaryTable("Test type", typeRows(results), false);

        y -= 18;
        ensureSpace(110);
        section("Results by module", CHARCOAL);

        text("Select a module name to jump to its detailed results. "
                        + "The bookmarks panel on the left lists the same modules.",
                MARGIN, y + 4, 8, REGULAR, GRAY);
        y -= 10;

        List<Row> moduleRows = new ArrayList<>();
        for (var e : modules.entrySet()) {
            Counts c = Counts.of(e.getValue());
            moduleRows.add(new Row(e.getKey(), c.total(), c.pass(),
                    c.fail(), c.skip(), c.rate()));
        }
        summaryTable("Module", moduleRows, true);

        y -= 22;
        readingGuide();
    }

    private List<Row> typeRows(List<TestCaseResult> list) {

        List<Row> rows = new ArrayList<>();

        for (var entry : TestCoverage.summarize(list).entrySet()) {
            var c = entry.getValue();
            rows.add(new Row(entry.getKey().getDisplayName(),
                    c.total(), c.passed(), c.failed(),
                    c.skipped(), c.rate()));
        }

        return rows;
    }

    private String describe(Counts c, int modules, boolean overall) {

        if (c.total() == 0) {
            return "No test results were recorded.";
        }

        if (overall) {
            return String.format(Locale.ROOT,
                    "%d test cases were executed across %d module%s. "
                            + "%d passed, %d failed and %d were skipped, "
                            + "giving an overall pass rate of %.1f%%. "
                            + "Total execution time was %s.",
                    c.total(), modules, modules == 1 ? "" : "s",
                    c.pass(), c.fail(), c.skip(), c.rate(),
                    formatRunTime(c.millis()));
        }

        return String.format(Locale.ROOT,
                "%d test case%s executed in this module: "
                        + "%d passed, %d failed and %d skipped, "
                        + "giving a pass rate of %.1f%%. "
                        + "Execution time was %s.",
                c.total(), c.total() == 1 ? " was" : "s were",
                c.pass(), c.fail(), c.skip(), c.rate(),
                formatMillis(c.millis()));
    }

    private void kpis(Counts c, boolean overall) throws IOException {

        ensureSpace(50);

        String[] labels = {"Total tests", "Passed", "Failed",
                "Skipped", "Pass rate", overall ? "Run time" : "Duration"};

        String[] values = {
                Long.toString(c.total()),
                Long.toString(c.pass()),
                Long.toString(c.fail()),
                Long.toString(c.skip()),
                String.format(Locale.ROOT, "%.1f%%", c.rate()),
                overall ? formatRunTime(c.millis())
                        : formatMillis(c.millis())};

        Color[] colors = {AURORA_INK, GREEN, CRIMSON, AMBER, JADE, PINE};

        float gap = 6;
        float w = (WIDTH - 5 * gap) / 6;
        float h = 35;

        for (int i = 0; i < 6; i++) {

            float x = MARGIN + i * (w + gap);

            // card with a coloured left accent
            roundRect(x, y - h, w, h, 5, colors[i]);
            roundRect(x + 3, y - h, w - 3, h, 5, LIGHT);

            text(labels[i].toUpperCase(Locale.ROOT),
                    x + 9, y - 12, 7, BOLD, GRAY);
            text(values[i], x + 9, y - 27, 12, BOLD, colors[i]);
        }

        y -= h + 14;
    }

    private Verdict verdict(Counts c) {

        if (c.total() == 0) return new Verdict("No data", GRAY);
        if (c.fail() == 0 && c.skip() == 0)
            return new Verdict("All tests passed", GREEN);
        if (c.rate() >= 90) return new Verdict("Healthy", GREEN);
        if (c.rate() >= 70) return new Verdict("Needs attention", AMBER);
        return new Verdict("Critical", CRIMSON);
    }

    private void resultPanel(Counts c, String title) throws IOException {

        Verdict v = verdict(c);

        ensureSpace(70);

        text(title, MARGIN, y, 10, BOLD, CHARCOAL);
        textRight("Status: " + v.label(), PAGE_WIDTH - MARGIN,
                y, 10, BOLD, v.color());

        y -= 12;

        stackBar(MARGIN, y - 8, WIDTH, 8, c.pass(), c.fail(),
                c.skip(), c.total());

        y -= 8 + 16;

        legend(MARGIN, "Passed", c.pass(), c.total(), GREEN);
        legend(MARGIN + 160, "Failed", c.fail(), c.total(), CRIMSON);
        legend(MARGIN + 320, "Skipped", c.skip(), c.total(), AMBER);

        y -= 24;
    }

    private void legend(float x, String label, long value,
                        long total, Color color) throws IOException {

        roundRect(x, y - 1, 7, 7, 2, color);

        double pct = total == 0 ? 0 : value * 100.0 / total;

        text(String.format(Locale.ROOT, "%s: %d (%.1f%%)",
                label, value, pct), x + 13, y, 9, REGULAR, CHARCOAL);
    }

    private void attention(Map<String, List<TestCaseResult>> modules)
            throws IOException {

        if (modules.isEmpty()) return;

        List<String> failing = new ArrayList<>();
        List<String> skipping = new ArrayList<>();

        for (var e : modules.entrySet()) {

            Counts c = Counts.of(e.getValue());

            if (c.fail() > 0) {
                failing.add(e.getKey() + " (" + c.fail()
                        + " failed of " + c.total() + ")");
            }
            if (c.skip() > 0) {
                skipping.add(e.getKey() + " (" + c.skip()
                        + " skipped of " + c.total() + ")");
            }
        }

        if (failing.isEmpty() && skipping.isEmpty()) {
            callout("No issues found",
                    "Every test case in every module passed.",
                    PASS_BG, GREEN);
            return;
        }

        if (!failing.isEmpty()) {
            callout("Attention required",
                    "Failed tests were found in: "
                            + String.join("; ", failing)
                            + ". Open the module to see expected and actual results.",
                    FAIL_BG, CRIMSON);
        }

        if (!skipping.isEmpty()) {
            callout("Review recommended",
                    "Some tests were not executed in: "
                            + String.join("; ", skipping) + ".",
                    SKIP_BG, AMBER);
        }
    }

    private void callout(String title, String body,
                         Color bg, Color accent) throws IOException {

        List<String> lines = wrap(body, REGULAR, 9, WIDTH - 34);

        float h = 28 + lines.size() * 12;

        ensureSpace(h + 14);

        rectangle(MARGIN, y - h, WIDTH, h, bg);
        rectangle(MARGIN, y - h, 3, h, accent);

        text(title, MARGIN + 14, y - 16, 9.5f, BOLD, accent);

        float line = y - 30;
        for (String s : lines) {
            text(s, MARGIN + 14, line, 9, REGULAR, CHARCOAL);
            line -= 12;
        }

        y -= h + 14;
    }

    private void readingGuide() throws IOException {

        ensureSpace(110);

        section("How to read this report", CHARCOAL);

        TestStatus[] statuses = {TestStatus.PASS, TestStatus.FAIL, TestStatus.SKIP};

        String[] meaning = {
                "The application behaved as expected.",
                "The actual result differed from the expected result. "
                        + "Open the test case for details.",
                "The test was not executed (for example it was disabled "
                        + "or blocked by an earlier step)."};

        for (int i = 0; i < statuses.length; i++) {

            ensureSpace(20);

            pill(statuses[i], MARGIN + 2, y);
            text(meaning[i], MARGIN + 60, y, 9, REGULAR, CHARCOAL);

            y -= 20;
        }
    }

    /* ======================= SUMMARY TABLE ======================= */

    private void summaryHeader(String first) throws IOException {

        ensureSpace(34);

        rectangle(MARGIN, y - 24, WIDTH, 24, CHARCOAL);

        text(first, MARGIN + 10, y - 16, 8.5f, BOLD, Color.WHITE);
        textCenter("Total", MARGIN + S_TOTAL, y - 16, 8.5f, BOLD, Color.WHITE);
        textCenter("Passed", MARGIN + S_PASS, y - 16, 8.5f, BOLD, Color.WHITE);
        textCenter("Failed", MARGIN + S_FAIL, y - 16, 8.5f, BOLD, Color.WHITE);
        textCenter("Skipped", MARGIN + S_SKIP, y - 16, 8.5f, BOLD, Color.WHITE);
        text("Distribution", MARGIN + S_DIST, y - 16, 8.5f, BOLD, Color.WHITE);
        textRight("Rate", MARGIN + WIDTH - 10, y - 16, 8.5f, BOLD, Color.WHITE);

        y -= 24;
    }

    private void summaryTable(String first, List<Row> rows,
                              boolean linked) throws IOException {

        summaryHeader(first);

        int i = 0;

        for (Row r : rows) {

            if (y - 24 < BOTTOM) {
                newPage(Mode.CONTINUED);
                summaryHeader(first);
            }

            rectangle(MARGIN, y - 24, WIDTH, 24,
                    i++ % 2 == 0 ? Color.WHITE : LIGHT);
            rectangle(MARGIN, y - 24, WIDTH, 0.5f, BORDER);

            String name = wrap(r.name(), BOLD, 9, S_NAME_W).get(0);

            text(name, MARGIN + 10, y - 16, 9, BOLD, linked ? AURORA_INK : CHARCOAL);

            textCenter(Long.toString(r.total()), MARGIN + S_TOTAL,
                    y - 16, 9, REGULAR, CHARCOAL);
            textCenter(Long.toString(r.pass()), MARGIN + S_PASS,
                    y - 16, 9, BOLD, GREEN);
            textCenter(Long.toString(r.fail()), MARGIN + S_FAIL,
                    y - 16, 9, BOLD, r.fail() > 0 ? CRIMSON : GRAY);
            textCenter(Long.toString(r.skip()), MARGIN + S_SKIP,
                    y - 16, 9, BOLD, r.skip() > 0 ? AMBER : GRAY);

            stackBar(MARGIN + S_DIST, y - 16, S_DIST_W, 6,
                    r.pass(), r.fail(), r.skip(), r.total());

            textRight(String.format(Locale.ROOT, "%.1f%%", r.rate()),
                    MARGIN + WIDTH - 10, y - 16, 9, BOLD,
                    rateColor(r.rate()));

            if (linked) {
                links.add(new Link(page, new PDRectangle(MARGIN, y - 24, WIDTH, 24),
                        "module/" + r.name(), "Open " + r.name() + " results"));
            }

            y -= 24;
        }

        rectangle(MARGIN, y, WIDTH, 0.8f, SOFT_GRAY);
    }

    /* ======================= MODULE SECTIONS ======================= */

    private void modulePages(Path directory, List<TestCaseResult> results)
            throws IOException {

        for (var entry : groupByModule(results).entrySet()) {

            String module = entry.getKey();
            List<TestCaseResult> list = entry.getValue();
            Counts c = Counts.of(list);

            currentModule = module;
            currentCounts = c;

            newPage(Mode.MODULE);

            anchors.put("module/" + module, new Anchor(page, PAGE_HEIGHT));

            bookmark(module + "  (" + c.total() + " tests"
                            + (c.fail() > 0 ? ", " + c.fail() + " failed" : "")
                            + ")",
                    page, PAGE_HEIGHT, c.fail() > 0 ? CRIMSON : null, false);

            moduleSummary(c, list);

            caseDetails(directory, caseTable(list));
        }

        currentModule = null;
        currentCounts = null;
    }

    private void moduleSummary(Counts c, List<TestCaseResult> list)
            throws IOException {

        section("Module summary", CHARCOAL);

        paragraph(describe(c, 1, false), 9.5f, CHARCOAL);
        y -= 4;

        kpis(c, false);
        resultPanel(c, "Module result");

        ensureSpace(120);
        section("Test type breakdown", CHARCOAL);
        summaryTable("Test type", typeRows(list), false);

        y -= 22;
        ensureSpace(120);
        section("Test case results", CHARCOAL);
        text("Select a test case to view its details, screenshot, and browser diagnostics.",
                MARGIN, y + 4, 8, REGULAR, GRAY);
        y -= 10;
    }

    private void caseTableHeader() throws IOException {

        ensureSpace(34);

        rectangle(MARGIN, y - 24, WIDTH, 24, CHARCOAL);

        text("Test case ID", MARGIN + COL_ID, y - 16, 8.5f, BOLD, Color.WHITE);
        text("Scenario", MARGIN + COL_SCENARIO, y - 16, 8.5f, BOLD, Color.WHITE);
        text("Type", MARGIN + COL_TYPE, y - 16, 8.5f, BOLD, Color.WHITE);
        text("Time", MARGIN + COL_TIME, y - 16, 8.5f, BOLD, Color.WHITE);
        text("Result", MARGIN + COL_RESULT, y - 16, 8.5f, BOLD, Color.WHITE);

        y -= 24;
    }

    private List<CaseRow> caseTable(List<TestCaseResult> list) throws IOException {

        caseTableHeader();

        List<CaseRow> rows = new ArrayList<>();

        float scenarioWidth = COL_TYPE - COL_SCENARIO - 10;
        float typeWidth = COL_TIME - COL_TYPE - 6;
        float idWidth = COL_SCENARIO - COL_ID - 8;

        int index = 0;

        for (TestCaseResult result : list) {

            List<String> scenario = wrap(result.scenario(),
                    REGULAR, 9, scenarioWidth);

            List<String> ids = wrap(result.testCaseId(),
                    BOLD, 8.5f, idWidth);

            List<String> types = wrap(
                    result.testType().getDisplayName(),
                    REGULAR, 8, typeWidth);

            int lines = Math.max(scenario.size(),
                    Math.max(ids.size(), types.size()));

            float rowHeight = Math.max(26, lines * 12 + 14);

            if (y - rowHeight < BOTTOM) {
                newPage(Mode.CONTINUED);
                caseTableHeader();
            }

            Color rowBg = result.status() == TestStatus.FAIL
                    ? FAIL_ROW
                    : (index % 2 == 0 ? Color.WHITE : LIGHT);
            index++;

            rectangle(MARGIN, y - rowHeight, WIDTH, rowHeight, rowBg);
            rectangle(MARGIN, y - rowHeight, WIDTH, 0.5f, BORDER);
            rectangle(MARGIN, y - rowHeight, 3, rowHeight,
                    statusColor(result.status()));

            float line = y - 17;
            for (String id : ids) {
                text(id, MARGIN + COL_ID, line, 8.5f, BOLD, AURORA_INK);
                line -= 12;
            }

            line = y - 17;
            for (String s : scenario) {
                text(s, MARGIN + COL_SCENARIO, line, 9, REGULAR, CHARCOAL);
                line -= 12;
            }

            line = y - 17;
            for (String t : types) {
                text(t, MARGIN + COL_TYPE, line, 8, REGULAR, GRAY);
                line -= 12;
            }

            text(formatMillis(result.durationMillis()),
                    MARGIN + COL_TIME, y - 17, 8, REGULAR, GRAY);

            pill(result.status(), MARGIN + COL_RESULT - 4, y - 17);

            rows.add(new CaseRow(result, page,
                    new PDRectangle(MARGIN, y - rowHeight, WIDTH, rowHeight)));

            y -= rowHeight;
        }

        rectangle(MARGIN, y, WIDTH, 0.8f, SOFT_GRAY);

        y -= 18;

        return rows;
    }

    private void caseDetails(Path directory, List<CaseRow> rows)
            throws IOException {

        boolean first = true;

        for (int index = 0; index < rows.size(); index++) {

            CaseRow row = rows.get(index);
            TestCaseResult result = row.result();
            List<String> title = limit(wrap(result.testCaseId() + " - "
                    + result.scenario(), BOLD, 10, WIDTH - 76), 6);

            List<String> expected = limit(wrap(result.expectedResult(),
                    REGULAR, 9, WIDTH - 110), 10);

            List<String> actual = limit(wrap(result.actualResult(),
                    REGULAR, 9, WIDTH - 110), 10);

            boolean hasReason = result.failureReason() != null
                    && !result.failureReason().isBlank();

            List<String> reason = hasReason
                    ? limit(wrap(result.failureReason(),
                    REGULAR, 9, WIDTH - 110), 10)
                    : List.of();

            int blocks = hasReason ? 3 : 2;
            int valueLines = expected.size() + actual.size() + reason.size();

            float detailHeight = 40 + title.size() * 14 + valueLines * 12 + blocks * 5;
            float screenshotSpace = 26;
            float cardGap = 12;
            float headingSpace = first ? SECTION_SPACE : 0;
            BrowserEvidence evidence = loadBrowserEvidence(directory, result.diagnosticsPath());

            PDImageXObject image = loadScreenshot(directory, result);
            float imageWidth = 0;
            float imageHeight = 0;
            if (image != null) {
                float availableHeight = PAGE_HEIGHT - CONTINUED_HEADER_HEIGHT
                        - HEADER_BODY_GAP - BOTTOM - headingSpace
                        - detailHeight - screenshotSpace - cardGap;
                float scale = Math.min((WIDTH - 28) / image.getWidth(),
                        Math.min(260, availableHeight) / image.getHeight());
                imageWidth = image.getWidth() * scale;
                imageHeight = image.getHeight() * scale;
            }
            float h = detailHeight + screenshotSpace + imageHeight;
            float space = headingSpace + h + cardGap;
            if (evidence != null) {
                float combined = space + evidence.height() + cardGap;
                float pageCapacity = PAGE_HEIGHT - CONTINUED_HEADER_HEIGHT - HEADER_BODY_GAP - BOTTOM;
                if (combined <= pageCapacity) space = combined;
            }

            ensureSpace(space);
            if (first) {
                section("Test case details", CHARCOAL);
                first = false;
            }

            float top = y;
            Anchor anchor = new Anchor(page, top);
            anchors.put(caseKey(index), anchor);
            addLink(row.page(), row.bounds(), anchor, "Open " + result.testCaseId());

            rectangle(MARGIN, top - h, WIDTH, h,
                    result.status() == TestStatus.FAIL ? FAIL_ROW : LIGHT);
            rectangle(MARGIN, top - h, WIDTH, 0.5f, BORDER);
            rectangle(MARGIN, top - h, 3, h, statusColor(result.status()));
            text("Test " + (index + 1) + " of " + rows.size(),
                    MARGIN + 14, top - 15, 8, REGULAR, GRAY);
            caseLink("< Previous test", PAGE_WIDTH - MARGIN - 91, top - 15,
                    index - 1, index > 0);
            caseLink("Next test >", PAGE_WIDTH - MARGIN - 14, top - 15,
                    index + 1, index + 1 < rows.size());
            pill(result.status(), MARGIN + WIDTH - 56, top - 40);

            float cursor = top - 40;

            for (String line : title) {
                text(line, MARGIN + 14, cursor, 10, BOLD, CHARCOAL);
                cursor -= 14;
            }

            cursor = block("Expected", expected, cursor);
            cursor = block("Actual", actual, cursor);
            if (hasReason) block("Reason", reason, cursor);

            float screenshotLabel = top - detailHeight - 6;
            if (image == null) {
                text("Screenshot unavailable", MARGIN + 14,
                        screenshotLabel, 9, REGULAR, GRAY);
            } else {
                text("Screenshot evidence", MARGIN + 14,
                        screenshotLabel, 9, BOLD, GRAY);
                float imageX = MARGIN + (WIDTH - imageWidth) / 2;
                float imageY = screenshotLabel - 8 - imageHeight;
                rectangle(imageX - 1, imageY - 1,
                        imageWidth + 2, imageHeight + 2, BORDER);
                stream.drawImage(image, imageX, imageY, imageWidth, imageHeight);
            }

            y = top - h - cardGap;
            if (evidence != null) browserDiagnostics(evidence, result.testCaseId(), cardGap);
        }
    }

    private String caseKey(int index) {
        return "case/" + currentModule + "/" + index;
    }

    private void caseLink(String label, float right, float baseline, int index, boolean enabled)
            throws IOException {
        textRight(label, right, baseline, 8, BOLD, enabled ? AURORA_INK : GRAY);
        if (enabled) {
            float width = BOLD.getStringWidth(label) * 8 / 1000;
            links.add(new Link(page, new PDRectangle(right - width - 3, baseline - 4,
                    width + 6, 14), caseKey(index), label));
        }
    }

    private BrowserEvidence loadBrowserEvidence(Path directory, String diagnosticsPath) throws IOException {
        if (diagnosticsPath.isBlank()) return null;

        Path evidence = directory.resolve(diagnosticsPath);
        Path log = evidence.resolve("browser.jsonl");
        PDImageXObject snapshot = loadImage(evidence.resolve("browser-evidence.png"));
        boolean hasLog = Files.isRegularFile(log);
        if (!hasLog && snapshot == null) return null;

        List<String> lines = hasLog ? recentBrowserEvents(log) : List.of();
        float scale = snapshot == null ? 0 : Math.min((WIDTH - 28) / snapshot.getWidth(),
                245f / snapshot.getHeight());
        return new BrowserEvidence(hasLog ? log : null, lines, snapshot,
                snapshot == null ? 0 : snapshot.getWidth() * scale,
                snapshot == null ? 0 : snapshot.getHeight() * scale);
    }

    private void browserDiagnostics(BrowserEvidence evidence, String caseId, float cardGap) throws IOException {
        float height = evidence.height();
        ensureSpace(height + cardGap);

        rectangle(MARGIN, y - height, WIDTH, height, LIGHT);
        rectangle(MARGIN, y - height, WIDTH, 0.5f, BORDER);
        String title = "Browser diagnostics | " + caseId;
        text(wrap(title, BOLD, 9, WIDTH - 155).get(0), MARGIN + 14, y - 15, 9, BOLD, CHARCOAL);
        if (evidence.log() != null) attachBrowserLog(evidence.log(), caseId, y - 15);

        float cursor = y - 28;
        for (String line : evidence.events()) {
            text(line, MARGIN + 14, cursor, 8, REGULAR, CHARCOAL);
            cursor -= 11;
        }
        if (evidence.snapshot() != null) {
            text("Console and network snapshot", MARGIN + 14, cursor, 8, BOLD, GRAY);
            stream.drawImage(evidence.snapshot(), MARGIN + (WIDTH - evidence.snapshotWidth()) / 2,
                    cursor - 7 - evidence.snapshotHeight(), evidence.snapshotWidth(), evidence.snapshotHeight());
        }
        y -= height + cardGap;
    }

    private List<String> recentBrowserEvents(Path log) throws IOException {
        Deque<String> recent = new ArrayDeque<>();
        try (BufferedReader reader = Files.newBufferedReader(log)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;
                if (recent.size() == LOG_PREVIEW_EVENTS) recent.removeFirst();
                recent.addLast(line);
            }
        }
        if (recent.isEmpty()) return List.of("No browser events captured.");

        List<String> preview = new ArrayList<>();
        for (String line : recent) {
            String event = line;
            try {
                var entry = JSON.readTree(line);
                if (entry.isObject()) {
                    event = entry.path("time").asText() + "  " + entry.path("category").asText()
                            + "  " + entry.path("detail").asText();
                }
            } catch (JsonProcessingException ignored) {
                // Keep the raw log entry when structured browser data is incomplete.
            }
            preview.addAll(limit(wrap(event, REGULAR, 8, WIDTH - 44), 2));
        }
        return preview;
    }

    private void attachBrowserLog(Path log, String caseId, float baseline) throws IOException {
        String name = caseId.replaceAll("[^A-Za-z0-9_-]", "_")
                + "-" + (browserLogs.size() + 1) + "-browser.jsonl";
        PDEmbeddedFile embedded;
        try (InputStream input = Files.newInputStream(log)) {
            embedded = new PDEmbeddedFile(document, input, COSName.FLATE_DECODE);
        }
        embedded.setSubtype("application/x-ndjson");

        PDComplexFileSpecification file = new PDComplexFileSpecification();
        file.setFile(name);
        file.setFileUnicode(name);
        file.setEmbeddedFile(embedded);
        file.setEmbeddedFileUnicode(embedded);
        file.setFileDescription("Browser event log for " + caseId);
        browserLogs.put(name, file);

        float right = PAGE_WIDTH - MARGIN - 14;
        textRight("Full browser log", right - 17, baseline, 8, BOLD, AURORA_INK);
        PDAnnotationFileAttachment attachment = new PDAnnotationFileAttachment();
        attachment.setAttachmentName(PDAnnotationFileAttachment.ATTACHMENT_NAME_PAPERCLIP);
        attachment.setRectangle(new PDRectangle(right - 13, baseline - 3, 13, 14));
        attachment.setContents("Open browser event log for " + caseId);
        attachment.setFile(file);
        attachment.constructAppearances(document);
        page.getAnnotations().add(attachment);
    }

    private float block(String label, List<String> lines, float cursor)
            throws IOException {

        boolean first = true;

        for (String line : lines) {

            if (first) text(label, MARGIN + 14, cursor, 9, BOLD, GRAY);

            text(line, MARGIN + 80, cursor, 9, REGULAR, CHARCOAL);

            first = false;
            cursor -= 12;
        }

        return cursor - 5;
    }

    private List<String> limit(List<String> lines, int max) {

        if (lines.size() <= max) return lines;

        List<String> out = new ArrayList<>(lines.subList(0, max));
        out.set(max - 1, out.get(max - 1) + " ...");
        return out;
    }

    private PDImageXObject loadScreenshot(Path directory, TestCaseResult result)
            throws IOException {

        String path = result.screenshotPath();
        if (path == null || path.isBlank()) {
            return null;
        }

        return loadImage(directory.resolve(path));
    }

    private PDImageXObject loadImage(Path file) throws IOException {
        return Files.isRegularFile(file)
                ? PDImageXObject.createFromFileByContent(file.toFile(), document)
                : null;
    }

    /* ======================= PAGES, HEADER, FOOTER ======================= */

    private void newPage(Mode mode) throws IOException {

        if (stream != null) stream.close();

        page = new PDPage(PDRectangle.A4);

        document.addPage(page);

        stream = new PDPageContentStream(document, page);

        List<String> browserLines = mode == Mode.COVER
                ? wrap(browserLabel(), BOLD, 8.5f, 125)
                : List.of();
        float headerHeight = switch (mode) {
            case COVER -> 84 + (browserLines.size() - 1) * 13;
            case MODULE -> 72;
            case CONTINUED -> CONTINUED_HEADER_HEIGHT;
        };

        rectangle(0, PAGE_HEIGHT - headerHeight,
                PAGE_WIDTH, headerHeight, CHARCOAL);

        rectangle(0, PAGE_HEIGHT - headerHeight,
                PAGE_WIDTH, 2.5f, AURORA);

        String project = safeGet("project.name");
        String application = safeGet("application.name");

        switch (mode) {

            case COVER -> {

                text("Automation test report", MARGIN,
                        PAGE_HEIGHT - 22, 9, BOLD, AURORA);

                text(wrap(project, BOLD, 21, 300).get(0), MARGIN,
                        PAGE_HEIGHT - 46, 21, BOLD, Color.WHITE);

                text(wrap(application, REGULAR, 11, 300).get(0), MARGIN,
                        PAGE_HEIGHT - 65, 11, REGULAR, SOFT_GRAY);

                String date = ExecutionManager.getStartTime().format(
                        DateTimeFormatter.ofPattern("dd MMM yyyy"));
                String time = ExecutionManager.getStartTime().format(
                        DateTimeFormatter.ofPattern("HH:mm"));

                String[][] info = {
                        {"Date", date},
                        {"Started", time},
                        {"Environment",
                                ConfigManager.getEnvironment().toUpperCase()}
                };

                float x0 = PAGE_WIDTH - MARGIN - 190;
                float ry = PAGE_HEIGHT - 26;

                for (String[] row : info) {

                    text(row[0], x0, ry, 8.5f, REGULAR, AURORA);

                    text(wrap(row[1], BOLD, 8.5f, 125).get(0),
                            x0 + 65, ry, 8.5f, BOLD, Color.WHITE);

                    ry -= 13;
                }

                text("Browser", x0, ry, 8.5f, REGULAR, AURORA);
                for (String line : browserLines) {
                    text(line, x0 + 65, ry, 8.5f, BOLD, Color.WHITE);
                    ry -= 13;
                }
            }

            case MODULE -> {

                text("MODULE REPORT", MARGIN,
                        PAGE_HEIGHT - 21, 8.5f, BOLD, AURORA);

                text(wrap(currentModule, BOLD, 19, WIDTH - 170).get(0),
                        MARGIN, PAGE_HEIGHT - 46, 19, BOLD, Color.WHITE);

                String sub = application.isEmpty()
                        ? project : project + "  |  " + application;

                text(wrap(sub, REGULAR, 9, WIDTH - 170).get(0),
                        MARGIN, PAGE_HEIGHT - 62, 9, REGULAR, SOFT_GRAY);

                Verdict v = verdict(currentCounts);

                float labelWidth = BOLD.getStringWidth(
                        sanitize(v.label(), BOLD)) * 8.5f / 1000;
                float badgeWidth = labelWidth + 26;
                float badgeX = PAGE_WIDTH - MARGIN - badgeWidth;

                roundRect(badgeX, PAGE_HEIGHT - 56, badgeWidth, 20,
                        10, v.color());

                text(v.label(), badgeX + 13, PAGE_HEIGHT - 49.5f,
                        8.5f, BOLD, Color.WHITE);
            }

            case CONTINUED -> {

                String left = currentModule == null
                        ? project
                        : project + "  |  " + currentModule + " (continued)";

                text(wrap(left, BOLD, 9.5f, WIDTH - 140).get(0), MARGIN,
                        PAGE_HEIGHT - 19, 9.5f, BOLD, Color.WHITE);
            }
        }

        if (mode != Mode.COVER) homeLink(PAGE_HEIGHT - 23);

        y = PAGE_HEIGHT - headerHeight - HEADER_BODY_GAP;
    }

    private void homeLink(float bottom) throws IOException {
        float x = PAGE_WIDTH - MARGIN - 16;
        stream.setStrokingColor(AURORA);
        stream.setLineWidth(1.25f);
        stream.moveTo(x, bottom + 8);
        stream.lineTo(x + 8, bottom + 15);
        stream.lineTo(x + 16, bottom + 8);
        stream.moveTo(x + 2, bottom + 9.5f);
        stream.lineTo(x + 2, bottom);
        stream.lineTo(x + 14, bottom);
        stream.lineTo(x + 14, bottom + 9.5f);
        stream.moveTo(x + 6, bottom);
        stream.lineTo(x + 6, bottom + 5);
        stream.lineTo(x + 10, bottom + 5);
        stream.lineTo(x + 10, bottom);
        stream.stroke();
        links.add(new Link(page, new PDRectangle(x - 4, bottom - 4, 24, 23),
                SUMMARY_KEY, "Go to executive summary"));
    }

    private void finishDocument() throws IOException {

        // Footers with "Page X of Y"
        int pages = document.getNumberOfPages();

        for (int i = 0; i < pages; i++) {

            try (PDPageContentStream s = new PDPageContentStream(
                    document, document.getPage(i),
                    PDPageContentStream.AppendMode.APPEND, true, true)) {

                stream = s;

                rectangle(MARGIN, 34, WIDTH, 0.5f, BORDER);

                text("ASCON ZNMS | Quality Assurance",
                        MARGIN, 22, 8, REGULAR, GRAY);

                textRight("Page " + (i + 1) + " of " + pages,
                        PAGE_WIDTH - MARGIN, 22, 8, REGULAR, GRAY);
            }
        }

        stream = null;

        for (Link l : links) {

            Anchor anchor = anchors.get(l.target());
            if (anchor == null) continue;

            addLink(l.page(), l.bounds(), anchor, l.description());
        }

        // Bookmarks panel open by default
        outline.openNode();
        PDDocumentCatalog catalog = document.getDocumentCatalog();
        catalog.setDocumentOutline(outline);
        catalog.setPageMode(PageMode.USE_OUTLINES);
        if (!browserLogs.isEmpty()) {
            PDEmbeddedFilesNameTreeNode files = new PDEmbeddedFilesNameTreeNode();
            files.setNames(browserLogs);
            PDDocumentNameDictionary names = new PDDocumentNameDictionary(catalog);
            names.setEmbeddedFiles(files);
            catalog.setNames(names);
        }

        PDDocumentInformation info = document.getDocumentInformation();
        info.setTitle(safeGet("project.name") + " - Automation Test Report");
        info.setSubject(safeGet("application.name"));
        info.setAuthor("Quality Engineering");
    }

    private void addLink(PDPage source, PDRectangle bounds, Anchor target, String description)
            throws IOException {

        PDAnnotationLink link = new PDAnnotationLink();
        link.setRectangle(bounds);
        link.setContents(description);

        PDBorderStyleDictionary border = new PDBorderStyleDictionary();
        border.setWidth(0);
        link.setBorderStyle(border);

        PDActionGoTo action = new PDActionGoTo();
        action.setDestination(destination(target.page(), target.top()));
        link.setAction(action);

        source.getAnnotations().add(link);
    }

    /* ======================= BOOKMARKS ======================= */

    private PDPageXYZDestination destination(PDPage target, float top) {

        PDPageXYZDestination dest = new PDPageXYZDestination();
        dest.setPage(target);
        dest.setLeft(0);
        dest.setTop((int) Math.min(PAGE_HEIGHT, top));
        return dest;
    }

    /** Flat bookmark (no children): Executive Summary + one per module. */
    private void bookmark(String title, PDPage target, float top,
                          Color color, boolean bold) {

        PDOutlineItem item = new PDOutlineItem();

        item.setTitle(title.length() > 90
                ? title.substring(0, 87) + "..." : title);

        item.setDestination(destination(target, top));

        if (color != null) item.setTextColor(color);
        if (bold) item.setBold(true);

        outline.addLast(item);
    }

    /* ======================= DRAWING HELPERS ======================= */

    private void section(String title, Color color) throws IOException {

        ensureSpace(SECTION_SPACE);

        text(title, MARGIN, y, 12, BOLD, color);

        y -= 8;

        rectangle(MARGIN, y, WIDTH, 1, BORDER);
        rectangle(MARGIN, y - 0.5f, 36, 2, AURORA_INK);

        y -= 18;
    }

    private void paragraph(String value, float size, Color color)
            throws IOException {

        for (String line : wrap(value, REGULAR, size, WIDTH)) {

            ensureSpace(size + 6);

            text(line, MARGIN, y, size, REGULAR, color);

            y -= size + 4;
        }

        y -= 4;
    }

    private void pill(TestStatus status, float x, float baseline)
            throws IOException {

        Color bg = switch (status) {
            case PASS -> PASS_BG;
            case FAIL -> FAIL_BG;
            case SKIP -> SKIP_BG;
        };

        roundRect(x, baseline - 4, 42, 14, 7, bg);

        String label = status.name();

        float w = BOLD.getStringWidth(label) * 8 / 1000;

        text(label, x + (42 - w) / 2, baseline,
                8, BOLD, statusColor(status));
    }

    private void stackBar(float x, float bottom, float w, float h,
                          long pass, long fail, long skip, long total)
            throws IOException {

        rectangle(x, bottom, w, h, BORDER);

        if (total <= 0) return;

        float pw = w * pass / total;
        float fw = w * fail / total;
        float sw = w * skip / total;

        if (pw > 0) rectangle(x, bottom, pw, h, GREEN);
        if (fw > 0) rectangle(x + pw, bottom, fw, h, CRIMSON);
        if (sw > 0) rectangle(x + pw + fw, bottom, sw, h, AMBER);
    }

    private void ensureSpace(float height) throws IOException {

        if (y - height < BOTTOM) {
            newPage(Mode.CONTINUED);
        }
    }

    private void rectangle(
            float x, float y, float width,
            float height, Color color) throws IOException {

        stream.setNonStrokingColor(color);

        stream.addRect(x, y, width, height);

        stream.fill();
    }

    private void roundRect(
            float x, float y, float w, float h,
            float r, Color color) throws IOException {

        float k = r * 0.5523f;

        stream.setNonStrokingColor(color);

        stream.moveTo(x + r, y);
        stream.lineTo(x + w - r, y);
        stream.curveTo(x + w - r + k, y, x + w, y + r - k, x + w, y + r);
        stream.lineTo(x + w, y + h - r);
        stream.curveTo(x + w, y + h - r + k, x + w - r + k, y + h,
                x + w - r, y + h);
        stream.lineTo(x + r, y + h);
        stream.curveTo(x + r - k, y + h, x, y + h - r + k, x, y + h - r);
        stream.lineTo(x, y + r);
        stream.curveTo(x, y + r - k, x + r - k, y, x + r, y);
        stream.closePath();

        stream.fill();
    }

    private void text(
            String value, float x, float y,
            float size, PDType1Font font, Color color)
            throws IOException {

        stream.beginText();

        stream.setFont(font, size);

        stream.setNonStrokingColor(color);

        stream.newLineAtOffset(x, y);

        stream.showText(sanitize(value, font));

        stream.endText();
    }

    private void textRight(
            String value, float rightX, float y,
            float size, PDType1Font font, Color color)
            throws IOException {

        float w = font.getStringWidth(sanitize(value, font)) * size / 1000;

        text(value, rightX - w, y, size, font, color);
    }

    private void textCenter(
            String value, float centerX, float y,
            float size, PDType1Font font, Color color)
            throws IOException {

        float w = font.getStringWidth(sanitize(value, font)) * size / 1000;

        text(value, centerX - w / 2, y, size, font, color);
    }

    private List<String> wrap(
            String value, PDType1Font font,
            float size, float width) throws IOException {

        String clean = sanitize(value, font);

        List<String> lines = new ArrayList<>();

        StringBuilder current = new StringBuilder();

        for (String word : clean.split("\\s+")) {

            String candidate = current.isEmpty()
                    ? word : current + " " + word;

            if (font.getStringWidth(candidate)
                    * size / 1000 > width
                    && !current.isEmpty()) {

                lines.add(current.toString());

                current.setLength(0);
            }

            if (!current.isEmpty()) current.append(' ');

            for (char c : word.toCharArray()) {

                String next = current.toString() + c;

                if (font.getStringWidth(next)
                        * size / 1000 > width) {

                    lines.add(current.toString());

                    current.setLength(0);
                }

                current.append(c);
            }
        }

        if (!current.isEmpty()) {
            lines.add(current.toString());
        }

        if (lines.isEmpty()) lines.add("");

        return lines;
    }

    private String sanitize(
            String value, PDType1Font font) {

        if (value == null) return "";

        StringBuilder output = new StringBuilder();

        value.codePoints().forEach(cp -> {

            String character =
                    new String(Character.toChars(cp));

            if (Character.isWhitespace(cp)) {

                output.append(' ');

            } else {

                try {

                    font.encode(character);

                    output.append(character);

                } catch (Exception e) {

                    output.append('?');
                }
            }
        });

        return output.toString();
    }

    /* ======================= DATA HELPERS ======================= */

    private Map<String, List<TestCaseResult>> groupByModule(
            List<TestCaseResult> results) {

        Map<String, List<TestCaseResult>> map = new LinkedHashMap<>();

        for (TestCaseResult r : results) {
            String module = r.module() == null || r.module().isBlank()
                    ? "Other" : r.module();
            map.computeIfAbsent(module, k -> new ArrayList<>()).add(r);
        }

        return map;
    }

    private Color statusColor(TestStatus status) {

        return switch (status) {
            case PASS -> GREEN;
            case FAIL -> CRIMSON;
            case SKIP -> AMBER;
        };
    }

    private Color rateColor(double rate) {

        if (rate >= 90) return GREEN;
        if (rate >= 70) return AMBER;
        return CRIMSON;
    }

    private String formatMillis(long millis) {

        if (millis < 1000) return millis + " ms";

        long seconds = Math.round(millis / 1000.0);

        if (seconds < 60) return seconds + " s";

        long minutes = seconds / 60;

        if (minutes < 60) return minutes + "m " + (seconds % 60) + "s";

        return (minutes / 60) + "h " + (minutes % 60) + "m";
    }

    /** Total run time in hours and minutes (no seconds). */
    private String formatRunTime(long millis) {

        long totalMinutes = millis / 60000;
        long hours = totalMinutes / 60;
        long minutes = totalMinutes % 60;

        if (hours > 0) return hours + "h " + minutes + "m";
        if (minutes > 0) return minutes + "m";
        return "< 1m";
    }

    private String browserLabel() {

        String label = BrowserInfo.getLabel();
        if (label.isEmpty()) return "Not recorded";

        return label.substring(0, 1).toUpperCase(Locale.ROOT) + label.substring(1);
    }

    private String safeGet(String key) {

        try {
            String value = ConfigManager.get(key);
            return value == null ? "" : value.trim();
        } catch (Exception e) {
            return "";
        }
    }
}
