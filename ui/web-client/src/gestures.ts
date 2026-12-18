const key = 'gv-deck.navigation-gestures';
let fallback = true;

export function gesturesEnabled(): boolean {
  try { return window.localStorage.getItem(key) !== 'off'; }
  catch { return fallback; }
}

export function setGesturesEnabled(enabled: boolean): void {
  fallback = enabled;
  try { window.localStorage.setItem(key, enabled ? 'on' : 'off'); }
  catch { /* Storage denied in this browser. Keep the setting for this session. */ }
}

export function gestureText(es: string, en: string, pt: string): string {
  const language = (document.documentElement.lang || navigator.language || 'es').slice(0, 2).toLowerCase();
  return language === 'es' ? es : language === 'pt' ? pt : en;
}
