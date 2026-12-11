import { useCallback, useEffect, useRef, useState } from 'react';
import { createRoot } from 'react-dom/client';
import {
  Activity, Box, CalendarDays, Check, CheckCircle2, ChevronDown, CircleAlert,
  ClipboardCheck, Clock3, Code2, Download, FileCheck2, FileCode2, FileText, FlaskConical,
  Globe2, History, Layers3, LayoutDashboard, Link2, ListChecks, LoaderCircle, LogOut, Menu, Monitor,
  PanelLeft, Play, ScanLine, Search, Server, Wrench, X,
} from 'lucide-react';
import { SignIn } from './sign-in.jsx';
import './styles.css';

const primaryNav = [
  ['overview', 'Overview', LayoutDashboard],
  ['plans', 'Test plans', ClipboardCheck],
  ['history', 'Run history', History],
  ['suites', 'Project suites', Layers3],
];
const suiteIcons = { LoginTest: CheckCircle2, PannelTest: PanelLeft, DashboardTest: LayoutDashboard, AssetListTest: Box };
const statusLabel = { passed: 'Passed', failed: 'Failed', skipped: 'Skipped' };
const environmentLabel = { local: 'Local', testing: 'Testing' };
const formatNumber = new Intl.NumberFormat();
const dateTime = new Intl.DateTimeFormat(undefined, { month: 'short', day: 'numeric', hour: 'numeric', minute: '2-digit' });
const emptyWorkspace = { runs: [], plans: [], suites: [], environments: [] };

function initialView() {
  const view = window.location.hash.slice(1);
  return primaryNav.some(([id]) => id === view) ? view : 'overview';
}

async function request(path, body) {
  const response = await fetch('/api/' + path, body ? {
    method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body),
  } : undefined);
  const payload = await response.json();
  if (response.status === 401 && !path.startsWith('auth/')) window.dispatchEvent(new Event('studio:signout'));
  if (!response.ok) throw new Error(payload.error || 'The workspace request failed.');
  return payload;
}

function formattedDate(date) {
  return date && Number.isFinite(Date.parse(date)) ? dateTime.format(new Date(date)) : '—';
}

function elapsed(ms) {
  if (ms == null) return '—';
  const seconds = Math.round(ms / 1000);
  return seconds < 60 ? seconds + 's' : Math.floor(seconds / 60) + 'm ' + seconds % 60 + 's';
}

function sourceName(run) {
  return run.environment === 'console' ? 'Website' : environmentLabel[run.environment] || run.environment || 'Project';
}

function Status({ status }) {
  return <span className={'status ' + status}><span aria-hidden="true" />{statusLabel[status]}</span>;
}

function Empty({ icon: Icon, title, description }) {
  return <div className="empty"><span className="icon-tile"><Icon size={20} /></span>
    <strong>{title}</strong><p>{description}</p></div>;
}

function SectionHeader({ title, subtitle, action }) {
  return <div className="section-header"><div><h2>{title}</h2>{subtitle && <p>{subtitle}</p>}</div>{action}</div>;
}

function Discover({ url, setUrl, startScan, busy, compact = false }) {
  return <section className={'discover' + (compact ? ' compact' : '')} aria-labelledby="discover-title">
    <div className="discover-content">
      <h2 id="discover-title">Analyze a website</h2>
      <p>Discover pages and check their page view and heading name.</p>
      <form className="discover-form" onSubmit={startScan}>
        <div className="url-field"><Globe2 size={20} /><input required aria-label="Website URL"
          placeholder="https://your-app.example" spellCheck="false" autoComplete="url" value={url}
          onChange={event => setUrl(event.target.value)} /></div>
        <button type="submit" className="button discovery-button" disabled={busy}><ScanLine size={18} />Discover website</button>
      </form>
      <div className="discover-meta"><span><Check size={14} />Same-origin discovery</span>
        <span className="maintenance-label"><Wrench size={14} />AI integration under maintenance</span></div>
    </div>
    <div className="discover-art" aria-hidden="true">
      <span className="orbit orbit-one" /><span className="orbit orbit-two" /><span className="orbit orbit-three" />
      <span className="art-line line-one" /><span className="art-line line-two" />
      <span className="art-node node-globe"><Globe2 size={25} strokeWidth={1.55} /></span>
      <span className="art-node node-scan"><ScanLine size={30} strokeWidth={1.55} /></span>
      <span className="art-node node-check"><FileCheck2 size={23} strokeWidth={1.55} /></span>
    </div>
  </section>;
}

