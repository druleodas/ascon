import { execFile, spawn } from 'node:child_process';
import { randomBytes } from 'node:crypto';
import { existsSync } from 'node:fs';
import { chmod, mkdir, readFile, writeFile } from 'node:fs/promises';
import { userInfo } from 'node:os';
import { join } from 'node:path';
import { setTimeout as delay } from 'node:timers/promises';
import { fileURLToPath } from 'node:url';
import { promisify } from 'node:util';

const run = promisify(execFile);
const directory = fileURLToPath(new URL('.studio-db/', import.meta.url));
const data = join(directory, 'data');
const socket = join(directory, 'server.sock');
const credentials = join(directory, 'database-password');
const database = 'ascon_qa_studio';
const user = 'ascon_qa_studio';

async function passwordForDatabase() {
  try {
    await writeFile(credentials, randomBytes(32).toString('base64url'), { mode: 0o600, flag: 'wx' });
  } catch (error) {
    if (error.code !== 'EEXIST') throw error;
  }
  const password = (await readFile(credentials, 'utf8')).trim();
  if (!/^[A-Za-z0-9_-]{43}$/.test(password)) throw new Error('The local database password file is invalid.');
  return password;
}

function configureDatabase(adminArgs, password) {
  const sql = [
    'CREATE DATABASE IF NOT EXISTS ' + database + ' CHARACTER SET utf8mb4;',
    "CREATE USER IF NOT EXISTS '" + user + "'@'localhost' IDENTIFIED BY '" + password + "';",
    'GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, REFERENCES ON ' + database + ".* TO '" + user + "'@'localhost';",
  ].join('\n');
  return new Promise((accept, reject) => {
    const child = spawn('mariadb', [...adminArgs, '--batch'], { stdio: ['pipe', 'ignore', 'ignore'] });
    child.once('error', reject);
    child.once('close', code => {
      if (code === 0) accept();
      else reject(new Error('MariaDB could not create the local workspace schema.'));
    });
    child.stdin.on('error', reject);
    child.stdin.end(sql);
  });
}

export async function openDatabase() {
  const configuredUrl = process.env.QA_STUDIO_DB_URL;
  if (configuredUrl) return { connection: configuredUrl, stop() {} };

  await mkdir(directory, { recursive: true, mode: 0o700 });
  await chmod(directory, 0o700);
  const admin = userInfo().username;
  const adminArgs = ['--no-defaults', '--protocol=SOCKET', '--socket=' + socket, '--user=' + admin, '--connect-timeout=1'];
  if (!existsSync(join(data, 'mysql'))) {
    await mkdir(data, { recursive: true, mode: 0o700 });
    await run('mariadb-install-db', ['--no-defaults', '--datadir=' + data,
      '--auth-root-authentication-method=socket', '--auth-root-socket-user=' + admin, '--skip-test-db'],
    { timeout: 45000 });
  }

  const ready = async () => {
    try {
      await run('mariadb', [...adminArgs, '-e', 'SELECT 1'], { timeout: 2000 });
      return true;
    } catch {
      return false;
    }
  };

  let child;
  const stop = () => child?.kill('SIGTERM');
  try {
    if (!await ready()) {
      let stopped = false;
      child = spawn('mariadbd', ['--no-defaults', '--datadir=' + data, '--socket=' + socket, '--skip-networking',
        '--pid-file=' + join(directory, 'server.pid'), '--log-error=' + join(directory, 'server.log'),
        '--innodb-buffer-pool-size=32M'], { stdio: 'ignore' });
      child.on('error', () => { stopped = true; });
      child.on('exit', () => { stopped = true; });
      let listening = false;
      for (let attempt = 0; attempt < 45 && !stopped; attempt++) {
        if (await ready()) {
          listening = true;
          break;
        }
        await delay(250);
      }
      if (!listening) throw new Error('The workspace MariaDB could not start. Check frontend/.studio-db/server.log.');
    }

    const password = await passwordForDatabase();
    await configureDatabase(adminArgs, password);
    return { connection: { socketPath: socket, database, user, password, connectionLimit: 4 }, stop };
  } catch (error) {
    stop();
    throw error;
  }
}
