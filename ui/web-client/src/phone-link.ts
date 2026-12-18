/** Compact wire format for a dedicated origin-bound Android WebMessagePort. */
export function encodeCommand(body: Record<string, unknown>): string | null {
  const value = body['brightnessPercent'];
  const direction = body['orientation'];
  switch (body['command']) {
    case 'setBrightness':
      return typeof value === 'number' && value >= 0 && value <= 100 && value === Math.floor(value)
        ? 'brightness:' + value : null;
    case 'setOrientation':
      return direction === 'automatic' || direction === 'portrait' || direction === 'landscape'
        ? 'orientation:' + direction : null;
    case 'vibrate': return 'vibrate';
    default: return null;
  }
}

export class PhoneLink {
  private port?: MessagePort;

  constructor(report: (state: unknown) => void) {
    if (typeof window === 'undefined' || window.location?.protocol !== 'https:' || window.top !== window) return;
    window.addEventListener('message', event => {
      if (event.source !== null || event.data !== 'gv-deck-v1' || event.ports.length !== 1) return;
      this.port?.close();
      const port = event.ports[0];
      this.port = port;
      port.onmessage = message => {
        if (port !== this.port || typeof message.data !== 'string' || message.data.length > 512) return;
        let state;
        try { state = JSON.parse(message.data); } catch { return; }
        if (state?.platform === 'Android' && typeof state.charging === 'boolean') report({ ...state, model: 'GV Deck' });
      };
      this.refresh();
    });
  }
  refresh(): void { this.port?.postMessage('status'); }
  command(body: Record<string, unknown>): void {
    const command = encodeCommand(body);
    if (command) this.port?.postMessage(command);
  }
}
