import { spawn } from 'node:child_process';
import { randomUUID } from 'node:crypto';
import { createReadStream, existsSync, mkdirSync, readFileSync, readdirSync, realpathSync, renameSync, rmSync, statSync, writeFileSync } from 'node:fs';
import { createServer } from 'node:http';
import { basename, dirname, extname, join, relative, resolve } from 'node:path';
import { createInterface } from 'node:readline';
import { fileURLToPath, pathToFileURL } from 'node:url';
import { createAuth } from './auth.mjs';
import { allowedWorkspaceHost, workspaceHost, workspacePort } from './settings.mjs';

const directory = dirname(fileURLToPath(import.meta.url));
const root = dirname(directory);
const reports = join(root, 'reports');
const jobsDirectory = join(reports, '.studio');
const distribution = join(directory, 'dist');
const profileDirectory = join(root, 'environments');
const suiteDirectory = join(root, 'src/test/java/com/ascon/automation/tests');
const reportName = 'Ascon-Test-Report';
const jobIdPattern = /^[a-f0-9-]{36}$/;
const reportIdPattern = /^\d{4}-\d{2}-\d{2}_[\d-]+_[a-f0-9]{8}$/;
const activeStatuses = new Set(['running']);
const suiteNames = [
  { id: 'LoginTest', name: 'Login', description: 'Sign-in, form validation, password controls, and keyboard behavior.' },
  { id: 'PannelTest', name: 'Panel navigation', description: 'Sidebar modules, navigation, and panel interactions.' },
  { id: 'DashboardTest', name: 'Dashboard', description: 'Dashboard cards, quick links, distribution, and asset counts.' },
  { id: 'AssetListTest', name: 'Asset List', description: 'Inventory filters, columns, forms, and configured asset workflows.' },
];

const mime = {
  '.html': 'text/html; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.jsonl': 'text/plain; charset=utf-8',
  '.csv': 'text/csv; charset=utf-8',
  '.log': 'text/plain; charset=utf-8',
  '.pdf': 'application/pdf',
  '.png': 'image/png',
  '.xlsx': 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
  '.svg': 'image/svg+xml',
  '.woff2': 'font/woff2',
};

function profileList() {
  return readdirSync(profileDirectory)
    .filter(name => /^[\w-]+\.properties$/.test(name))
    .map(name => basename(name, '.properties'))
    .filter(id => existsSync(join(profileDirectory, id + '.env')))
    .map(id => {
      const properties = readFileSync(join(profileDirectory, id + '.properties'), 'utf8');
      return {
        id,
        name: id.charAt(0).toUpperCase() + id.slice(1),
        url: properties.match(/^base\.url\s*=\s*(.+)$/m)?.[1].trim() || '',
        ignoreHttpsErrors: /^ignore\.https\.errors\s*=\s*true\s*$/mi.test(properties),
      };
    });
}

