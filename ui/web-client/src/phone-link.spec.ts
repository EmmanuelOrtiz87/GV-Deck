import { encodeCommand } from './phone-link';

describe('GV Deck Android commands', () => {
  it('restricts the channel to bounded, window-local commands', () => {
    for (const brightnessPercent of [-1, 101, NaN, 0.2, '3', null])
      expect(encodeCommand({ command: 'setBrightness', brightnessPercent })).toBeNull();
    for (const brightnessPercent of [0, 50, 100])
      expect(encodeCommand({ command: 'setBrightness', brightnessPercent })).toBe('brightness:' + brightnessPercent);
    expect(encodeCommand({command: 'setOrientation', orientation: 'automatic'})).toBe('orientation:automatic');
    expect(encodeCommand({command: 'setOrientation', orientation: 'other'})).toBeNull();
    expect(encodeCommand({command: 'vibrate'})).toBe('vibrate');
    for (const command of ['screenOff', 'screenshot', 'focus', 'open', 'eval'])
      expect(encodeCommand({command})).toBeNull();
  });
});