function Metrics({ runs }) {
  const latest = runs[0]?.summary;
  const metrics = [
    ['Recorded runs', formatNumber.format(runs.length), 'Available in this workspace', History, 'aurora'],
    ['Latest pass rate', latest ? latest.passPercentage.toFixed(1) + '%' : '—', 'Most recent execution', Activity, 'teal'],
    ['Tests passed', latest ? formatNumber.format(latest.passed) : '—', 'Most recent execution', CheckCircle2, 'green'],
    ['Needs review', latest ? formatNumber.format(latest.failed + latest.skipped) : '—', 'Failed or skipped in latest run', CircleAlert, 'crimson'],
  ];
  return <div className="metrics">{metrics.map(([label, value, hint, Icon, color]) =>
    <section className="metric" key={label}><span className={'icon-tile ' + color}><Icon size={18} /></span>
      <span className="metric-label">{label}</span><strong>{value}</strong><small>{hint}</small></section>)}</div>;
}

function RunsTable({ runs, openRun, showRequester = false }) {
  if (!runs.length) return <Empty icon={History} title="No matching runs" description="Completed executions will appear here with their reports." />;
  return <div className="table-scroll"><table className="runs-table">
    <thead><tr><th scope="col">Run</th><th scope="col">Source</th><th scope="col">Result</th><th scope="col">Tests</th><th scope="col">Started</th>
      {showRequester && <th scope="col">Requester IP</th>}
      <th scope="col"><span className="sr-only">Open details</span></th></tr></thead>
    <tbody>{runs.map(run => <tr key={run.id}>
      <td><button className="run-name" onClick={() => openRun(run)}>
        <span className="run-icon">{run.url ? <Globe2 size={16} /> : <FlaskConical size={16} />}</span><span>{run.name}</span>
      </button></td>
      <td><span className="source-tag">{sourceName(run)}</span></td>
      <td><Status status={run.status} />
        {run.summary.skipped > 0 && <span className="run-skipped">{run.summary.skipped} skipped</span>}
      </td>
      <td>{run.summary.total}</td><td className="date-col">{formattedDate(run.date)}</td>
      {showRequester && <td className="ip-col">{run.requesterIp || '—'}</td>}
      <td><button className="icon-button report-open" aria-label={'Open report for ' + run.name}
        onClick={() => openRun(run)}><FileText size={16} /></button></td>
    </tr>)}</tbody>
  </table></div>;
}

function SuiteList({ suites, openSuite }) {
  return <div className="shortcut-list">{suites.map(suite => {
    const Icon = suiteIcons[suite.id] || ListChecks;
    return <button key={suite.id} className="suite-shortcut" onClick={() => openSuite(suite.id)}>
      <span className="icon-tile neutral"><Icon size={18} /></span>
      <span><strong>{suite.name}</strong><small>{suite.total} test cases</small></span>
    </button>;
  })}</div>;
}

function savePlan(plan) {
  const link = document.createElement('a');
  const url = URL.createObjectURL(new Blob([JSON.stringify(plan, null, 2)], { type: 'application/json' }));
  link.href = url;
  link.download = 'website-test-plan.json';
  link.click();
  setTimeout(() => URL.revokeObjectURL(url), 1500);
}

