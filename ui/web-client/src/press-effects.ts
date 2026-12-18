import { gestureText } from './gestures';
import { createButton, createSettingsRow } from './ui';

const key = 'gv-deck.press-effect';
const modes = ['wave', 'prism', 'glow', 'off'];
let fallback: string | undefined;

function mode(): string {
  if (fallback) return fallback;
  try {
    const value = window.localStorage.getItem(key);
    return value && modes.indexOf(value) !== -1 ? value : 'wave';
  } catch { return 'wave'; }
}

function reduced(): boolean {
  return !!window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
}

// Outside the widget tree so a repaint cannot replace the pulse or receive its events.
function illuminate(tile: HTMLElement, point?: PointerEvent): void {
  const style = mode();
  if (style === 'off' || reduced()) return;
  const old = tile.querySelector('.gv-pulse');
  if (old) old.remove();
  const rect = tile.getBoundingClientRect();
  const pulse = document.createElement('span');
  pulse.className = 'gv-pulse gv-' + style;
  pulse.setAttribute('aria-hidden', 'true');
  if (style !== 'glow') {
    const size = 2 * Math.sqrt(rect.width * rect.width + rect.height * rect.height);
    pulse.style.width = pulse.style.height = size + 'px';
    pulse.style.left = (point && rect.width ? 100 * (point.clientX - rect.left) / rect.width : 50) + '%';
    pulse.style.top = (point && rect.height ? 100 * (point.clientY - rect.top) / rect.height : 50) + '%';
  }
  tile.appendChild(pulse);
  // Also clear cancelled animations and clients without CSS animation support.
  window.setTimeout(() => pulse.remove(), 540);
}

export function bindPressEffects(host: HTMLElement): void {
  host.addEventListener('pointerdown', event => {
    if (event.button !== 0 || !(event.target instanceof Element)) return;
    const tile = event.target.closest<HTMLElement>('.deck-grid-tile');
    if (tile && host.contains(tile)) illuminate(tile, event);
  }, { capture: true, passive: true });
}

export function effectsRow(localize: (paint: () => void) => void): HTMLElement {
  const select = document.createElement('select');
  for (const value of modes) {
    const option = document.createElement('option');
    option.value = value;
    select.appendChild(option);
  }
  select.value = mode();
  const preview = createButton({ label: '', onClick: () => illuminate(preview.element) });
  preview.element.classList.add('gv-preview');
  const controls = document.createElement('div');
  controls.className = 'gv-haptics';
  controls.appendChild(select);
  controls.appendChild(preview.element);
  const row = createSettingsRow({ label: '', description: ' ', control: controls });
  function paint(): void {
    const title = gestureText('Efecto al pulsar', 'Press effect', 'Efeito ao tocar');
    row.querySelector('.wc-settings-row-label')!.textContent = title;
    row.querySelector('.wc-settings-row-desc')!.textContent = reduced()
      ? gestureText('Movimiento reducido activo.', 'Reduced motion is on.', 'Movimento reduzido ativo.')
      : gestureText('Probalo sin ejecutar acciones.', 'Preview without running actions.', 'Teste sem executar ações.');
    select.setAttribute('aria-label', title);
    select.options[0].textContent = gestureText('Onda', 'Wave', 'Onda');
    select.options[1].textContent = gestureText('Prisma', 'Prism', 'Prisma');
    select.options[2].textContent = gestureText('Halo', 'Glow', 'Halo');
    select.options[3].textContent = gestureText('No', 'Off', 'Não');
    preview.setLabel(gestureText('Probar', 'Test', 'Testar'));
    preview.setDisabled(select.value === 'off' || reduced());
  }
  select.addEventListener('change', () => {
    if (modes.indexOf(select.value) === -1) return;
    try {
      window.localStorage.setItem(key, select.value);
      fallback = undefined;
    } catch { fallback = select.value; }
    paint();
  });
  paint();
  localize(paint);
  return row;
}
