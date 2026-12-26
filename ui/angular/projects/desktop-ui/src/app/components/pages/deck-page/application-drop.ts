interface DropBridge extends EventTarget {
  postMessageWithAdditionalObjects(message: string, files: File[]): void;
}

export function dropBridge(): DropBridge | undefined {
  const bridge = (window as Window & { chrome?: { webview?: DropBridge } }).chrome?.webview;
  return typeof bridge?.postMessageWithAdditionalObjects === 'function' ? bridge : undefined;
}

// Only WebView2 can resolve the native path of a file handed over by Explorer.
export function confirmDrop(
  bridge: DropBridge,
  file: File,
  cell: { x: number; y: number },
  signal: AbortSignal,
): Promise<string | null> {
  return new Promise((resolve, reject) => {
    const id = crypto.randomUUID();
    const cleanup = () => {
      clearTimeout(timer);
      bridge.removeEventListener('message', receive);
      signal.removeEventListener('abort', cancel);
    };
    const cancel = () => {
      cleanup();
      resolve(null);
    };
    const receive = (event: Event) => {
      const data = (event as MessageEvent).data;
      if (data?.gvDrop !== id) return;
      cleanup();
      resolve(typeof data.path === 'string' && /\.exe$/i.test(data.path) ? data.path : null);
    };
    const timer = setTimeout(() => {
      reject(new Error('WebView2 drop confirmation timed out'));
      cleanup();
    }, 180000);
    signal.addEventListener('abort', cancel);
    bridge.addEventListener('message', receive);
    try {
      bridge.postMessageWithAdditionalObjects(`gv-drop:${id}:${cell.x + 1}:${cell.y + 1}`, [file]);
    } catch (error) {
      reject(error);
      cleanup();
    }
  });
}