function PlanEditor({ plan, selected, setSelected, busy, runPlan }) {
  const groups = new Map();
  for (const test of plan.cases) {
    if (!groups.has(test.module)) groups.set(test.module, []);
    groups.get(test.module).push(test);
  }
  const toggle = ids => setSelected(current => {
    const next = new Set(current);
    const remove = ids.every(id => next.has(id));
    for (const id of ids) remove ? next.delete(id) : next.add(id);
    return next;
  });
  return <section className="panel plan-editor">
    <SectionHeader title="Generated test cases" subtitle={plan.url} action={<div className="toolbar">
      <button className="button secondary" onClick={() => savePlan(plan)}><Download size={16} />Plan JSON</button>
      <button className="button primary" disabled={busy || selected.size === 0} onClick={runPlan}>
        <Play size={16} />Run {selected.size} {selected.size === 1 ? 'test' : 'tests'}
      </button></div>} />
    {plan.notes?.length > 0 && <details className="scan-notes">
      <summary>{plan.notes.length} discovery {plan.notes.length === 1 ? 'note' : 'notes'}</summary>
      <ul>{plan.notes.map(note => <li key={note}>{note}</li>)}</ul>
    </details>}
    <div className="selection-bar">
      <label className="check-label"><input type="checkbox"
        ref={el => { if (el) el.indeterminate = selected.size > 0 && selected.size < plan.cases.length; }}
        checked={selected.size === plan.cases.length} onChange={() => toggle(plan.cases.map(test => test.id))} />
        Select all tests</label><span>{groups.size} {groups.size === 1 ? 'module' : 'modules'} · {plan.cases.length} tests</span>
    </div>
    {[...groups].map(([name, cases]) => {
      const count = cases.filter(test => selected.has(test.id)).length;
      return <div className="plan-group" key={name}>
        <label className="check-label module-check"><input type="checkbox"
          ref={el => { if (el) el.indeterminate = count > 0 && count < cases.length; }}
          checked={count === cases.length} onChange={() => toggle(cases.map(test => test.id))} />
          <Layers3 size={17} /><strong>{name}</strong><span>{count} of {cases.length}</span>
        </label>
        {cases.map(test => <div className="test-row" key={test.id}>
          <input type="checkbox" aria-label={test.id + ' ' + test.title} checked={selected.has(test.id)}
            onChange={() => toggle([test.id])} />
          <details><summary><span className="test-id">{test.id}</span><strong>{test.title}</strong><ChevronDown size={16} /></summary>
            <dl><dt>Step</dt><dd>{test.action}</dd><dt>Expected result</dt><dd>{test.expected}</dd><dt>Page</dt><dd>{test.url}</dd></dl>
          </details>
        </div>)}
      </div>;
    })}
  </section>;
}

function Projects({ workspace, environment, setEnvironment, watchLive, setWatchLive, selected, setSelected, busy, startSuite }) {
  const profile = workspace.environments.find(item => item.id === environment);
  return <>
    <section className="panel configuration">
      <SectionHeader title="Execution settings" />
      <div className="execution-fields">
        <div>
          <label className="field">Environment <span className="select-field"><select value={environment} onChange={event => setEnvironment(event.target.value)}>
            {!workspace.environments.length && <option value="">No configured profiles</option>}
            {workspace.environments.map(item => <option key={item.id} value={item.id}>{item.name}</option>)}
          </select><ChevronDown size={15} /></span></label>
          {profile?.url && <p className="profile-url"><Link2 size={15} />{profile.url}</p>}
        </div>
        <div>
          <label className="field">Browser mode <span className="select-field"><select value={watchLive ? 'live' : 'headless'}
            aria-describedby="browser-mode-help" onChange={event => setWatchLive(event.target.value === 'live')}>
            <option value="headless">Headless</option>
            <option value="live">Watch live</option>
          </select><ChevronDown size={15} /></span></label>
          <p className="field-help" id="browser-mode-help">Watch the test browser in Job activity on this device.</p>
        </div>
      </div>
    </section>
    <section className="panel project-panel">
      <SectionHeader title="Select modules" subtitle="Run the existing Java and TestNG suites."
        action={<button className="button primary" disabled={!profile || !selected.size || busy} onClick={startSuite}>
          <Play size={16} />Run {selected.size || ''} {selected.size === 1 ? 'suite' : 'suites'}</button>} />
      <div className="suite-grid">{workspace.suites.map(suite => {
        const Icon = suiteIcons[suite.id] || ListChecks;
        return <label className={'suite-card' + (selected.has(suite.id) ? ' chosen' : '')} key={suite.id}>
          <div className="suite-card-top"><span className="icon-tile aurora"><Icon size={19} /></span><input type="checkbox"
            checked={selected.has(suite.id)} onChange={() => setSelected(current => {
              const next = new Set(current);
              if (next.has(suite.id)) next.delete(suite.id);
              else next.add(suite.id);
              return next;
            })} /></div>
          <strong>{suite.name}</strong><p>{suite.description}</p>
          <span className="suite-count">{suite.total} test cases</span>
        </label>;
      })}</div>
    </section>
  </>;
}

