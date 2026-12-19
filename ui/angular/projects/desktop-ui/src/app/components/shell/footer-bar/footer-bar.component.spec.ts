import { provideZonelessChangeDetection, signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ExternalLinkService } from '../../../services/external-link.service';
import { NavigationService } from '../../../services';
import { FooterBarComponent } from './footer-bar.component';
import { provideLocalizationTesting } from '../../../../testing/localization-test-support';

describe('FooterBarComponent', () => {
  let fixture: ComponentFixture<FooterBarComponent>;
  let openedLinks: string[];
  let versionLabel: ReturnType<typeof signal<string>>;

  beforeEach(() => {
    openedLinks = [];
    versionLabel = signal('3.0.0');

    TestBed.configureTestingModule({
      imports: [FooterBarComponent],
      providers: [
        provideZonelessChangeDetection(),
        ...provideLocalizationTesting(),
        { provide: NavigationService, useValue: { versionLabel } },
        { provide: ExternalLinkService, useValue: { open: (url: string) => openedLinks.push(url) } },
      ],
    });

    fixture = TestBed.createComponent(FooterBarComponent);
    fixture.detectChanges();
  });

  it('keeps the status bar free of external links', () => {
    expect(fixture.nativeElement.querySelector('a')).toBeNull();
    expect(openedLinks).toEqual([]);
  });

  it('shows the GV Deck release and keeps the host version tooltip live', () => {
    const badge = fixture.nativeElement.querySelector('.footer-version') as HTMLElement;
    expect(badge.textContent?.trim()).toBe('GV Deck 1.8.0');
    expect(badge.title).toBe('Version 3.0.0');

    versionLabel.set('3.0.1');
    fixture.detectChanges();

    expect(badge.title).toBe('Version 3.0.1');
    expect(badge.textContent?.trim()).toBe('GV Deck 1.8.0');
  });
});
