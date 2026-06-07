import { environment } from '../../environments/environment';

/**
 * Adjust API base when UI is not served from localhost (production static on :4300, ngrok).
 * - ngrok → relative /api (ng serve proxy)
 * - LAN / ZT IP (e.g. 192.168.2.17:4300) → same host, backend port 8180 or 8080
 */
export function applyRuntimeApiUrl(): void {
  if (typeof window === 'undefined') return;
  const host = window.location.hostname;
  const onNgrok =
    host.includes('ngrok-free.app') ||
    host.includes('ngrok-free.dev') ||
    host.includes('ngrok.app') ||
    host.endsWith('.ngrok.io');
  if (onNgrok) {
    if (environment.apiUrl.startsWith('http')) {
      environment.apiUrl = '/api';
    }
    environment.ngrokMode = true;
    return;
  }

  const isLocalHost = host === 'localhost' || host === '127.0.0.1';
  if (!isLocalHost && environment.apiUrl.startsWith('http')) {
    const m = environment.apiUrl.match(/^https?:\/\/[^/]+:(\d+)\/api$/);
    if (m) {
      const apiPort = m[1];
      environment.apiUrl = `${window.location.protocol}//${host}:${apiPort}/api`;
    }
  }
}