function RunDetails({ run }) {
  const reportTypes = [
    ['html', 'Open interactive HTML report', FileCode2], ['pdf', 'Open PDF report', FileText],
    ['csv', 'Download CSV results', Download], ['xlsx', 'Download Excel results', Download],
    ['json', 'Download JSON results', Code2],
  ];
  return <><div className="run-detail-meta"><Status status={run.status} /><span className="source-tag">{sourceName(run)}</span></div>
    <p className="detail-date"><CalendarDays size={16} />{formattedDate(run.date)}<Clock3 size={16} />{elapsed(run.duration)} total test time</p>
    {run.requesterIp && <p className="detail-date"><Monitor size={16} />Started from <span className="ip-col">{run.requesterIp}</span></p>}
    <div className="run-totals">
      {['total', 'passed', 'failed', 'skipped'].map(label => <div key={label}><strong>{run.summary[label]}</strong><span>{label}</span></div>)}
    </div>
    {run.url && <p className="profile-url"><Link2 size={15} />{run.url}</p>}
    <h3>Report files</h3><div className="report-links">{reportTypes.map(([format, label, Icon]) => run.links[format] &&
      <a href={run.links[format]} key={format} target={['html', 'pdf'].includes(format) ? '_blank' : undefined}
        rel="noopener" download={!['html', 'pdf'].includes(format) || undefined}><Icon size={17} />{label}</a>)}</div>
  </>;
}

function LivePreview({ jobId }) {
  const [frame, setFrame] = useState('');
  const [status, setStatus] = useState('Waiting for the test browser…');

  useEffect(() => {
    const controller = new AbortController();
    let displayedUrl, timer;

    async function update() {
      try {
        const response = await fetch('/api/jobs/' + jobId + '/preview', { signal: controller.signal });
        if (response.status === 401) {
          window.dispatchEvent(new Event('studio:signout'));
          return;
        }
        if (response.status === 404) return;
        if (response.status === 200) {
          const bytes = await response.blob();
          if (controller.signal.aborted) return;
          if (displayedUrl) URL.revokeObjectURL(displayedUrl);
          displayedUrl = URL.createObjectURL(bytes);
          setFrame(displayedUrl);
          setStatus('');
        } else if (response.status !== 204) {
          setStatus('Reconnecting to the test browser…');
        }
      } catch {
        if (!controller.signal.aborted) setStatus('Reconnecting to the test browser…');
      }
      if (!controller.signal.aborted) timer = setTimeout(update, 650);
    }

    update();
    return () => {
      controller.abort();
      clearTimeout(timer);
      if (displayedUrl) URL.revokeObjectURL(displayedUrl);
    };
  }, [jobId]);

  return <figure className="live-preview" aria-label="Live browser">
    {frame && <img src={frame} alt="Current view of the test browser" />}
    {status && <figcaption role="status">{status}</figcaption>}
  </figure>;
}

function Drawer({ drawer, close, job, run, openRun, skipRemaining }) {
  const element = useRef(null);
  const [skipPending, setSkipPending] = useState(false);
  const [skipError, setSkipError] = useState(null);
  useEffect(() => {
    if (!drawer) return;
    if (!element.current.open) element.current.showModal();
  }, [drawer]);
  if (!drawer) return null;
  const showPreview = drawer === 'job' && job?.status === 'running' && job.canWatch;

  async function requestSkip() {
    setSkipPending(true);
    setSkipError(null);
    try {
      await skipRemaining(job.id);
    } catch (error) {
      setSkipError({ jobId: job.id, message: error.message });
    } finally {
      setSkipPending(false);
    }
  }

  return <dialog ref={element} className={'drawer' + (showPreview ? ' watching' : '')} aria-labelledby="drawer-title"
    onCancel={event => { event.preventDefault(); close(); }} onClick={event => {
      if (event.target === event.currentTarget && event.clientX < event.currentTarget.getBoundingClientRect().left) close();
    }}>
      <div className="drawer-head"><h2 id="drawer-title">{drawer === 'run' ? run.name : 'Job activity'}</h2>
        <button className="icon-button" aria-label="Close details" autoFocus onClick={close}><X size={22} /></button></div>
      {drawer === 'run' ? <RunDetails run={run} /> : job && <>
        <p className={'job-status ' + job.status} role="status">
          {job.status === 'running' ? <LoaderCircle className="spin" size={18} /> : job.status === 'complete' ? <CheckCircle2 size={18} /> : <CircleAlert size={18} />}
          {job.status === 'running'
            ? job.skipRequestedAt ? 'Finishing current test' : job.type === 'scan' ? 'Discovering website' : 'Running tests'
            : job.status === 'complete' ? 'Job complete' : 'Job failed'}
        </p>
        <p className="job-target">{job.url || environmentLabel[job.environment] || job.environment}
          {job.type === 'suite' && (job.watchLive ? ' · Watch live' : ' · Headless')}</p>
        {showPreview && <LivePreview key={job.id} jobId={job.id} />}
        {job.status === 'running' && job.type !== 'scan' && <button className="button secondary skip-run"
          disabled={skipPending || Boolean(job.skipRequestedAt)} onClick={requestSkip}>
          {job.skipRequestedAt ? 'Skip requested' : 'Skip remaining tests'}
        </button>}
        {skipError?.jobId === job.id && <div className="alert" role="alert">{skipError.message}</div>}
        {job.error && <div className="alert">{job.error}</div>}
        <div className="job-log" aria-label="Execution output">
          {job.logs.map((line, index) => <p key={index}>{line.message}</p>)}
        </div>
        {run && <button className="button primary" onClick={() => openRun(run)}><FileText size={17} />View run reports</button>}
      </>}
  </dialog>;
}

