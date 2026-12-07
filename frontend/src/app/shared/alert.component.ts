import { ChangeDetectionStrategy, Component, ElementRef, afterNextRender, inject, input } from '@angular/core';

/**
 * Mensaje de error, éxito o información. Los errores se anuncian a lectores de pantalla (role="alert") y los demás
 * como estado (role="status"). El icono es un SVG local decorativo: no se cargan fuentes externas.
 */
@Component({
  selector: 'af-alert',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="alert" [class]="'alert ' + kind()" [attr.role]="kind() === 'error' ? 'alert' : 'status'" [attr.tabindex]="focusOnShow() ? -1 : null">
      <svg aria-hidden="true" focusable="false" viewBox="0 0 24 24" width="22" height="22">
        @switch (kind()) {
          @case ('error') { <path fill="currentColor" d="M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20Zm1 15h-2v-2h2v2Zm0-4h-2V7h2v6Z" /> }
          @case ('success') { <path fill="currentColor" d="M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20Zm-2 15-5-5 1.4-1.4L10 14.2l7.6-7.6L19 8l-9 9Z" /> }
          @default { <path fill="currentColor" d="M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20Zm1 15h-2v-6h2v6Zm0-8h-2V7h2v2Z" /> }
        }
      </svg>
      <div class="text"><ng-content /></div>
    </div>
  `,
  styles: `
    .alert:focus { outline: 3px solid var(--mat-sys-primary, #0b57d0); outline-offset: 2px; }
    .alert { display: flex; gap: .75rem; align-items: flex-start; padding: .75rem 1rem; border-radius: 12px; border: 1px solid; margin-bottom: 1rem; }
    svg { flex: none; margin-top: 1px; }
    .text { min-width: 0; overflow-wrap: anywhere; }
    .error { background: #fdecea; border-color: #b3261e; color: #410e0b; }
    .success { background: #e6f4ea; border-color: #1e6b34; color: #0b2e16; }
    .info { background: #e8f0fe; border-color: #1a5fb4; color: #0a2a52; }
  `,
})
export class AlertComponent {
  readonly kind = input<'error' | 'success' | 'info'>('info');
  /**
   * Lleva el foco al mensaje cuando sustituye al formulario (por ejemplo «registro enviado»): sin esto el foco quedaría en
   * un botón que ya no existe y el lector de pantalla perdería la posición.
   */
  readonly focusOnShow = input(false);
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);

  constructor() {
    afterNextRender(() => {
      if (this.focusOnShow()) this.host.nativeElement.querySelector<HTMLElement>('.alert')?.focus();
    });
  }
}
