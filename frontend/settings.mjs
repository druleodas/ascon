import { existsSync } from 'node:fs';
import { loadEnvFile } from 'node:process';
import { fileURLToPath } from 'node:url';

const localSettings = fileURLToPath(new URL('.env.local', import.meta.url));
if (existsSync(localSettings)) loadEnvFile(localSettings);

export const workspaceHost = process.env.QA_STUDIO_HOST || '192.168.11.231';
export const workspacePort = Number(process.env.QA_STUDIO_PORT || 5173);
export const workspaceAllowedHosts = [workspaceHost.toLowerCase(), '127.0.0.1', 'localhost', 'asconznmstesting.com'];

export function allowedWorkspaceHost(header = '') {
  return workspaceAllowedHosts.includes(header.split(':')[0].toLowerCase());
}