function App({ user, signOut }) {
  const [workspace, setWorkspace] = useState(emptyWorkspace);
  const [connection, setConnection] = useState('connecting');
  const [view, setView] = useState(initialView);
  const [mobileNav, setMobileNav] = useState(false);
  const [url, setUrl] = useState('');
  const [plan, setPlan] = useState(null);
  const [selected, setSelected] = useState(new Set());
  const [environment, setEnvironment] = useState('');
  const [watchLive, setWatchLive] = useState(false);
  const [suites, setSuites] = useState(new Set());
  const [job, setJob] = useState(null);
  const [pending, setPending] = useState(false);
  const [error, setError] = useState('');
  const [drawer, setDrawer] = useState(null);
  const [openReport, setOpenReport] = useState(null);
  const [search, setSearch] = useState('');
  const [status, setStatus] = useState('');
  const [historyEnvironment, setHistoryEnvironment] = useState('');

  const refresh = useCallback(async () => {
    try {
      const data = await request('workspace');
      setWorkspace(data);
      setConnection('connected');
      setEnvironment(current => current || data.environments[0]?.id || '');
      if (data.activeJob) setJob(data.activeJob);
    } catch {
      setConnection('offline');
    }
  }, []);

  useEffect(() => { refresh(); }, [refresh]);
  useEffect(() => {
    const onHash = () => setView(initialView());
    window.addEventListener('hashchange', onHash);
    return () => window.removeEventListener('hashchange', onHash);
  }, []);

  const navigate = useCallback(next => {
    setView(next);
    window.location.hash = next;
    window.scrollTo(0, 0);
    setMobileNav(false);
  }, []);
  const openRun = useCallback(run => {
    setOpenReport(run);
    setDrawer('run');
  }, []);
  const closeDrawer = useCallback(() => setDrawer(null), []);
  const loadPlan = useCallback(async id => {
    const next = await request('plans/' + id);
    setPlan(next);
    setSelected(new Set(next.cases.filter(test => ['PAGE', 'HEADING'].includes(test.kind)).map(test => test.id)));
    navigate('plans');
  }, [navigate]);

  useEffect(() => {
    if (!job || job.status !== 'running') return;
    let disposed = false;
    let timer;
    async function poll() {
      try {
        const next = await request('jobs/' + job.id);
        if (disposed) return;
        if (next.status === 'running') {
          setJob(next);
          timer = setTimeout(poll, 1200);
          return;
        }
        if (next.type === 'scan' && next.status === 'complete') {
          await loadPlan(next.id);
          closeDrawer();
        }
        if (!disposed) setJob(next);
        await refresh();
      } catch (failure) {
        if (!disposed) {
          setError(failure.message);
          timer = setTimeout(poll, 2500);
        }
      }
    }
    timer = setTimeout(poll, 900);
    return () => { disposed = true; clearTimeout(timer); };
  }, [job?.id, job?.status, refresh, loadPlan, closeDrawer]);

  async function submit(endpoint, details) {
    setError('');
    setPending(true);
    try {
      const next = await request(endpoint, details);
      setJob(next);
      setDrawer('job');
    } catch (failure) {
      setError(failure.message);
      await refresh();
    } finally {
      setPending(false);
    }
  }

  async function skipRemaining(id) {
    const next = await request('jobs/' + id + '/skip-remaining', {});
    setJob(current => current?.id === id && current.status === 'running' ? next : current);
  }

  const busy = pending || job?.status === 'running' || connection !== 'connected';
  const startScan = event => { event.preventDefault(); submit('scan', { url }); };
  const runPlan = () => submit('runs', { planId: plan.id, caseIds: [...selected] });
  const startSuite = () => submit('runs', { environment, suites: [...suites], watchLive });
  const openSuite = id => {
    setSuites(new Set([id]));
    navigate('suites');
  };
  const displayedRuns = workspace.runs.filter(run => (!status || run.status === status)
    && (!historyEnvironment || run.environment === historyEnvironment)
    && [run.name, run.environment, run.url, run.requesterIp, ...run.modules].join(' ').toLowerCase().includes(search.toLowerCase().trim()));
  const jobReport = workspace.runs.find(run => run.id === job?.reportId);
  const titles = {
    overview: ['Automation overview', 'Discover websites, run test suites, and review execution evidence.'],
    plans: ['Website test plans', 'Review generated checks and choose the modules or individual cases to run.'],
    history: ['Run history', 'Review completed executions and open their reports.'],
    suites: ['Project suites', 'Run your existing automation against a configured environment.'],
  };

  return <div className="app-shell">
    <button className={'mobile-backdrop' + (mobileNav ? ' open' : '')} aria-label="Close navigation" onClick={() => setMobileNav(false)} />
    <aside className={'sidebar' + (mobileNav ? ' open' : '')} id="workspace-nav">
      <button className="brand" onClick={() => navigate('overview')}>
        <span className="brand-symbol"><FlaskConical size={24} strokeWidth={1.85} /></span>
        <span><strong>ASCON</strong><small>QA STUDIO</small></span>
      </button>
      <div className="nav-label">Workspace</div>
      <nav aria-label="Workspace navigation">{primaryNav.map(([id, name, Icon]) =>
        <button key={id} className={'nav-button' + (view === id ? ' active' : '')} onClick={() => navigate(id)}
          aria-current={view === id ? 'page' : undefined}><Icon size={18} />{name}</button>)}</nav>
      <div className="sidebar-footer"><span className="runner-glyph"><Server size={18} /></span>
        <span><strong>Local runner</strong><small>Java · Playwright</small></span>
        <span className={'connection-dot ' + connection} aria-label={connection} /></div>
    </aside>

    <div className="main-shell">
      <header className="topbar">
        <div className="breadcrumbs"><button className="icon-button mobile-menu" aria-label="Open navigation"
          aria-controls="workspace-nav" aria-expanded={mobileNav} onClick={() => setMobileNav(current => !current)}><Menu size={22} /></button>
          <span>Workspace</span><span className="breadcrumb-divider">/</span>
          <strong>{primaryNav.find(([id]) => id === view)[1]}</strong>
        </div>
        <div className="top-actions">
          {job && <button className={'connection-pill activity-pill ' + job.status} onClick={() => setDrawer('job')}>
            {job.status === 'running' ? <LoaderCircle size={16} className="spin" /> : <Activity size={16} />}
            <span>{job.status === 'running' ? 'Job running' : 'Job activity'}</span>
          </button>}
          <span className="connection-pill"><Monitor size={16} /><span>Local workspace</span></span>
          <button className="connection-pill sign-out" aria-label={'Sign out ' + user.username} title="Sign out"
            onClick={() => signOut().catch(failure => setError(failure.message))}>
            <LogOut size={16} /><span>Sign out</span>
          </button>
        </div>
      </header>

      <main className="workspace">
        <div className="page-heading"><h1>{titles[view][0]}</h1><p>{titles[view][1]}</p></div>
        {connection === 'offline' && <div className="alert">The local runner is unavailable.
          <button className="text-button" onClick={refresh}>Reconnect</button></div>}
        {error && <div className="alert" role="alert"><CircleAlert size={18} />{error}
          <button className="icon-button" aria-label="Dismiss message" onClick={() => setError('')}><X size={17} /></button></div>}
        {view === 'overview' && <>
          <Discover url={url} setUrl={setUrl} startScan={startScan} busy={busy} />
          <Metrics runs={workspace.runs} />
          <div className="dashboard-grid">
            <section className="panel records">
              <SectionHeader title="Recent runs" subtitle="Latest execution results from this workspace."
                action={<button className="button secondary small" onClick={() => navigate('history')}>View history</button>} />
              <RunsTable runs={workspace.runs.slice(0, 5)} openRun={openRun} />
            </section>
            <section className="panel suites-panel">
              <SectionHeader title="Project suites" subtitle="Open a module to run its existing tests." />
              <SuiteList suites={workspace.suites} openSuite={openSuite} />
            </section>
          </div>
        </>}
        {view === 'plans' && <>
          <Discover url={url} setUrl={setUrl} startScan={startScan} busy={busy} compact />
          {workspace.plans.length > 0 && <div className="plan-picker">
            <label className="field">Saved plans <span className="select-field"><select value={plan?.id || ''}
              onChange={event => event.target.value && loadPlan(event.target.value).catch(failure => setError(failure.message))}>
              <option value="">Select a plan</option>{workspace.plans.map(item =>
                <option key={item.id} value={item.id}>{item.url} · {item.cases} tests · {formattedDate(item.date)}</option>)}
            </select><ChevronDown size={15} /></span></label>
          </div>}
          {plan ? <PlanEditor plan={plan} selected={selected} setSelected={setSelected} busy={busy} runPlan={runPlan} />
            : <section className="panel"><Empty icon={FileCheck2} title="Choose a test plan"
              description="Discover a website or open a saved plan to review its checks." /></section>}
        </>}
        {view === 'history' && <section className="panel records history-panel">
          <SectionHeader title="Completed runs" subtitle={formatNumber.format(displayedRuns.length) + ' executions'} />
          <div className="history-toolbar">
            <label className="search-field"><Search size={17} /><input aria-label="Search executions" type="search"
              placeholder="Search runs or IP addresses" value={search} onChange={event => setSearch(event.target.value)} /></label>
            <span className="select-field"><select aria-label="Filter by result" value={status} onChange={event => setStatus(event.target.value)}>
              <option value="">All results</option>{Object.entries(statusLabel).map(([id, name]) => <option key={id} value={id}>{name}</option>)}
            </select><ChevronDown size={15} /></span>
            <span className="select-field"><select aria-label="Filter by environment" value={historyEnvironment}
              onChange={event => setHistoryEnvironment(event.target.value)}>
              <option value="">All environments</option>
              {Object.entries(environmentLabel).map(([id, name]) => <option key={id} value={id}>{name}</option>)}
            </select><ChevronDown size={15} /></span>
          </div>
          <RunsTable runs={displayedRuns} openRun={openRun} showRequester />
        </section>}
        {view === 'suites' && <Projects workspace={workspace} environment={environment} setEnvironment={setEnvironment}
          watchLive={watchLive} setWatchLive={setWatchLive} selected={suites} setSelected={setSuites} busy={busy} startSuite={startSuite} />}
      </main>
    </div>

    <Drawer drawer={drawer} close={closeDrawer} job={job} run={drawer === 'run' ? openReport : jobReport}
      openRun={openRun} skipRemaining={skipRemaining} />
  </div>;
}

function Studio() {
  const [user, setUser] = useState(null);
  const [checking, setChecking] = useState(true);
  const [sessionError, setSessionError] = useState('');

  useEffect(() => {
    request('auth/session')
      .then(session => setUser(session.user))
      .catch(error => setSessionError(error.message))
      .finally(() => setChecking(false));
    const expired = () => {
      setUser(null);
      setSessionError('Your session has ended. Sign in to continue.');
    };
    window.addEventListener('studio:signout', expired);
    return () => window.removeEventListener('studio:signout', expired);
  }, []);

  async function signIn(details) {
    const session = await request('auth/login', details);
    setSessionError('');
    setUser(session.user);
  }

  async function signOut() {
    await request('auth/logout', {});
    setSessionError('');
    setUser(null);
  }

  return user ? <App user={user} signOut={signOut} />
    : <SignIn onSignIn={signIn} checking={checking} sessionError={sessionError} />;
}

createRoot(document.getElementById('root')).render(<Studio />);
