import { volumeControl } from './volume';

describe('PC volume', () => {
  it('loads the current value, previews locally and writes only on release', async () => {
    const write = jasmine.createSpy().and.resolveTo({level:53});
    const panel = volumeControl({read: async () => ({level:40}), write}, () => {});
    const slider = panel.querySelector('input')!;
    expect(panel.hidden).toBeTrue();
    await Promise.resolve();
    expect(panel.hidden).toBeFalse();
    expect(slider.value).toBe('40');
    slider.value = '52';
    slider.dispatchEvent(new Event('input'));
    expect(write).not.toHaveBeenCalled();
    expect(panel.querySelector('output')!.textContent).toBe('52%');
    slider.dispatchEvent(new Event('change'));
    slider.dispatchEvent(new Event('change'));
    expect(write).toHaveBeenCalledOnceWith(52);
    await Promise.resolve();
    expect(slider.value).toBe('53');
  });
  it('hides the slider without a valid reading', async () => {
    const panel = volumeControl({read: async () => ({level:130}), write: jasmine.createSpy()}, () => {});
    await Promise.resolve();
    expect(panel.hidden).toBeTrue();
  });
});
