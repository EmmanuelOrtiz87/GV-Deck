import { ChangeDetectionStrategy, Component, inject } from '@angular/core';

import { TranslatePipe } from '@shared';
import { NavigationService } from '../../../services';

@Component({
  selector: 'app-footer-bar',
  standalone: true,
  imports: [TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './footer-bar.component.html',
  styleUrls: ['./footer-bar.component.scss'],
})
export class FooterBarComponent {
  protected readonly nav = inject(NavigationService);
}
