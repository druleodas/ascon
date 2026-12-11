import { defineConfig } from 'vite';
import { createWorkspaceApi } from './server.mjs';
import { workspaceAllowedHosts, workspaceHost, workspacePort } from './settings.mjs';

export default defineConfig({
  esbuild: { jsx: 'automatic' },
  server: { host: workspaceHost, port: workspacePort, strictPort: true, allowedHosts: workspaceAllowedHosts },
  plugins: [{
    name: 'ascon-workspace-api',
    configureServer(server) {
      const api = createWorkspaceApi();
      server.middlewares.use(api);
      server.httpServer?.once('close', api.stop);
    },
  }],
});
