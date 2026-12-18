import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { AppStrings } from '@macro-deck/runtime';
import { ThemeService, TranslatePipe } from '@shared';

@Component({
  selector: 'app-studio-theme',
  imports: [TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div role="group" [attr.aria-label]="labels.ThemeModeLabel | translate">
      @for (choice of choices; track choice.id) {
        <button type="button" [attr.aria-pressed]="theme.themeMode() === choice.id"
          [title]="choice.title | translate" [attr.aria-label]="choice.title | translate"
          (click)="theme.setThemeMode(choice.id)">
          <span class="icon icon-sm" [class]="'icon-' + choice.icon" aria-hidden="true"></span>
          <span class="name">{{ choice.name || (choice.title | translate) }}</span>
        </button>
      }
    </div>
  `,
  styles: `
    div { display:flex; gap:2px; padding:3px; background:var(--color-bg-primary); border:1px solid var(--color-border); border-radius:2rem }
    button { display:flex; gap:.4rem; align-items:center; padding:0 .72rem; height:1.75rem; border:0; background:transparent;
      border-radius:2rem; font:inherit; font-size:.8rem; color:var(--color-text-secondary) }
    button:hover { background:var(--color-bg-hover) }
    button[aria-pressed=true] { background:var(--studio-ink); color:var(--color-bg-primary); font-weight:600 }
    button:focus-visible { outline:2px solid var(--studio-ink); outline-offset:2px }
    @media(max-width:70rem) { .name {display:none} button {padding:0 .45rem} }
  `
})
export class StudioThemeComponent {
  protected readonly theme = inject(ThemeService);
  protected readonly labels = AppStrings.Settings.Appearance;
  protected readonly choices = [
    {id:'dark', icon:'moon', name:'Estudio', title:this.labels.Dark},
    {id:'light', icon:'sun', name:'Luz', title:this.labels.Light},
    {id:'system', icon:'device-desktop', name:'', title:this.labels.System},
  ] as const;
}
