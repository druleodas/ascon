package com.ascon.automation.reporting;

import com.ascon.automation.config.ConfigManager;
import com.ascon.automation.core.BrowserInfo;
import com.ascon.automation.core.ExecutionManager;
import com.ascon.automation.models.*;

import java.nio.file.*;
import java.util.*;
import java.time.format.DateTimeFormatter;

public class HtmlReport implements ReportGenerator {

    @Override
    public void generate(
            Path directory,
            List<TestCaseResult> results) throws Exception {

        StringBuilder html = new StringBuilder();

        html.append("<!DOCTYPE html>\n<html lang=\"en\">\n<head>\n")
            .append("<meta charset=\"UTF-8\">\n")
            .append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">\n")
            .append("<title>Ascon ZNMS | Test Report</title>\n<style>\n");

        html.append(CSS_PART_1);
        html.append(CSS_PART_2);

        html.append("</style>\n</head>\n<body>\n");

        /* ---------- SIDEBAR ---------- */
        html.append("""
<button class="icon-btn nav-toggle" id="navToggle" aria-label="Expand test modules" title="Expand test modules" aria-controls="sidebar" aria-expanded="false" data-icon="menu"></button>
<aside class="sidebar" id="sidebar" aria-label="Report navigation">
    <div class="brand">
""");

        html.append("<h1>")
            .append(escape(ConfigManager.get("project.name")))
            .append("</h1><div class='app'>")
            .append(escape(ConfigManager.get("application.name")))
            .append("</div></div>");

        html.append("""
    <div class="nav-label">Test modules</div>
    <nav class="nav-scroll" id="moduleNav" aria-label="Executed test modules"></nav>
""");

        String date = ExecutionManager.getStartTime().format(
                DateTimeFormatter.ofPattern("dd MMM yyyy"));
        String time = ExecutionManager.getStartTime().format(
                DateTimeFormatter.ofPattern("HH:mm"));

        String browserName = browserName();
        String browserVersion = BrowserInfo.getVersion();
        String environment = switch (ConfigManager.getEnvironment()) {
            case "local", "console" -> "Local";
            case "testing" -> "Testing";
            default -> ConfigManager.getEnvironment();
        };

        html.append("<div class='sidebar-info'><div class='info-title'>Execution details</div>")
            .append(infoRow("Environment", environment, ""));
        if (ConfigManager.getEnvironment().equals("console")) {
            html.append(infoRow("AI integration", "Under maintenance", ""));
        }
        html.append(infoRow("Date", date, ""))
            .append(infoRow("Started", time, ""))
            .append("<div class='browser-info'>")
            .append(infoRow("Browser", browserName, ""))
            .append(infoRow("Browser version",
                    browserVersion.isEmpty() ? "Not recorded" : browserVersion,
                    " version"))
            .append("</div>");

        html.append("</div></aside>")
            .append("<button class=\"scrim\" id=\"scrim\" aria-label=\"Close menu\" tabindex=\"-1\"></button>\n");

        /* ---------- TOP BAR + MAIN ---------- */
        html.append("""
<header class="topbar">
  <div class="heading">
    <button class="icon-btn" id="home" aria-label="Home" title="Overall dashboard" data-icon="home"></button>
    <h2 id="viewTitle">Home Dashboard</h2>
  </div>
  <div class="actions">
    <button class="icon-btn" id="print" aria-label="Print report" title="Print report" data-icon="print"></button>
    <button class="icon-btn" id="download" aria-label="Download HTML report" title="Download HTML report" data-icon="download"></button>
  </div>
</header>
<main>
<div class="print-meta" id="printMeta"></div>
<noscript>Open this report in a browser with JavaScript enabled to use the controls.</noscript>
<section id="dashboard" aria-labelledby="viewTitle"></section>
<section class="panel" id="explorer" aria-labelledby="viewTitle" hidden>
  <button class="text-btn" id="backToCases" data-icon="back" hidden>Back to test list</button>
  <div class="toolbar">
    <input id="search" type="search" aria-label="Search test cases" placeholder="Search ID, scenario or result">
    <select id="moduleFilter" aria-label="Module"></select>
    <select id="typeFilter" aria-label="Test type"></select>
    <select id="order" aria-label="Sort tests">
      <option value="run">Execution order</option>
      <option value="slow">Slowest first</option>
      <option value="fast">Fastest first</option>
      <option value="id">Test ID</option>
    </select>
  </div>
  <div class="controls">
    <div class="filters" id="filters"></div>
    <div class="chips">
      <button class="text-btn" id="expand">Expand all</button>
      <button class="text-btn" id="clear">Reset filters</button>
      <button class="text-btn" id="export" data-icon="download">Export CSV</button>
    </div>
  </div>
  <div class="section-head case-list-head" id="caseListHead">
    <p id="visibleCount" role="status" class="muted"></p>
    <nav class="case-nav" id="casePages" aria-label="Test case pages" hidden>
      <button id="previousPage" data-icon="back">Previous page</button>
      <button id="nextPage" data-icon="next">Next page</button>
    </nav>
  </div>
  <div id="cases">
""");

