import { bindPressEffects, effectsRow } from './press-effects';

describe('GV Deck press effects', () => {
  const key = 'gv-deck.press-effect';
  let media: PropertyDescriptor | undefined;
  const host = document.createElement('div');
  function press(target: Element, button = 0) {
    const event = new MouseEvent('pointerdown', { button, bubbles: true, cancelable: true });
    target.dispatchEvent(event);
    return event;
  }
  beforeAll(() => bindPressEffects(host));
  beforeEach(() => {
    media = Object.getOwnPropertyDescriptor(window, 'matchMedia');
    Object.defineProperty(window, 'matchMedia', { configurable: true, writable: true, value: () => ({ matches: false }) });
    jasmine.clock().install();
    host.innerHTML = '<div class="deck-grid-tile"><div></div></div>';
    localStorage.removeItem(key);
  });
  afterEach(() => {
    jasmine.clock().uninstall();
    localStorage.removeItem(key);
    if (media) Object.defineProperty(window, 'matchMedia', media);
    else Reflect.deleteProperty(window, 'matchMedia');
  });

  it('animates occupied tiles only without swallowing or multiplying presses', () => {
    const face = host.querySelector('.deck-grid-tile > div')!;
    press(host);
    press(face, 2);
    expect(host.querySelector('.gv-pulse')).toBeNull();
    const listener = jasmine.createSpy();
    face.addEventListener('pointerdown', listener);
    expect(press(face).defaultPrevented).toBeFalse();
    expect(listener).toHaveBeenCalledTimes(1);
    press(face);
    expect(host.querySelectorAll('.gv-wave').length).toBe(1);
    jasmine.clock().tick(550);
    expect(host.querySelector('.gv-wave')).toBeNull();
  });

  it('previews all presets locally and respects off and reduced motion', () => {
    const row = effectsRow(() => {});
    const select = row.querySelector('select')!;
    const test = row.querySelector('button')!;
    expect(select.value).toBe('wave');
    for (const value of ['prism', 'glow', 'off']) {
      select.value = value;
      select.dispatchEvent(new Event('change'));
      test.click();
      expect(test.disabled).toBe(value === 'off');
      if (value !== 'off') expect(test.querySelector('.gv-' + value)).not.toBeNull();
      expect(localStorage.getItem(key)).toBe(value);
      jasmine.clock().tick(550);
    }
    press(host.firstElementChild!);
    expect(host.querySelector('.gv-pulse')).toBeNull();
    localStorage.setItem(key, 'wave');
    Object.defineProperty(window, 'matchMedia', { configurable: true, value: () => ({ matches: true }) });
    press(host.firstElementChild!);
    expect(host.querySelector('.gv-pulse')).toBeNull();
    expect(effectsRow(() => {}).querySelector('button')!.disabled).toBeTrue();
  });
});