function suiteList() {
  return suiteNames.filter(suite => existsSync(join(suiteDirectory, suite.id + '.java')))
    .map(suite => ({
      ...suite,
      total: (readFileSync(join(suiteDirectory, suite.id + '.java'), 'utf8').match(/@TestCaseInfo\s*\(/g) || []).length,
    }));
}

function parse(file) {
  return JSON.parse(readFileSync(file, 'utf8'));
}

function reportSummary(id) {
  const folder = join(reports, id);
  const file = join(folder, reportName + '.json');
  if (!existsSync(file)) return null;
  try {
    const data = parse(file);
    const cases = data.testCases || [];
    const url = data.environment === 'console' ? cases[0]?.preconditions?.replace(/^Target: /, '') : '';
    const names = [...new Set(cases.map(test => test.module).filter(Boolean))];
    const links = {};
    for (const format of ['html', 'pdf', 'csv', 'xlsx', 'json']) {
      if (existsSync(join(folder, reportName + '.' + format))) {
        links[format] = '/artifacts/' + id + '/' + reportName + '.' + format;
      }
    }
    const skippedByOperator = data.skippedByOperator ?? cases.some(test =>
      test.status === 'SKIP' && test.failureReason === 'Skipped by the workspace operator');
    const status = skippedByOperator ? 'skipped'
      : data.summary.failed ? 'failed' : data.summary.skipped || !data.summary.passed ? 'skipped' : 'passed';
    return {
      id, environment: data.environment, modules: names, summary: data.summary, date: data.startTime,
      status, url, links, requesterIp: data.requesterIp || '',
      name: url ? new URL(url).hostname : names.join(' · ') || data.project,
      duration: cases.reduce((sum, test) => sum + (test.durationMillis || 0), 0),
    };
  } catch {
    return null;
  }
}

function recentReports() {
  if (!existsSync(reports)) return [];
  return readdirSync(reports).filter(id => reportIdPattern.test(id)).sort().reverse()
    .map(reportSummary).filter(Boolean);
}

function json(res, status, value) {
  res.writeHead(status, { 'Content-Type': 'application/json; charset=utf-8', 'Cache-Control': 'no-store' });
  res.end(JSON.stringify(value));
}

function readBody(req) {
  return new Promise((accept, reject) => {
    const chunks = [];
    let bytes = 0;
    req.on('data', chunk => {
      bytes += chunk.length;
      if (bytes <= 65536) chunks.push(chunk);
    });
    req.on('error', reject);
    req.on('end', () => {
      if (bytes > 65536) return reject(new Error('The request was too large.'));
      try {
        const value = JSON.parse(Buffer.concat(chunks).toString());
        if (!value || typeof value !== 'object' || Array.isArray(value)) throw new Error();
        accept(value);
      } catch {
        reject(new Error('Send a valid JSON object.'));
      }
    });
  });
}

function websiteUrl(input) {
  if (typeof input !== 'string' || input.length > 2048) throw new Error('Enter a valid website address.');
  const address = input.trim();
  if (!address) throw new Error('Enter a website address.');
  const url = new URL(/^[a-z][a-z\d+.-]*:\/\//i.test(address) ? address : 'https://' + address);
  if (!['http:', 'https:'].includes(url.protocol) || url.username || url.password) {
    throw new Error('Enter an HTTP or HTTPS address without embedded credentials.');
  }
  return url.href;
}

function fileInside(base, components) {
  const candidate = resolve(base, ...components);
  const fromBase = relative(base, candidate);
  if (!fromBase || fromBase.startsWith('..') || !existsSync(candidate)) return null;
  const realBase = realpathSync(base);
  const realFile = realpathSync(candidate);
  if (relative(realBase, realFile).startsWith('..') || !statSync(realFile).isFile()) return null;
  return realFile;
}

function sendFile(req, res, file, artifact = false) {
  const extension = extname(file);
  const headers = {
    'Content-Type': mime[extension] || 'application/octet-stream',
    'Content-Length': statSync(file).size,
    'X-Content-Type-Options': 'nosniff',
  };
  if (artifact && extension === '.html') {
    headers['Content-Security-Policy'] = "sandbox allow-scripts allow-downloads allow-modals; default-src 'none'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; img-src data: blob:";
  }
  if (artifact) headers['Cache-Control'] = 'private, no-store';
  res.writeHead(200, headers);
  if (req.method === 'HEAD') return res.end();
  createReadStream(file).pipe(res);
}

export function createWorkspaceApi() {
  mkdirSync(jobsDirectory, { recursive: true, mode: 0o700 });
  const auth = createAuth();
  const liveJobs = new Map();
  let runningJob = null;
  let activeProcess = null;
  let viewerSession = null;

  function stopProcess(child) {
    if (!child?.pid) return;
    try {
      if (process.platform !== 'win32') process.kill(-child.pid, 'SIGTERM');
      else child.kill();
    } catch { /* Process has already exited. */ }
  }

  const jobDir = id => join(jobsDirectory, id);
  const planFile = id => join(jobDir(id), 'plan.json');
  const skipFile = id => join(jobDir(id), 'skip-remaining');
  const previewFile = id => join(jobDir(id), 'preview.jpg');
  const canWatch = (id, session) => runningJob?.id === id && runningJob.watchLive && viewerSession === session.key;
  const jobForSession = (job, session) => job?.watchLive ? { ...job, canWatch: canWatch(job.id, session) } : job;
  const store = job => {
    const file = join(jobDir(job.id), 'job.json');
    writeFileSync(file + '.tmp', JSON.stringify(job), { mode: 0o600 });
    renameSync(file + '.tmp', file);
  };

  function readJob(id) {
    if (!jobIdPattern.test(id)) return null;
    if (liveJobs.has(id)) return liveJobs.get(id);
    try {
      const job = parse(join(jobDir(id), 'job.json'));
      if (activeStatuses.has(job.status)) {
        return { ...job, status: 'failed', error: 'The workspace closed while this job was running.' };
      }
      return job;
    } catch {
      return null;
    }
  }

  function readPlan(id) {
    if (!jobIdPattern.test(id)) return null;
    try {
      return { ...parse(planFile(id)), id };
    } catch {
      return null;
    }
  }

  function planList() {
    return readdirSync(jobsDirectory, { withFileTypes: true })
      .filter(entry => entry.isDirectory())
      .map(entry => readJob(entry.name))
      .filter(job => job?.type === 'scan' && job.status === 'complete')
      .sort((a, b) => b.startedAt.localeCompare(a.startedAt))
      .map(job => ({ id: job.id, url: job.url, date: job.startedAt, cases: job.caseCount }));
  }

  function start(type, details, requesterIp, session) {
    const job = { id: randomUUID(), type, status: 'running', startedAt: new Date().toISOString(), logs: [], requesterIp, ...details };
    mkdirSync(jobDir(job.id), { mode: 0o700 });

    const maven = ['-B', '-ntp', '-Dstyle.color=never'];
    if (process.env.QA_STUDIO_MAVEN_OFFLINE === '1') maven.push('-o');
    if (type !== 'scan') {
      maven.push('-Dqa.studio.skipFile=' + skipFile(job.id), '-Dqa.studio.requesterIp=' + requesterIp);
    }
    let command = 'mvn';
    let args;
    if (type === 'suite') {
      maven.push('-Dqa.studio.headless=true');
      if (job.watchLive) maven.push('-Dqa.studio.previewFile=' + previewFile(job.id));
      command = 'bash';
      args = ['-c', 'unset ASCON_USERNAME ASCON_PASSWORD; source "$1" || exit; shift; exec mvn "$@"', 'qa-studio',
        join(profileDirectory, job.environment + '.env'), ...maven, 'test',
        '-Denv=' + job.environment, '-Dtest=' + job.suites.join(',')];
    } else {
      const input = join(jobDir(job.id), 'request.json');
      writeFileSync(input, JSON.stringify({
        url: job.url,
        planFile: planFile(type === 'scan' ? job.id : job.planId),
        caseIds: type === 'scan' ? null : job.caseIds,
        ignoreHttpsErrors: profileList().some(profile => profile.ignoreHttpsErrors && URL.canParse(profile.url)
          && new URL(profile.url).origin === new URL(job.url).origin),
      }), { mode: 0o600 });
      args = [...maven, 'compile', 'exec:java', '-Denv=console',
        '-Dexec.mainClass=com.ascon.automation.console.WebsiteChecks', '-Dqa.studio.job=' + input];
    }

    store(job);
    liveJobs.set(job.id, job);
    runningJob = job;
    viewerSession = job.watchLive ? session.key : null;
    const child = spawn(command, args, { cwd: root, detached: process.platform !== 'win32', stdio: ['ignore', 'pipe', 'pipe'] });
    activeProcess = child;
    const timeout = setTimeout(() => {
      job.error = type === 'scan' ? 'Discovery reached its time limit.' : 'The job reached its time limit.';
      stopProcess(child);
    }, type === 'scan' ? 120000 : 1200000);
    append(job, type === 'scan' ? 'Starting website discovery' : 'Starting browser tests');
    const logLine = raw => {
      const line = raw.replace(/\x1b\[[0-9;]*m/g, '').trim();
      const report = line.match(/^\[REPORT\] JSON: (.+)$/);
      if (report) {
        const id = basename(dirname(report[1]));
        if (reportIdPattern.test(id)) job.reportId = id;
      }
      if (/^\[(DISCOVERY|RESULT|BROWSER|AUTH)\]/.test(line)) append(job, line);
      if (type === 'scan' && line.startsWith('[ERROR]') && line.includes('The target page could not be inspected')) {
        job.error = line.slice(line.indexOf('The target page'), 400);
      }
    };
    for (const stream of [child.stdout, child.stderr]) createInterface({ input: stream }).on('line', logLine);
    child.once('error', () => { job.error = 'The local runner could not start. Check that Maven and Java are installed.'; });
    child.once('close', code => {
      clearTimeout(timeout);
      const plan = type === 'scan' ? readPlan(job.id) : null;
      if (plan) job.caseCount = plan.cases.length;
      job.status = (code === 0 && (type !== 'scan' || plan)) || job.reportId ? 'complete' : 'failed';
      job.finishedAt = new Date().toISOString();
      if (job.status === 'failed') job.error ||= 'The runner could not complete the job. Check Maven and the browser installation.';
      append(job, job.status === 'complete' ? 'Job finished' : job.error);
      store(job);
      liveJobs.delete(job.id);
      runningJob = null;
      activeProcess = null;
      viewerSession = null;
      if (job.watchLive) {
        for (const file of [previewFile(job.id), previewFile(job.id) + '.tmp']) {
          try { rmSync(file, { force: true }); }
          catch { console.error('[ASCON Studio] Could not remove a finished live preview.'); }
        }
      }
    });
    return job;
  }

  function append(job, message) {
    job.logs.push({ date: new Date().toISOString(), message: message.slice(0, 360) });
    if (job.logs.length > 80) job.logs.shift();
  }

  async function workspaceApi(req, res, next) {
    try {
      const url = new URL(req.url, 'http://localhost');
      const parts = url.pathname.split('/').slice(1).map(decodeURIComponent);
      if (!['artifacts', 'api'].includes(parts[0])) return next();
      if (!allowedWorkspaceHost(req.headers.host)) {
        return json(res, 403, { error: 'Open the workspace through its configured address.' });
      }
      if (req.method === 'POST') {
        const origin = req.headers.origin;
        if (origin && origin !== 'http://' + req.headers.host) {
          return json(res, 403, { error: 'Submit requests from the workspace.' });
        }
        if (req.headers['content-type']?.split(';')[0].trim() !== 'application/json') {
          return json(res, 415, { error: 'Send request settings as JSON.' });
        }
      }

      const [, resource, id] = parts;
      let session;
      try {
        if (parts[0] === 'api' && resource === 'auth' && req.method === 'POST' && id === 'login') {
          const input = await readBody(req).catch(() => null);
          if (!input) return json(res, 400, { error: 'Send valid sign-in details.' });
          const result = await auth.signIn(req, input);
          if (result.status === 429) return json(res, 429, { error: 'Too many attempts. Try again in 15 minutes.' });
          if (result.status === 401) return json(res, 401, { error: 'The username or password is incorrect.' });
          res.setHeader('Set-Cookie', result.cookie);
          return json(res, 200, { user: result.user });
        }
        if (parts[0] === 'api' && resource === 'auth' && req.method === 'POST' && id === 'logout') {
          res.setHeader('Set-Cookie', await auth.signOut(req));
          return json(res, 200, { user: null });
        }
        session = await auth.session(req);
      } catch (error) {
        console.error('[ASCON Studio] MariaDB authentication unavailable:', error.code || error.message.split('\n')[0].slice(0, 180));
        return json(res, 503, { error: 'The sign-in database is unavailable. Check the console server configuration.' });
      }
      if (parts[0] === 'api' && resource === 'auth' && req.method === 'GET' && id === 'session') {
        return json(res, 200, { user: session?.user ?? null });
      }
      if (!session) return json(res, 401, { error: 'Sign in to access the workspace.' });

      if (parts[0] === 'artifacts') {
        if (!['GET', 'HEAD'].includes(req.method) || !reportIdPattern.test(resource)) {
          return json(res, 404, { error: 'Report not found.' });
        }
        const file = fileInside(join(reports, resource), parts.slice(2));
        return file ? sendFile(req, res, file, true) : json(res, 404, { error: 'Report not found.' });
      }

      if (req.method === 'GET') {
        if (resource === 'workspace') {
          const allRuns = recentReports();
          return json(res, 200, {
            runs: allRuns, plans: planList(), suites: suiteList(), environments: profileList(),
            activeJob: jobForSession(runningJob, session),
          });
        }
        if (resource === 'jobs' && parts.length === 4 && parts[3] === 'preview') {
          if (!canWatch(id, session)) return json(res, 404, { error: 'This live preview is unavailable.' });
          try {
            const frame = readFileSync(previewFile(id));
            res.writeHead(200, { 'Content-Type': 'image/jpeg', 'Cache-Control': 'private, no-store' });
            return res.end(frame);
          } catch (error) {
            if (error.code !== 'ENOENT') throw error;
            res.writeHead(204, { 'Cache-Control': 'private, no-store' });
            return res.end();
          }
        }
        if (resource === 'jobs' && id) {
          const job = readJob(id);
          return json(res, job ? 200 : 404, jobForSession(job, session) || { error: 'Job not found.' });
        }
        if (resource === 'plans' && id) {
          const plan = readPlan(id);
          return json(res, plan ? 200 : 404, plan || { error: 'Test plan not found.' });
        }
      }

      if (req.method === 'POST' && resource === 'jobs' && parts[3] === 'skip-remaining') {
        const job = runningJob;
        if (!job || job.id !== id || job.type === 'scan') {
          return json(res, 409, { error: 'This test run is no longer active.' });
        }
        if (!job.skipRequestedAt) {
          writeFileSync(skipFile(job.id), '', { mode: 0o600 });
          job.skipRequestedAt = new Date().toISOString();
          append(job, 'Skip requested. The current test will finish.');
          store(job);
        }
        return json(res, 202, jobForSession(job, session));
      }

      if (req.method === 'POST' && ['scan', 'runs'].includes(resource)) {
        const input = await readBody(req);
        if (runningJob) return json(res, 409, { error: 'A job is already running. Wait for it to finish.' });
        const requesterIp = (req.socket.remoteAddress || '').replace(/^::ffff:(?=\d)/i, '');
        if (resource === 'scan') return json(res, 202, start('scan', { url: websiteUrl(input.url) }, requesterIp));
        if (input.planId) {
          const plan = readPlan(input.planId);
          const ids = Array.isArray(input.caseIds) ? [...new Set(input.caseIds)] : [];
          if (!plan || !ids.length || ids.some(id => !plan.cases.some(test => test.id === id))) {
            return json(res, 400, { error: 'Select test cases from an available plan.' });
          }
          return json(res, 202, start('website', { url: plan.url, planId: plan.id, caseIds: ids }, requesterIp));
        }
        const suites = Array.isArray(input.suites) ? [...new Set(input.suites)] : [];
        if (!profileList().some(profile => profile.id === input.environment)
            || !suites.length || suites.some(id => !suiteList().some(suite => suite.id === id))) {
          return json(res, 400, { error: 'Select a configured environment and one or more project suites.' });
        }
        if ((input.watchLive !== undefined && typeof input.watchLive !== 'boolean')
            || (input.headless !== undefined && typeof input.headless !== 'boolean')) {
          return json(res, 400, { error: 'Select Headless or Watch live for the browser mode.' });
        }
        const watchLive = input.watchLive ?? (input.headless === false);
        const job = start('suite', { environment: input.environment, suites, watchLive }, requesterIp, session);
        return json(res, 202, jobForSession(job, session));
      }
      return json(res, 404, { error: 'Endpoint not found.' });
    } catch (error) {
      return json(res, 400, { error: error.message || 'The request could not be completed.' });
    }
  }
  workspaceApi.stop = () => {
    if (runningJob) runningJob.error = 'The workspace stopped before the job finished.';
    stopProcess(activeProcess);
    auth.close().catch(() => {});
  };
  return workspaceApi;
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  if (!existsSync(join(distribution, 'index.html'))) {
    console.error('Build the frontend with npm run build before starting the server.');
    process.exitCode = 1;
  } else {
    const api = createWorkspaceApi();
    const server = createServer((req, res) => {
      if (!allowedWorkspaceHost(req.headers.host)) {
        return json(res, 403, { error: 'Open the workspace through its configured address.' });
      }
      api(req, res, () => {
        const pathname = new URL(req.url, 'http://localhost').pathname;
        const file = pathname === '/' ? join(distribution, 'index.html')
          : fileInside(distribution, pathname.split('/').slice(1));
        if (file) return sendFile(req, res, file);
        return json(res, 404, { error: 'Page not found.' });
      });
    }).listen(workspacePort, workspaceHost, () => console.log('ASCON QA Studio  http://' + workspaceHost + ':' + workspacePort));
    for (const signal of ['SIGINT', 'SIGTERM']) process.once(signal, () => {
      api.stop();
      server.close();
    });
  }
}