        /* ---------- TEST CASES ---------- */
        int caseIndex = 0;
        for (TestCaseResult result : results) {

            html.append("<details class='test-case' id='case-")
                .append(++caseIndex)
                .append("' data-module='").append(escape(result.module()))
                .append("' data-case-id='").append(escape(result.testCaseId()))
                .append("' data-scenario='").append(escape(result.scenario()))
                .append("' data-type='").append(escape(result.testType().getDisplayName()))
                .append("' data-duration='").append(result.durationMillis())
                .append("' data-reason='").append(escape(result.failureReason()))
                .append("' data-status='").append(result.status())
                .append("'>");

            html.append("<summary><div class='case-title'>")
                .append("<div class='case-id'>")
                .append(escape(result.testCaseId())).append(" / ")
                .append(escape(result.module())).append("</div>")
                .append("<div class='scenario'>")
                .append(escape(result.scenario()))
                .append("</div></div>")
                .append("<span class='muted'>")
                .append(result.durationMillis()).append(" ms</span>")
                .append("<span class='type-tag'>")
                .append(escape(result.testType().getDisplayName()))
                .append("</span>")
                .append(status(result.status()))
                .append("</summary>");

            html.append("""
<div class="content">
  <nav class="case-nav case-detail-nav" aria-label="Test case navigation">
    <button class="text-btn" data-case-step="-1" data-icon="back">Previous test</button>
    <button class="text-btn" data-case-step="1" data-icon="next">Next test</button>
  </nav>
""");

            html.append(resultBox("Preconditions",
                    result.preconditions() == null
                            || result.preconditions().isBlank()
                            ? "Not specified" : result.preconditions()));

            html.append("<div class='comparison'>")
                .append(resultBox("Expected result", result.expectedResult()))
                .append(resultBox("Actual result", result.actualResult()))
                .append("</div>");

            if (result.failureReason() != null
                    && !result.failureReason().isBlank()) {

                html.append("<h3>")
                    .append(result.status() == TestStatus.SKIP
                            ? "Skip reason" : "Failure information")
                    .append("</h3><p class='red'>")
                    .append(escape(result.failureReason()))
                    .append("</p>");
            }

            if (!result.steps().isEmpty()) {

                html.append("""
<h3>Execution steps</h3>
<div class="table-wrap">
<table>
<thead>
<tr>
    <th>#</th>
    <th>Action</th>
    <th>Expected</th>
    <th>Actual</th>
    <th>Status</th>
</tr>
</thead><tbody>
""");

                for (TestStep step : result.steps()) {

                    html.append("<tr><td>")
                        .append(step.stepNumber())
                        .append("</td><td>")
                        .append(escape(step.description()))
                        .append("</td><td>")
                        .append(escape(step.expectedResult()))
                        .append("</td><td>")
                        .append(escape(step.actualResult()))
                        .append("</td><td>")
                        .append(status(step.status()))
                        .append("</td></tr>");
                }

                html.append("</tbody></table></div>");
            }

            if (result.screenshotPath() != null
                    && !result.screenshotPath().isBlank()) {

                Path image = directory.resolve(result.screenshotPath());

                if (Files.isRegularFile(image)) {

                    String base64 = Base64.getEncoder()
                            .encodeToString(Files.readAllBytes(image));

                    html.append("<h3>Screenshot evidence</h3>")
                        .append("<p class='muted'>Click image to enlarge.</p>")
                        .append("<img class='evidence' ")
                        .append("alt='Test execution screenshot' ")
                        .append("src='data:image/png;base64,")
                        .append(base64)
                        .append("'>");
                }
            }

            if (!result.diagnosticsPath().isBlank()) {
                Path evidence = directory.resolve(result.diagnosticsPath());
                Path log = evidence.resolve("browser.jsonl");
                Path snapshot = evidence.resolve("browser-evidence.png");
                if (Files.isRegularFile(log) || Files.isRegularFile(snapshot)) {
                    html.append("<h3>Browser diagnostics</h3><div class='diagnostic-actions'>");
                    if (Files.isRegularFile(log)) {
                        html.append("<button class='text-btn log-button'>Browser event log</button>")
                            .append("<template class='browser-log'>")
                            .append(escape(Files.readString(log)))
                            .append("</template>");
                    }
                    if (Files.isRegularFile(snapshot)) {
                        html.append("<button class='text-btn snapshot-button' data-image='data:image/png;base64,")
                            .append(Base64.getEncoder().encodeToString(Files.readAllBytes(snapshot)))
                            .append("'>Console and network snapshot</button>");
                    }
                    html.append("</div>");
                }
            }

            html.append("</div></details>");
        }

        /* ---------- FOOTER + SCRIPT ---------- */
        html.append("""
  </div>
  <p id="empty" class="empty-note" hidden>No matching tests. Try changing or resetting the filters.</p>
</section>
</main>

<footer>Quality Engineering | Automated Test Execution Report</footer>

<dialog id="viewer" aria-labelledby="imageTitle">
    <div class="dialog-heading">
        <h3 id="imageTitle">Screenshot evidence</h3>
        <div class="actions">
            <a id="downloadImage" class="dialog-download" data-icon="download" download>Download image</a>
            <button id="closeViewer">Close</button>
        </div>
    </div>
    <img id="fullImage" alt="Expanded execution evidence">
</dialog>
<dialog id="logViewer" aria-labelledby="logTitle">
    <div class="dialog-heading">
        <h3 id="logTitle">Browser event log</h3>
        <div class="actions">
            <button id="downloadLog" data-icon="download">Download log</button>
            <button id="closeLog">Close</button>
        </div>
    </div>
    <pre id="logText"></pre>
</dialog>

<script>
""");

        html.append(JS_PART_1);
        html.append(JS_PART_2);

        html.append("</script>\n</body>\n</html>\n");

        Path file = directory.resolve("Ascon-Test-Report.html");

        Files.writeString(file, html.toString());

