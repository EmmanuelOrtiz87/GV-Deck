import { gestureText } from './gestures';

export interface Volume {
  read(): Promise<{level:number}>;
  write(level:number): Promise<{level:number}>;
}

export function volumeControl(volume: Volume, localize: (fn: () => void) => void): HTMLElement {
  const panel = document.createElement('label');
  panel.className = 'gv-volume';
  panel.hidden = true;
  const title = document.createElement('span');
  const value = document.createElement('output');
  const range = document.createElement('input');
  range.type = 'range';
  range.min = '0';
  range.max = '100';
  range.step = '1';
  range.disabled = true;
  panel.appendChild(title);
  panel.appendChild(range);
  panel.appendChild(value);
  function paint(): void {
    title.textContent = gestureText('Volumen de la PC', 'PC volume', 'Volume do PC');
    range.setAttribute('aria-label', title.textContent);
  }
  paint();
  localize(paint);
  function accept(reply: {level:number}): void {
    if (!reply || typeof reply.level !== 'number' || !(reply.level >= 0 && reply.level <= 100)) {
      throw Error('Invalid volume');
    }
    range.value = String(Math.round(reply.level));
    value.textContent = range.value + '%';
    panel.hidden = false;
    range.disabled = false;
  }
  range.addEventListener('input', () => { value.textContent = range.value + '%'; });
  range.addEventListener('change', async () => {
    if (range.disabled) return;
    range.disabled = true;
    try {
      accept(await volume.write(Number(range.value)));
    } catch {
      value.textContent = '—';
      title.textContent = gestureText('Sin confirmar', 'Unconfirmed', 'Sem confirmação');
    }
  });
  async function load(): Promise<void> {
    try { accept(await volume.read()); }
    catch { panel.hidden = true; }
  }
  void load();
  return panel;
}
