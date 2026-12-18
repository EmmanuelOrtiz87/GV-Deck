import { ChangeDetectionStrategy, Component, computed, inject, input, output } from '@angular/core';
import { AppStrings, GridWidget, WidgetIconRef, iconPackReferenceOf } from '@macro-deck/runtime';
import { ButtonComponent, IconImageService, LocalizationService, TranslatePipe } from '@shared';

@Component({
  selector:'app-studio-inspector',
  imports:[ButtonComponent, TranslatePipe],
  changeDetection:ChangeDetectionStrategy.OnPush,
  template: `
    <label for="studio-tile">Inspector</label>
    <select id="studio-tile" [value]="selected()?.id ?? ''" (change)="pick($event)">
      <option disabled value="">— {{ selection().size }} / {{ widgets().length }} —</option>
      @for (item of ordered(); track item.id) {
        <option [value]="item.id" [selected]="item.id === selected()?.id">{{ caption(item) }}</option>
      }
    </select>
    @if (selected(); as item) {
      <div class="info">
        @if (preview(); as url) { <img [src]="url" alt=""> }
        <strong>{{ item.w }} × {{ item.h }}</strong>
        <shared-button iconOnly variant="secondary" [ariaLabel]="'macrodeck:Common.Copy' | translate"
          [title]="'macrodeck:Common.Copy' | translate" (click)="copy.emit(item)">
          <span class="icon icon-copy icon-sm"></span>
        </shared-button>
      </div>
      <shared-button fill variant="primary" (click)="edit.emit(item)">
        <span class="icon icon-pencil icon-sm"></span>{{ 'macrodeck:Common.Edit' | translate }}
      </shared-button>
    }
  `,
  styles:`
    :host {display:grid; gap:.65rem; padding:1rem; border-top:1px solid var(--color-border); overflow:auto;
      background:linear-gradient(160deg,var(--color-accent-muted),transparent 80%); max-height:50%}
    label {font-size:.72rem; font-weight:600; text-transform:uppercase; letter-spacing:.12em; color:var(--studio-ink)}
    select {font:inherit; font-size:.85rem; border:1px solid var(--color-border); color:var(--color-text-primary);
      background:var(--color-bg-primary); width:100%; min-width:0; padding:.55rem; border-radius:.7rem}
    .info {display:flex; align-items:center; gap:.55rem; font-size:.85rem}
    strong {flex:1; font-variant-numeric:tabular-nums}
    img {width:2.5rem; height:2.5rem; object-fit:contain; padding:.25rem; border-radius:.65rem; background:#1a2334}
    @media(max-width:56rem) { :host {padding:.6rem} img {display:none} }
  `
})
export class StudioInspectorComponent {
  readonly widgets = input.required<readonly GridWidget[]>();
  readonly selection = input.required<ReadonlySet<string>>();
  readonly choose = output<string>();
  readonly edit = output<GridWidget>();
  readonly copy = output<GridWidget>();
  private readonly localization = inject(LocalizationService);
  private readonly images = inject(IconImageService);
  protected readonly ordered = computed(() => [...this.widgets()].sort((a,b) => a.y-b.y || a.x-b.x));
  protected readonly selected = computed(() => this.selection().size === 1
    ? this.widgets().find(item => this.selection().has(item.id)) : undefined);
  protected readonly preview = computed(() => {
    const data = this.selected()?.data as {icon?:WidgetIconRef} | undefined;
    return this.images.getIconUrl(iconPackReferenceOf(data?.icon),128);
  });

  protected caption(item:GridWidget):string {
    const label = (item.data as {label?:unknown})?.label;
    const fallback = item.type === 'ActionButton'
      ? this.localization.translateKey(AppStrings.WebClient.Widgets.ActionButton.Name) : item.type;
    return (item.y+1)+' × '+(item.x+1)+'　'+(typeof label==='string' && label.trim() ? label : fallback);
  }

  protected pick(event:Event):void {
    const id = (event.target as HTMLSelectElement).value;
    if (this.widgets().some(item=>item.id===id)) this.choose.emit(id);
  }
}