        System.out.println("[REPORT] Premium HTML: " + file);
    }

    /* ======================= HELPERS ======================= */

    private String infoRow(String label, String value, String extraClass) {

        return "<div class='info-row" + extraClass + "'><span>"
                + escape(label) + "</span><span>"
                + escape(value) + "</span></div>";
    }

    private String browserName() {

        String name = BrowserInfo.getName();

        if (name.isEmpty()) return "Not recorded";

        return name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1);
    }

    private String status(TestStatus status) {

        return "<span class='status " + status
                + "'>" + status + "</span>";
    }

    private String resultBox(String label, String value) {

        return "<div class='result-box'><div class='label'>"
                + escape(label) + "</div>"
                + escape(value) + "</div>";
    }

    private String escape(String value) {

        if (value == null) return "";

        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    /* ======================= STYLES ======================= */

    private static final String CSS_PART_1 = """
:root {
    --navy:#161b18; --brand:#176c48; --green:#168c55; --red:#c5284f;
    --amber:#a7793a; --muted:#56665f; --border:#dbe6de; --surface:#f2f6f3;
    --ink:#17251d; --soft:#e9f7ef; --nav:248px;
}
* { box-sizing:border-box }
[hidden] { display:none!important }
body { margin:0; background:var(--surface); color:var(--ink);
    font:14px/1.45 Inter,"Segoe UI",Arial,sans-serif; font-variant-numeric:tabular-nums }
button,input,select,.dialog-download { color:inherit; font:inherit; border:1px solid var(--border); border-radius:8px; background:white; padding:9px 13px; min-width:0 }
button,.dialog-download { cursor:pointer; font-weight:600; display:inline-flex; align-items:center; justify-content:center; gap:8px }
.dialog-download { text-decoration:none }
button:hover,select:hover,.dialog-download:hover { background:#edf9f1; border-color:#b6d5c0 }
button:disabled { opacity:.55; cursor:default }
:focus-visible { outline:3px solid #59de98; outline-offset:2px }
svg { flex:none; vertical-align:middle }
.filter.active { background:var(--brand); color:white; border-color:transparent }
.filter.active:hover { background:#115634 }
.muted,footer,.label { color:var(--muted) }
.sidebar { position:fixed; inset:0 auto 0 0; width:var(--nav); z-index:30; display:none; flex-direction:column;
    background:linear-gradient(165deg,#151a17,#25332b); color:#dbe9df; overflow:auto }
.sidebar-open .sidebar { display:flex }
.brand { padding:10px 14px 13px 58px; border-bottom:1px solid #ffffff1a }
.info-title,.nav-label { font-size:10.5px; letter-spacing:1.3px; text-transform:uppercase; font-weight:700; color:#a6c2af }
.brand h1 { font-size:20px; letter-spacing:-.5px; color:white; margin:0; overflow-wrap:anywhere }
.app { color:#b5cdbc; font-size:13px }
.sidebar button { background:transparent; border:0; color:inherit; justify-content:flex-start; text-align:left; padding:11px 12px; font-size:13px }
.nav-label { margin:16px 22px 7px }
.nav-scroll { flex:1 0 88px; padding:0 12px; overflow:auto }
.nav-mod { display:block; width:100%; margin:2px 0 }
.sidebar button:hover { background:#ffffff12 }
.sidebar .active { background:#305743; color:white; box-shadow:inset 3px 0 #63e6a4 }
.nav-row,.info-row,.heading,.topbar,.legend button,.line,.section-head { display:flex; align-items:center; justify-content:space-between; gap:10px }
.nav-name { overflow-wrap:anywhere }
.nav-badge { font-size:11px; color:#e3f2e8; background:#ffffff16; border-radius:20px; padding:2px 9px }
.mini,.bar { height:7px; display:flex; overflow:hidden; border-radius:6px; background:#e7efe9 }
.mini { margin-top:8px; height:4px; background:#ffffff1a }
.mini i,.bar i { display:block; height:100% }
.mini i { filter:brightness(1.42) }
.sidebar-info { border-top:1px solid #ffffff1a; padding:17px 20px 19px; font-size:12px; max-height:48vh; overflow:auto }
.info-title { margin-bottom:9px }
.info-row { padding:4px 0; color:#adc5b5 }
.info-row span:last-child { color:#eff7f1; font-weight:600; text-align:right; overflow-wrap:anywhere }
.info-row.version span:last-child { font-family:Consolas,monospace; color:#9feac1; font-size:12px }
.browser-info { margin-top:8px; border-top:1px solid #ffffff14; padding-top:6px }
.topbar { --topbar-gutter:26px; background:white; border-bottom:1px solid var(--border);
    padding:7px var(--topbar-gutter) 7px 54px; position:sticky; top:0; z-index:10 }
.heading { min-width:0; justify-content:flex-start }
.icon-btn { display:inline-grid; flex:none; place-items:center; width:36px; height:36px; padding:0;
    border:0; border-radius:8px; background:transparent; color:var(--muted); text-decoration:none }
.icon-btn:hover { background:#e9f7ef; color:var(--brand) }
.nav-toggle { position:fixed; top:7px; left:12px; z-index:35 }
.sidebar-open .nav-toggle { background:#ffffff12; color:#dbe9df }
.sidebar-open .nav-toggle:hover { background:#ffffff22 }
h2,h3,p { margin:0 }
h2 { font-size:19px; line-height:1.25; letter-spacing:-.4px; overflow-wrap:anywhere }
h3 { font-size:15px; letter-spacing:-.18px }
.actions,.toolbar,.controls,.filters,.overview,.chips,.case-nav { display:flex; align-items:center; gap:9px; flex-wrap:wrap }
.actions,.toolbar,.controls { font-size:13px }
.actions { flex:none; gap:4px; flex-wrap:nowrap }
.scrim,.print-meta { display:none }
main { max-width:1580px; margin:auto; padding:21px 26px }
.kpis,.grid2,.comparison { display:grid; gap:16px }
.kpis { grid-template-columns:repeat(6,minmax(0,1fr)); gap:8px }
.panel,.kpi,.test-case,.result-box { border:1px solid var(--border); border-radius:13px; background:white; box-shadow:0 2px 5px #16284904; min-width:0 }
.kpi { display:block; text-align:left; padding:6px 10px; border-radius:10px; color:var(--ink); --accent:var(--brand); transition:transform .15s,box-shadow .15s }
.kpi:hover { background:white; transform:translateY(-2px); box-shadow:0 4px 12px #1d3c7410; border-color:var(--accent) }
.kpi .line { gap:4px; font-weight:600; color:#53675b; font-size:12px; justify-content:flex-start }
.symbol { display:inline-grid; place-items:center; width:21px; height:21px; border-radius:6px; color:var(--accent); background:color-mix(in srgb,var(--accent) 11%,white); margin-right:3px }
.kpi-value { display:flex; justify-content:space-between; align-items:center; gap:3px; font-size:clamp(17px,1.55vw,23px); line-height:1.15; font-weight:700; letter-spacing:-.45px; margin-top:2px }
.kpi-value svg { color:#819a89 }
.kpi:hover .kpi-value svg { color:var(--accent) }
.grid2 { grid-template-columns:minmax(0, .82fr) minmax(0,1.38fr); margin-top:16px }
.grid2.pair,.comparison { grid-template-columns:repeat(2,minmax(0,1fr)) }
.panel { padding:18px 19px; margin-top:16px }
.grid2 .panel,#explorer { margin:0 }
.section-head { margin-bottom:13px; flex-wrap:wrap }
.overview-panel { display:flex; flex-direction:column }
.overview { flex:1; justify-content:space-evenly; gap:16px; padding:10px 0 16px }
.donut { position:relative; width:clamp(136px,11.3vw,182px); aspect-ratio:1; flex:none }
.donut svg { width:100%; height:100%; transform:rotate(-90deg) }
.arc { cursor:pointer; transition:stroke-width .15s }
.arc:hover { stroke-width:15 }
.center { position:absolute; inset:0; display:grid; align-content:center; text-align:center; pointer-events:none }
.center strong { font-size:clamp(20px,1.65vw,29px); letter-spacing:-.7px }
.center small { color:var(--muted); font-size:12px }
.legend { flex:1; max-width:235px; min-width:130px }
.legend button { width:100%; border:0; font-weight:500; padding:9px 5px; font-size:13px; gap:6px }
.legend b { margin-left:auto }
.dot { width:9px; height:9px; border-radius:50% }
.verdict,.type-tag,.status { display:inline-flex; align-items:center; border-radius:30px; padding:4px 10px; font-size:11px; font-weight:700; white-space:nowrap }
.PASS { background:#e1f6eb; color:#146745 }
.FAIL { background:#fce7ec; color:#aa2148 }
.SKIP { background:#fff2d9; color:#915100 }
.type-tag { color:#4b6556; background:#edf4ee }
.review { width:100%; justify-content:space-between; border:0; background:#f2f6f3; color:#31513f; font-size:12px; text-align:left; padding:12px }
.review:hover { background:#e3f6ea; color:var(--brand) }
.table-wrap { overflow:auto }
table { width:100%; border-collapse:collapse; text-align:left; font-size:13px }
th,td { padding:10px 9px; border-bottom:1px solid #e8efe9 }
th { background:#f1f6f2; color:#51645a; font-size:11.5px; font-weight:600; white-space:nowrap }
th:first-child { border-radius:7px 0 0 7px }
th:last-child { border-radius:0 7px 7px 0 }
tbody tr:last-child td { border:0 }
.num { text-align:right; white-space:nowrap }
.link { cursor:pointer }
.link:hover,.item:hover { background:#f0f8f2 }
.link button,th button,.text-btn { border:0; padding:0; font:inherit; background:transparent; color:inherit; gap:4px }
.link button { color:var(--brand); font-weight:600; text-align:left; overflow-wrap:anywhere }
.link .num button { min-width:19px; justify-content:flex-end }
.link button:hover,.text-btn:hover,th button:hover { text-decoration:underline }
.link .PASS-text { color:#047857 }
.link .FAIL-text { color:#be284d }
.link .SKIP-text { color:#a35d04 }
.distribution { width:29%; min-width:92px }
.bar { height:8px }
th button span { font-size:12px; color:#6f8a7a }
.text-btn { color:var(--brand); font-size:13px; font-weight:600 }
.item { border:0; border-radius:0; width:100%; padding:11px 2px; border-bottom:1px solid var(--border); font-size:13px; text-align:left; gap:12px }
.item:last-child { border:0 }
.item-main { flex:1; min-width:0 }
.item-title,.item-sub { display:block; white-space:nowrap; overflow:hidden; text-overflow:ellipsis }
.item-id,.case-id { font-size:12px; font-weight:700; color:var(--brand) }
.item-side,.item-sub,.empty-note { font-size:12px; font-weight:400; color:var(--muted) }
.empty-note { padding:22px 0; text-align:center }
.toolbar { margin:0 0 15px }
#search { flex:1 0 200px }
select { max-width:100% }
.controls { justify-content:space-between; margin:16px 0 10px }
.filters { gap:6px }
.filters button { padding:7px 12px }
.filters span { opacity:.8; font-size:12px }
#visibleCount { font-size:13px }
.case-list-head { margin:12px 0 0; scroll-margin-top:70px }
.case-nav button { font-size:12px }
.case-nav button:not(.text-btn) { padding:5px 8px }
.case-nav [data-icon="next"],.case-nav [data-case-step="1"] { flex-direction:row-reverse }
.case-detail-nav { justify-content:space-between; padding-bottom:12px; margin-bottom:13px; border-bottom:1px solid var(--border) }
.text-btn:disabled { text-decoration:none }
@media screen {
    .test-case.off-page,.case-focused .test-case:not(.focused-case),
    .case-focused .toolbar,.case-focused .controls,.case-focused .case-list-head { display:none }
}
.test-case { margin:10px 0; scroll-margin-top:100px }
summary { cursor:pointer; padding:14px 16px; display:flex; align-items:center; gap:13px; list-style:none; border-radius:12px }
summary::-webkit-details-marker { display:none }
summary::before { content:"›"; color:var(--brand); font-size:22px }
details[open] summary::before { transform:rotate(90deg) }
summary:hover { background:#f0f8f3 }
.case-title { flex:1; min-width:0; overflow-wrap:anywhere }
.scenario { font-weight:600; margin-top:3px }
.content { padding:18px; background:#f5faf6; border-top:1px solid var(--border); overflow-wrap:anywhere }
.content h3 { margin:16px 0 8px }
.comparison { margin-top:14px }
.result-box { padding:14px 16px; white-space:pre-wrap; overflow-wrap:anywhere }
.label { font-size:12px; font-weight:700; margin-bottom:6px }
.red { color:#ac2147 }
.evidence { width:100%; max-width:900px; border:1px solid var(--border); border-radius:10px; cursor:zoom-in }
.diagnostic-actions,.dialog-heading { display:flex; align-items:center; flex-wrap:wrap; gap:10px 16px }
.dialog-heading { justify-content:space-between }
dialog { border:0; border-radius:14px; padding:16px; max-width:96vw; max-height:96vh }
dialog::backdrop { background:#000b }
dialog img { display:block; max-width:88vw; max-height:78vh; object-fit:contain; margin-top:10px }
#logViewer { width:min(860px, 94vw) }
#logText { max-height:68vh; overflow:auto; padding:12px; border:1px solid var(--border); border-radius:8px;
    background:var(--surface); white-space:pre-wrap; overflow-wrap:anywhere; font-size:12px }
footer { text-align:center; padding:5px 18px 26px; font-size:12px }
""";

    private static final String CSS_PART_2 = """
@media(max-width:1280px) {
    :root { --nav:222px }
    main { padding:16px }
    .topbar { --topbar-gutter:16px }
    .panel { padding:14px }
    td,th { padding:10px 6px }
    .distribution { width:22% }
    .grid2 { grid-template-columns:minmax(0,.85fr) minmax(0,1.42fr) }
}
@media screen and (min-width:1151px) {
    body.sidebar-open { padding-left:var(--nav) }
    .sidebar-open .topbar { padding-left:var(--topbar-gutter) }
}
@media screen and (max-width:1150px) {
    .sidebar { width:260px }
    .sidebar-open .scrim { display:block; position:fixed; inset:0; background:#101c1477; z-index:25; border:0; border-radius:0 }
}
@media(max-width:960px) {
    .kpis { grid-template-columns:repeat(3,minmax(0,1fr)) }
    .grid2,.grid2.pair,.comparison { grid-template-columns:1fr }
    .overview { justify-content:center; gap:26px }
    .distribution { width:32% }
    h2 { font-size:18px }
}
@media(max-width:650px) {
    main { padding:12px }
    .topbar { --topbar-gutter:10px }
    .actions { gap:2px }
    .kpi-value svg { display:none }
    .kpis { grid-template-columns:repeat(2,minmax(0,1fr)); gap:8px }
    .panel { padding:12px }
    .overview { gap:10px }
    .donut { width:124px }
    .legend { min-width:110px }
    .legend button { font-size:12px }
    .distribution { display:none }
    td,th { padding:10px 5px; font-size:11px }
    th button { gap:1px }
    .toolbar > * { flex:1 1 125px }
    .filters button { font-size:12px; padding:6px 8px }
    summary { flex-wrap:wrap; padding:10px; gap:8px }
    .case-title { flex:1 1 85% }
    .content { padding:10px }
    .item { flex-wrap:wrap; gap:4px }
    .item-main { flex-basis:100%; order:2 }
    .item-side { margin-left:auto }
    h2 { font-size:16px }
}
@media(prefers-reduced-motion:reduce) { * { transition:none!important } }
@media print {
    * { print-color-adjust:exact }
    body { padding:0; background:white }
    .topbar { position:static; padding:0 0 10px }
    .sidebar,.nav-toggle,.heading button,.scrim,.actions,.toolbar,.controls,.case-list-head,.case-nav,dialog,.text-btn,.review,.kpi-value svg,footer { display:none!important }
    .print-meta { display:flex; font-size:11px; flex-wrap:wrap; gap:5px 15px; margin:10px 0 }
    .print-meta .info-row span { color:var(--ink) }
    .print-meta .browser-info { display:contents }
    main { padding:0 }
    .table-wrap { overflow:visible }
    .panel,.kpi,.test-case { box-shadow:none; break-inside:avoid }
    .kpis { grid-template-columns:repeat(3,minmax(0,1fr)) }
    .grid2 { display:block }
    .grid2 .panel { margin-top:12px }
    .item-title,.item-sub { white-space:normal }
}
@media screen and (min-width:1151px) and (max-width:1280px) {
    .sidebar-info { padding:14px }
    .info-row.version { gap:5px }
    .info-row.version span:last-child { font-size:11px }
    .overview { gap:10px }
    .legend { min-width:115px }
    .kpi-value svg { display:none }
}
@media screen and (min-width:961px) and (max-width:1280px) {
    .grid2 .distribution { min-width:64px; width:17% }
    .grid2 th,.grid2 td { padding:10px 5px }
    .grid2 th button { gap:2px }
}
@media screen and (max-width:390px) {
    .topbar { gap:6px }
    .heading { gap:5px }
    .sidebar-info { padding:14px 16px }
}
""";

    /* ======================= SCRIPT ======================= */

    private static final String JS_PART_1 = """
(() => {
    'use strict';
    const reportSource = new Blob(['<!DOCTYPE html>\\n',document.documentElement.outerHTML],
        {type:'text/html;charset=utf-8'});
    const $ = id => document.getElementById(id);
    const paths = {
        home:'m3 10 9-7 9 7M5 9v12h14V9M9 21v-7h6v7',
        list:'M9 5h12M9 12h12M9 19h12M3 5h1M3 12h1M3 19h1',
        print:'M6 9V3h12v6M6 17H3V9h18v8h-3M6 14h12v7H6zM17 11.5h1',
        pass:'M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0M7.5 12l3 3L17 9',
        fail:'M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0M8.5 8.5l7 7m0-7-7 7',
        skip:'M5 5l10 7-10 7zM19 5v14',
        time:'M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0M12 6v6l4 2',
        rate:'M4 17l6-6 4 4 7-9m-6 0h6v6',
        next:'M5 12h14m-6-6 6 6-6 6',
        back:'M19 12H5m6-6-6 6 6 6',
        up:'M6 18 18 6M7 6h11v11',
        menu:'M3 6h18M3 12h18M3 18h18',
        download:'M12 3v12M7 10l5 5 5-5M4 16v5h16v-5'
    };
    function icon(key,size=16) {
        return `<svg aria-hidden="true" width="${size}" height="${size}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><path d="${paths[key]}"/></svg>`;
    }
    document.querySelectorAll('[data-icon]').forEach(el =>
        el.insertAdjacentHTML('afterbegin',icon(el.dataset.icon)));
    const esc = value => String(value ?? '').replaceAll('&','&amp;').replaceAll('<','&lt;')
        .replaceAll('>','&gt;').replaceAll('"','&quot;').replaceAll("'",'&#39;');
    const data = [...document.querySelectorAll('.test-case')].map((el,index) => ({
        el, index, module:el.dataset.module || 'Other', type:el.dataset.type || 'Other',
        status:el.dataset.status, dur:Number(el.dataset.duration)||0, id:el.dataset.caseId,
        scenario:el.dataset.scenario, reason:el.dataset.reason,
        text:[el.dataset.caseId, el.dataset.scenario, el.dataset.module, el.dataset.type, el.dataset.reason,
              ...Array.from(el.querySelectorAll('summary, .content > :not(.case-detail-nav)'), node=>node.textContent)]
            .join(' ').toLowerCase()
    }));
    const statuses = ['PASS','FAIL','SKIP'];
    const names = {ALL:'All', PASS:'Passed', FAIL:'Failed', SKIP:'Skipped'};
    const colors = {PASS:'var(--green)',FAIL:'var(--red)',SKIP:'var(--amber)'};
    const compare = new Intl.Collator(undefined,{numeric:true,sensitivity:'base'}).compare;
    const unique = (list,key) => [...new Set(list.map(d => d[key]))].sort(compare);
    const dash = $('dashboard'), explorer = $('explorer');
    const navToggle = $('navToggle'), compactNav = window.matchMedia('(max-width:1150px)');
    let desktopNavOpen = true;
    const moduleSelect = $('moduleFilter'), typeSelect = $('typeFilter');
    const pageSize = 10;
    let scope = '', status = 'ALL', shown = [], casePage = 0, scrollYBefore = 0, previousTarget;
    let focusedCase = null;
    const sortState = {type:['name',1],module:['name',1]};
    function stats(list) {
        const s = {total:list.length,PASS:0,FAIL:0,SKIP:0,dur:0};
        for (const d of list) { s[d.status]++; s.dur+=d.dur; }
        s.rate = s.total ? s.PASS*100/s.total : 0;
        return s;
    }
    function fmt(ms) {
        if (ms<1000) return ms+' ms';
        const s=Math.round(ms/1000), m=Math.floor(s/60);
        if (!m) return s+' s';
        return (m>=60 ? Math.floor(m/60)+'h ' : '') + m%60+'m '+s%60+'s';
    }
    const rate = s => s.total ? s.rate.toFixed(1)+'%' : '—';
    function bar(s, cls='bar') {
        return '<span class="'+cls+'">'+statuses.map(k =>
            `<i style="width:${s.total ? 100*s[k]/s.total : 0}%;background:${colors[k]}" title="${s[k]} ${names[k].toLowerCase()}"></i>`).join('')+'</span>';
    }
    function card(label,value,key,color,filter,order='run') {
        const hint = key==='time' ? 'View slowest tests first' : key==='rate' ? 'View passed tests. Rate includes skipped tests in the total.' : 'View '+label.toLowerCase();
        return `<button class="kpi" style="--accent:${color}" data-status="${filter}" data-order="${order}" title="${hint}">
            <span class="line"><span class="symbol">${icon(key,14)}</span>${label}</span>
            <span class="kpi-value">${value}${icon('up',15)}</span></button>`;
    }
    function overview(s) {
        let start=0;
        const arcs=statuses.map(k => {
            if (!s[k]) return '';
            const size=100*s[k]/s.total;
            const arc=`<circle class="arc" cx="60" cy="60" r="50" stroke="${colors[k]}" pathLength="100"
                stroke-dasharray="${size} ${100-size}" stroke-dashoffset="${-start}" data-status="${k}">
                <title>${names[k]} · ${s[k]} of ${s.total}</title></circle>`;
            start+=size;
            return arc;
        }).join('');
        const legend=statuses.map(k =>
            `<button data-status="${k}" data-share="${s.total ? (100*s[k]/s.total).toFixed(1)+'%' : '—'}">
            <span class="dot" style="background:${colors[k]}"></span>${names[k]}<b>${s[k]}</b>${icon('up',13)}</button>`).join('');
        const flag=s.FAIL?'FAIL':s.SKIP?'SKIP':s.total?'PASS':'';
        const verdict=s.FAIL?'Failures found':s.SKIP?'Needs attention':s.total?'All passed':'No tests';
        const count=s.FAIL || s.SKIP;
        const message=count ? 'Review '+count+(s.FAIL?' failed':' skipped')+' test'+(count===1?'':'s') : 'View all test cases';
        return `<section class="panel overview-panel">
            <div class="section-head"><h3>Execution overview</h3><span class="verdict ${flag}">${verdict}</span></div>
            <div class="overview"><div class="donut">
            <svg viewBox="0 0 120 120" fill="none" stroke-width="12" aria-hidden="true">
            <circle cx="60" cy="60" r="50" stroke="#e7efe9"/>${arcs}</svg>
            <div class="center" title="Passed divided by all tests"><strong>${rate(s)}</strong><small>Pass rate</small></div></div>
            <div class="legend">${legend}</div></div>
            <button class="review" data-status="${count?flag:'ALL'}">${message}${icon('next')}</button></section>`;
    }
    function table(key,list) {
        const first=key==='type'?'Test type':'Module';
        const columns=[['name',first],['total','Total'],['PASS','Pass'],['FAIL','Fail'],['SKIP','Skip'],['','Distribution'],['rate','Pass rate']];
        const [sort,dir]=sortState[key];
        const groups=unique(list,key).map(name=>({name,...stats(list.filter(d=>d[key]===name))}));
        groups.sort((a,b)=>dir*(sort==='name'?compare(a.name,b.name):a[sort]-b[sort]));
        const head=columns.map(([k,label])=>{
            if (!k) return '<th class="distribution">Distribution</th>';
            const active=k===sort;
            return `<th class="${k==='name'?'':'num'}" aria-sort="${active?(dir>0?'ascending':'descending'):'none'}"><button data-sort="${k}">${label}<span aria-hidden="true">${active?(dir>0?'↑':'↓'):'↕'}</span></button></th>`;
        }).join('');
        const rows=groups.map(s=>{
            const name=esc(s.name);
            const counts=statuses.map(k=>
                `<td class="num"><button class="${k}-text" data-status="${k}" aria-label="${name}, ${s[k]} ${names[k]}">${s[k]}</button></td>`).join('');
            return `<tr class="link" data-group="${name}"><td><button>${name}</button></td>
                <td class="num">${s.total}</td>${counts}<td class="distribution">${bar(s)}</td>
                <td class="num"><b>${rate(s)}</b></td></tr>`;
        }).join('');
        return `<div class="section-head"><h3>Results by ${first.toLowerCase()}</h3></div>
            <div class="table-wrap"><table aria-label="Results by ${first.toLowerCase()}"><thead><tr>${head}</tr></thead>
            <tbody>${rows || '<tr><td colspan="7" class="empty-note">No test cases recorded.</td></tr>'}</tbody></table></div>`;
    }
    function items(list,slow) {
        return list.map(d=>`<button class="item" data-idx="${d.index}">
            <span class="item-id">${esc(d.id)}</span>
            <span class="item-main"><span class="item-title">${esc(d.scenario)}</span>
            <span class="item-sub">${esc(d.module+' · '+(!slow && d.reason ? d.reason : d.type))}</span></span>
            <span class="item-side">${fmt(d.dur)}</span></button>`).join('')
            || '<p class="empty-note">'+(slow?'No tests recorded.':'No failed or skipped tests.')+'</p>';
    }
    const scoped = () => scope ? data.filter(d=>d.module===scope) : data;
    function renderDashboard() {
        const list=scoped(), s=stats(list);
        const review=['FAIL','SKIP'].flatMap(k=>list.filter(d=>d.status===k));
        const slow=list.slice().sort((a,b)=>b.dur-a.dur);
        dash.innerHTML='<div class="kpis">'
            +card('Total tests',s.total,'list','var(--brand)','ALL')
            +card('Passed',s.PASS,'pass','var(--green)','PASS')
            +card('Failed',s.FAIL,'fail','var(--red)','FAIL')
            +card('Skipped',s.SKIP,'skip','var(--amber)','SKIP')
            +card('Pass rate',rate(s),'rate','#28836b','PASS')
            +card('Duration',fmt(s.dur),'time','#536c5e','ALL','slow')+'</div>'
            +'<div class="grid2">'+overview(s)+'<section class="panel" data-key="type">'+table('type',list)+'</section></div>'
            +(scope?'':'<section class="panel" data-key="module">'+table('module',list)+'</section>')
            +'<div class="grid2 pair"><section class="panel"><div class="section-head"><h3>Failed and skipped tests</h3>'
            +(review.length?'<button class="text-btn" data-status="REVIEW">View all ('+review.length+')</button>':'')
            +'</div>'+items(review.slice(0,5),false)+'</section>'
            +'<section class="panel"><div class="section-head"><h3>Slowest test cases</h3><button class="text-btn" data-order="slow" data-status="ALL">View all</button></div>'
            +items(slow.slice(0,5),true)+'</section></div>';
        const center=dash.querySelector('.center');
        dash.querySelectorAll('.arc,.legend button').forEach(el=>{
            const k=el.dataset.status;
            const reset=()=>{center.firstElementChild.textContent=rate(s);center.lastElementChild.textContent='Pass rate';};
            const highlight=()=>{
                center.firstElementChild.textContent=dash.querySelector('.legend [data-status="'+k+'"]').dataset.share;
                center.lastElementChild.textContent=names[k];
            };
            el.onmouseenter=el.onfocus=highlight;
            el.onmouseleave=el.onblur=reset;
        });
    }
""";

    private static final String JS_PART_2 = """
    function options(select,label,values,value='') {
        select.replaceChildren(new Option(label,''),...values.map(v=>new Option(v,v)));
        select.value=values.includes(value)?value:'';
    }
    function setTypes(value='') {
        options(typeSelect,'All test types',unique(data.filter(d=>!moduleSelect.value||moduleSelect.value===d.module),'type'),value);
    }
    function syncExpand() {
        $('expand').disabled=!shown.length;
        $('expand').textContent=shown.length && shown.every(d=>d.el.open)?'Collapse all':'Expand all';
    }
    function renderCasePage() {
        const start=casePage*pageSize, end=Math.min(start+pageSize,shown.length);
        const pages=Math.ceil(shown.length/pageSize);
        shown.forEach((d,i)=>d.el.classList.toggle('off-page',i<start || i>=end));
        $('previousPage').disabled=casePage===0;
        $('nextPage').disabled=casePage+1>=pages;
        $('casePages').hidden=pages<2;
        const range=shown.length ? `${start+1}–${end} of ${shown.length}` : '0';
        $('visibleCount').textContent=`Showing ${range} matching tests`
            +(pages>1 ? ` · Page ${casePage+1} of ${pages}` : '');
    }
    function setFocusedCase(test) {
        focusedCase?.el.classList.remove('focused-case');
        focusedCase=test;
        focusedCase?.el.classList.add('focused-case');
        explorer.classList.toggle('case-focused',Boolean(focusedCase));
        $('backToCases').hidden=!focusedCase;
    }
    function showCase(index) {
        const test=shown[index];
        if (!test) return;
        casePage=Math.floor(index/pageSize);
        renderCasePage();
        setFocusedCase(test);
        test.el.open=true;
        test.el.querySelector('summary').focus({preventScroll:true});
        window.scrollTo(0,0);
    }
    function showCaseList() {
        const test=focusedCase;
        setFocusedCase(null);
        test.el.querySelector('summary').focus({preventScroll:true});
        test.el.scrollIntoView({block:'start'});
    }
    function applyFilters() {
        $('viewTitle').textContent=moduleSelect.value ? moduleSelect.value+' test cases' : 'Test cases';
        const q=$('search').value.trim().toLowerCase();
        const inModule=data.filter(d=>!moduleSelect.value||d.module===moduleSelect.value);
        const matches=inModule.filter(d=>(!typeSelect.value||d.type===typeSelect.value)&&(!q||d.text.includes(q)));
        const s=stats(matches);
        s.ALL=s.total; s.REVIEW=s.FAIL+s.SKIP;
        const choices=['ALL',...statuses];
        if (status==='REVIEW') choices.push('REVIEW');
        $('filters').innerHTML=choices.map(k=>`<button class="filter ${k===status?'active':''}" aria-pressed="${k===status}" data-status="${k}">${names[k]||'Failed + skipped'} <span>${s[k]}</span></button>`).join('');
        shown=matches.filter(d=>status==='ALL'||(status==='REVIEW'?d.status!=='PASS':d.status===status));
        const sort=$('order').value;
        if (sort==='id') shown.sort((a,b)=>compare(a.id,b.id));
        if (sort==='slow'||sort==='fast') shown.sort((a,b)=>(a.dur-b.dur)*(sort==='slow'?-1:1));
        const cases=$('cases');
        cases.replaceChildren();
        shown.forEach((d,i)=>{
            d.el.querySelector('[data-case-step="-1"]').disabled=i===0;
            d.el.querySelector('[data-case-step="1"]').disabled=i===shown.length-1;
            cases.append(d.el);
        });
        casePage=0;
        renderCasePage();
        $('empty').hidden=!!shown.length;
        $('export').disabled=!shown.length;
        syncExpand();
    }
    function setView(exploring) {
        $('viewTitle').textContent=exploring?'Test cases':scope||'Home Dashboard';
        dash.hidden=exploring;
        explorer.hidden=!exploring;
    }
    function openTests({module=scope,type='',filter='ALL',order='run',test=null}={}) {
        scrollYBefore=window.scrollY;
        previousTarget=document.activeElement;
        moduleSelect.value=module;
        setTypes(type);
        status=filter;
        $('search').value='';
        $('order').value=order;
        setFocusedCase(null);
        data.forEach(d=>d.el.open=d===test);
        setView(true);
        applyFilters();
        window.scrollTo(0,0);
        if (test) showCase(shown.indexOf(test));
        else $('search').focus({preventScroll:true});
    }
    function back() {
        setView(false);
        if(previousTarget) previousTarget.focus({preventScroll:true});
        window.scrollTo(0,scrollYBefore);
    }
    function setSidebar(open) {
        document.body.classList.toggle('sidebar-open',open);
        navToggle.setAttribute('aria-expanded',String(open));
        const label=open?'Collapse test modules':'Expand test modules';
        navToggle.setAttribute('aria-label',label);
        navToggle.title=label;
    }
    function closeMobileSidebar() {
        if (compactNav.matches) setSidebar(false);
    }
    function dashboard(module='') {
        scope=module;
        closeMobileSidebar();
        setView(false);
        document.querySelectorAll('.nav-mod').forEach(b=>b.classList.toggle('active',b.dataset.module===scope));
        renderDashboard();
        window.scrollTo(0,0);
    }
    const modules=[...new Set(data.map(d=>d.module))];
    options(moduleSelect,'All modules',modules);
    modules.forEach(m=>{
        const s=stats(data.filter(d=>d.module===m));
        const b=document.createElement('button');
        b.className='nav-mod';
        b.dataset.module=m;
        b.innerHTML=`<span class="nav-row"><span class="nav-name">${esc(m)}</span><span class="nav-badge">${s.total}</span></span>`+bar(s,'mini');
        b.onclick=()=>{
            dashboard(m);
            if (compactNav.matches) navToggle.focus({preventScroll:true});
        };
        $('moduleNav').append(b);
    });
    $('home').onclick=()=>dashboard();
    navToggle.onclick=()=>{
        const open=navToggle.getAttribute('aria-expanded')==='false';
        if (!compactNav.matches) desktopNavOpen=open;
        setSidebar(open);
    };
    $('scrim').onclick=()=>{
        closeMobileSidebar();
        navToggle.focus();
    };
    compactNav.addEventListener('change',()=>setSidebar(!compactNav.matches && desktopNavOpen));
    $('printMeta').innerHTML=document.querySelector('.sidebar-info').innerHTML;
    $('print').onclick=()=>window.print();
    $('download').onclick=()=>downloadFile(reportSource,'Ascon-Test-Report.html');
    dash.onclick=e=>{
        const sort=e.target.closest('[data-sort]'), row=e.target.closest('[data-group]');
        const key=e.target.closest('[data-key]')?.dataset.key;
        const item=e.target.closest('[data-idx]'), action=e.target.closest('[data-status]');
        if (sort) {
            const column=sort.dataset.sort, [old,dir]=sortState[key];
            sortState[key]=[column,column===old?-dir:column==='name'?1:-1];
            const panel=sort.closest('[data-key]');
            panel.innerHTML=table(key,scoped());
            panel.querySelector('[data-sort="'+column+'"]').focus({preventScroll:true});
        } else if (item) {
            const test=data[Number(item.dataset.idx)];
            openTests({module:test.module,test});
        } else if (key==='module' && row && !action) {
            dashboard(row.dataset.group);
        } else if (row || action) {
            openTests({module:key==='module'?row.dataset.group:scope,type:key==='type'?row.dataset.group:'',
                filter:action?.dataset.status, order:action?.dataset.order});
        }
    };
    $('filters').onclick=e=>{
        const b=e.target.closest('button');
        if(!b) return;
        status=b.dataset.status;
        applyFilters();
        $('filters').querySelector('[data-status="'+status+'"]').focus({preventScroll:true});
    };
    $('search').oninput=typeSelect.onchange=$('order').onchange=applyFilters;
    moduleSelect.onchange=()=>{setTypes(typeSelect.value);applyFilters();};
    $('backToCases').onclick=showCaseList;
    $('casePages').onclick=e=>{
        const button=e.target.closest('button');
        if (!button || button.disabled) return;
        casePage+=button.id==='nextPage'?1:-1;
        renderCasePage();
        if (button.disabled) $('casePages').querySelector('button:enabled').focus({preventScroll:true});
        $('caseListHead').scrollIntoView({block:'nearest'});
    };
    $('cases').onclick=e=>{
        const button=e.target.closest('[data-case-step]');
        if (!button || button.disabled) return;
        const current=button.closest('.test-case');
        const index=shown.findIndex(d=>d.el===current);
        current.open=false;
        showCase(index+Number(button.dataset.caseStep));
    };
    $('clear').onclick=()=>{
        moduleSelect.value='';
        setTypes();
        $('search').value='';
        status='ALL'; $('order').value='run';
        applyFilters();
    };
    $('expand').onclick=()=>{
        const open=shown.some(d=>!d.el.open);
        shown.forEach(d=>d.el.open=open);
        syncExpand();
    };
    $('cases').addEventListener('toggle',syncExpand,true);
    function downloadFile(file,name) {
        const url=URL.createObjectURL(file);
        const link=document.createElement('a');
        link.download=name; link.href=url; link.click();
        setTimeout(()=>URL.revokeObjectURL(url),1500);
    }
    $('export').onclick=()=>{
        const cell=v=>{
            let s=String(v??'');
            if (/^[=+@-]/.test(s.trimStart())) s="'"+s;
            return '"'+s.replaceAll('"','""')+'"';
        };
        const rows=[['Test ID','Module','Scenario','Type','Status','Duration (ms)','Reason'],
            ...shown.map(d=>[d.id,d.module,d.scenario,d.type,d.status,d.dur,d.reason])];
        const csv=rows.map(row=>row.map(cell).join(',')).join('\\r\\n');
        downloadFile(new Blob(['\\uFEFF',csv],{type:'text/csv;charset=utf-8'}),'Ascon-test-results.csv');
    };
    function evidenceFilename(trigger,suffix) {
        const id=trigger.closest('.test-case').dataset.caseId;
        return id.replace(/[^a-zA-Z0-9_-]/g,'_')+'-'+suffix;
    }
    const viewer=$('viewer'), fullImage=$('fullImage'), downloadImage=$('downloadImage');
    function showImage(trigger,src,title,suffix) {
        $('imageTitle').textContent=title;
        fullImage.src=src;
        fullImage.alt=title;
        downloadImage.href=src;
        downloadImage.download=evidenceFilename(trigger,suffix);
        viewer.showModal();
    }
    document.querySelectorAll('.evidence').forEach(img=>{
        img.tabIndex=0;
        img.setAttribute('role','button');
        img.setAttribute('aria-haspopup','dialog');
        img.onclick=()=>showImage(img,img.src,'Screenshot evidence','screenshot.png');
        img.onkeydown=e=>{if(e.key==='Enter'||e.key===' '){e.preventDefault();img.click();}};
    });
    $('closeViewer').onclick=()=>viewer.close();
    viewer.onclose=()=>{
        fullImage.removeAttribute('src');
        downloadImage.removeAttribute('href');
    };
    document.querySelectorAll('.snapshot-button').forEach(button=>{
        button.onclick=()=>showImage(button,button.dataset.image,'Console and network snapshot','browser-snapshot.png');
    });
    const logViewer=$('logViewer'), logText=$('logText');
    let logFilename='browser.jsonl';
    document.querySelectorAll('.log-button').forEach(button=>{
        button.onclick=()=>{
            logFilename=evidenceFilename(button,'browser.jsonl');
            logText.textContent=button.nextElementSibling.content.textContent;
            logViewer.showModal();
        };
    });
    $('downloadLog').onclick=()=>downloadFile(new Blob([logText.textContent],{type:'text/plain;charset=utf-8'}),logFilename);
    $('closeLog').onclick=()=>logViewer.close();
    logViewer.onclose=()=>{logText.textContent='';};
    document.addEventListener('keydown',e=>{
        if (viewer.open || logViewer.open || e.ctrlKey || e.metaKey || e.altKey) return;
        if(e.key==='Escape') {
            if(compactNav.matches && navToggle.getAttribute('aria-expanded')==='true') $('scrim').click();
            else if (!explorer.hidden && focusedCase) showCaseList();
            else if (!explorer.hidden && !e.defaultPrevented && !(e.target===$('search') && $('search').value)) back();
        }
        if(e.key==='/'&&!e.target.matches('input,select,textarea')){
            e.preventDefault();closeMobileSidebar();
            if(explorer.hidden) openTests();
            else if (focusedCase) showCaseList();
            $('search').focus();
        }
    });
    setSidebar(!compactNav.matches);
    dashboard();
})();
""";
}
