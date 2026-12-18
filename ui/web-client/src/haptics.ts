import { UiComponentEvents } from '@macro-deck/runtime';
import { gestureText } from './gestures';
import { createButton, createSettingsRow } from './ui';

const key = 'gv-deck.haptics-ms';
let sessionDuration: number | undefined;

function valid(ms: number): boolean {
  return ms >= 20 && ms <= 200 && ms % 10 === 0;
}

function duration(): number {
  if (sessionDuration !== undefined) return sessionDuration;
  try {
    const ms = Number(window.localStorage.getItem(key));
    return valid(ms) ? ms : 0;
  } catch { return 0; }
}

function pulse(ms: number): boolean {
  try {
    return ms > 0 && !document.hidden && typeof navigator.vibrate === 'function' && navigator.vibrate(ms);
  } catch { return false; }
}

// Only committed gestures, never lifecycle events, server messages or retried actions.
export function vibrateOnPress(name: string): void {
  switch (name) {
    case 'onShortPress': case 'onLongPress': case 'onDoublePress':
    case UiComponentEvents.Press: case UiComponentEvents.LongPress: case UiComponentEvents.DoublePress:
      pulse(duration());
  }
}

export function hapticsRow(localize: (paint: () => void) => void): HTMLElement {
  const available = typeof navigator.vibrate === 'function';
  const select = document.createElement('select');
  const off = document.createElement('option');
  off.value = '0';
  select.appendChild(off);
  for (let ms = 20; ms <= 200; ms += 10) {
    const option = document.createElement('option');
    option.value = String(ms);
    option.textContent = ms + ' ms';
    select.appendChild(option);
  }
  select.value = String(duration());
  select.disabled = !available;
  const preview = createButton({
    label: '', disabled: !available || !duration(),
    onClick: () => { failed = !pulse(Number(select.value)); paint(); },
  });
  const controls = document.createElement('div');
  controls.className = 'gv-haptics';
  controls.appendChild(select);
  controls.appendChild(preview.element);
  const row = createSettingsRow({ label: '', description: ' ', control: controls });
  const label = row.querySelector('.wc-settings-row-label')!;
  const detail = row.querySelector('.wc-settings-row-desc')!;
  detail.setAttribute('role', 'status');
  let failed = false;
  function paint(): void {
    const title = gestureText('Vibración al pulsar', 'Button vibration', 'Vibração ao tocar');
    label.textContent = title;
    select.setAttribute('aria-label', title);
    off.textContent = gestureText('No', 'Off', 'Não');
    preview.setLabel(gestureText('Probar', 'Test', 'Testar'));
    detail.textContent = !available || failed
      ? gestureText('Vibración no disponible.', 'Vibration unavailable.', 'Vibração indisponível.')
      : gestureText('Duración en esta conexión.', 'Duration for this connection.', 'Duração nesta conexão.');
  }
  select.addEventListener('change', () => {
    const ms = Number(select.value);
    if (ms !== 0 && !valid(ms)) return;
    try {
      window.localStorage.setItem(key, String(ms));
      sessionDuration = undefined;
    } catch { sessionDuration = ms; }
    preview.setDisabled(!available || !ms);
    failed = false;
    paint();
  });
  paint();
  localize(paint);
  return row;
}
