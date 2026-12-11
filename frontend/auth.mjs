import { createHash, randomBytes, scrypt, timingSafeEqual } from 'node:crypto';
import { promisify } from 'node:util';
import mysql from 'mysql2/promise';
import { openDatabase } from './local-database.mjs';

const hashPassword = promisify(scrypt);
const cookie = 'ascon_studio_session';
const sessionSeconds = 8 * 60 * 60;
const attemptWindow = 15 * 60 * 1000;
const dummySalt = randomBytes(16);
const dummyHash = randomBytes(64);
const bootstrapSalt = '9510a8778ed2a9e259bba38a1b6cf252';
const bootstrapHash = 'a58d8e0187bd4a05dc91aa7cb111564cee6644bd56a334a008b14fddf898e48193eccc53be2e929b693b8b540f9b45f1e75c0ed62936cc3c2bbe2f416dbdbcc5';
const digest = token => createHash('sha256').update(token).digest('hex');

function tokenFrom(req) {
  const value = req.headers.cookie?.match(/(?:^|;\s*)ascon_studio_session=([a-f0-9]{64})(?:;|$)/);
  return value?.[1];
}

function sessionCookie(token, age) {
  return cookie + '=' + token + '; HttpOnly; SameSite=Lax; Path=/; Max-Age=' + age;
}

export function createAuth() {
  let startup;
  let pool;
  let localDatabase;
  let closed = false;
  const attempts = new Map();

  async function initialize() {
    localDatabase = await openDatabase();
    if (closed) {
      localDatabase.stop();
      throw new Error('The workspace is stopping.');
    }
    pool = mysql.createPool(localDatabase.connection);
    await pool.execute(`CREATE TABLE IF NOT EXISTS studio_users (
      username VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,
      password_hash CHAR(128) CHARACTER SET ascii NOT NULL,
      salt CHAR(32) CHARACTER SET ascii NOT NULL
    ) ENGINE=InnoDB`);
    await pool.execute(`CREATE TABLE IF NOT EXISTS studio_sessions (
      token_hash CHAR(64) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,
      username VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
      expires_at DATETIME NOT NULL,
      INDEX studio_session_expiry (expires_at),
      FOREIGN KEY (username) REFERENCES studio_users(username) ON DELETE CASCADE
    ) ENGINE=InnoDB`);
    const [users] = await pool.execute("SELECT username FROM studio_users WHERE username = 'admin'");
    if (!users.length) {
      const password = process.env.QA_STUDIO_ADMIN_PASSWORD;
      if (password !== undefined && (!password || password.length > 256)) throw new Error('The bootstrap password is invalid.');
      const salt = password ? randomBytes(16) : Buffer.from(bootstrapSalt, 'hex');
      const hash = password ? await hashPassword(password, salt, 64) : Buffer.from(bootstrapHash, 'hex');
      await pool.execute("INSERT IGNORE INTO studio_users (username, password_hash, salt) VALUES ('admin', ?, ?)",
        [hash.toString('hex'), salt.toString('hex')]);
    }
    return pool;
  }

  function database() {
    if (closed) throw new Error('The workspace is stopping.');
    if (!startup) {
      startup = initialize().catch(async error => {
        await pool?.end().catch(() => {});
        localDatabase?.stop();
        startup = pool = localDatabase = undefined;
        throw error;
      });
    }
    return startup;
  }

  async function session(req) {
    const token = tokenFrom(req);
    if (!token) return null;
    const db = await database();
    const key = digest(token);
    const [rows] = await db.execute('SELECT username FROM studio_sessions WHERE token_hash = ? AND expires_at > UTC_TIMESTAMP()', [key]);
    return rows[0] ? { user: { username: rows[0].username }, key } : null;
  }

  async function signIn(req, input) {
    const username = typeof input.username === 'string' ? input.username.trim() : '';
    const password = typeof input.password === 'string' ? input.password : '';
    if (!/^[a-zA-Z0-9_-]{1,64}$/.test(username) || !password || password.length > 256) return { status: 401 };

    const now = Date.now();
    for (const [address, old] of attempts) if (old.until <= now) attempts.delete(address);
    const address = req.socket.remoteAddress;
    const state = attempts.get(address) || { count: 0, until: now + attemptWindow };
    if (state.count >= 8) return { status: 429 };
    state.count++;
    attempts.set(address, state);

    const db = await database();
    const [rows] = await db.execute('SELECT password_hash, salt FROM studio_users WHERE username = ?', [username]);
    const account = rows[0];
    const salt = account ? Buffer.from(account.salt, 'hex') : dummySalt;
    const stored = account ? Buffer.from(account.password_hash, 'hex') : dummyHash;
    const candidate = await hashPassword(password, salt, 64);
    if (!timingSafeEqual(stored, candidate) || !account) return { status: 401 };
    attempts.delete(address);

    const token = randomBytes(32).toString('hex');
    const prior = tokenFrom(req);
    if (prior) await db.execute('DELETE FROM studio_sessions WHERE token_hash = ?', [digest(prior)]);
    await db.execute('DELETE FROM studio_sessions WHERE expires_at <= UTC_TIMESTAMP()');
    await db.execute('INSERT INTO studio_sessions (token_hash, username, expires_at) VALUES (?, ?, TIMESTAMPADD(SECOND, ?, UTC_TIMESTAMP()))',
      [digest(token), username, sessionSeconds]);
    return { status: 200, user: { username }, cookie: sessionCookie(token, sessionSeconds) };
  }

  async function signOut(req) {
    const token = tokenFrom(req);
    if (token) {
      const db = await database();
      await db.execute('DELETE FROM studio_sessions WHERE token_hash = ?', [digest(token)]);
    }
    return sessionCookie('', 0);
  }

  async function close() {
    closed = true;
    try {
      await startup?.catch(() => {});
      await pool?.end();
    } finally {
      localDatabase?.stop();
    }
  }

  return { session, signIn, signOut, close };
}
