import { UiComponentEvents } from '@macro-deck/runtime';
import { hapticsRow, vibrateOnPress } from './haptics';

describe('GV Deck local vibration', () => {
  const key = 'gv-deck.haptics-ms';
  const original = Object.getOwnPropertyDescriptor(navigator, 'vibrate');
  const hidden = Object.getOwnPropertyDescriptor(document, 'hidden');
  const row = () => hapticsRow(paint => paint());
  function install(vibrate: unknown) {
    Object.defineProperty(navigator, 'vibrate', { configurable: true, value: vibrate });
    Object.defineProperty(document, 'hidden', { configurable: true, value: false });
  }

  afterEach(() => {
    if (original) Object.defineProperty(navigator, 'vibrate', original);
    else Reflect.deleteProperty(navigator, 'vibrate');
    if (hidden) Object.defineProperty(document, 'hidden', hidden);
    else Reflect.deleteProperty(document, 'hidden');
    localStorage.removeItem(key);
  });

  it('renders before the first language change', () => {
    install(() => true);
    const settings = hapticsRow(() => {});
    expect(settings.querySelector('select')!.getAttribute('aria-label')).toBeTruthy();
    expect(settings.querySelector('option')!.textContent).toBeTruthy();
    expect(settings.querySelector('button')!.textContent).toBeTruthy();
  });

  it('is opt-in, remembers duration, previews locally and ignores lifecycle events', () => {
    const vibrate = jasmine.createSpy().and.returnValue(true);
    install(vibrate);
    const settings = row();
    const select = settings.querySelector('select')!;
    const test = settings.querySelector('button')!;
    expect(test.disabled).toBeTrue();
    vibrateOnPress('onShortPress');
    expect(vibrate).not.toHaveBeenCalled();
    select.value = '20';
    select.dispatchEvent(new Event('change'));
    test.click();
    expect(vibrate).toHaveBeenCalledOnceWith(20);
    expect(row().querySelector('select')!.value).toBe('20');
    select.value = '200';
    select.dispatchEvent(new Event('change'));
    vibrateOnPress('onTouchStart');
    vibrateOnPress('onTouchEnd');
    vibrateOnPress('onShortPress');
    vibrateOnPress(UiComponentEvents.Press);
    expect(vibrate.calls.allArgs()).toEqual([[20], [200], [200]]);
    select.value = '0';
    select.dispatchEvent(new Event('change'));
    vibrateOnPress('onLongPress');
    expect(vibrate.calls.count()).toBe(3);
  });

  it('handles invalid storage, missing APIs, denial and exceptions without breaking presses', () => {
    install(undefined);
    localStorage.setItem(key, '900');
    expect(row().querySelector('select')!.disabled).toBeTrue();
    localStorage.setItem(key, '50');
    install(() => { throw new Error('blocked'); });
    expect(() => vibrateOnPress('onShortPress')).not.toThrow();
    install(() => false);
    const settings = row();
    const detail = settings.querySelector('[role=status]')!;
    const before = detail.textContent;
    settings.querySelector('button')!.click();
    expect(detail.textContent).not.toBe(before);
  });
});
