import { Injectable, inject } from '@angular/core';
import { MatDialog } from '@angular/material/dialog';
import { MatSnackBar } from '@angular/material/snack-bar';
import { firstValueFrom } from 'rxjs';
import { ConfirmData, ConfirmDialogComponent } from './confirm-dialog.component';

/**
 * Confirmación modal. Cierra cualquier aviso abierto para que el foco no pueda salir del diálogo (WCAG 2.4.3) y lo
 * marca como modal para lectores de pantalla. Al cerrarse, el foco vuelve al botón que lo abrió.
 */
@Injectable({ providedIn: 'root' })
export class ConfirmService {
  private readonly dialog = inject(MatDialog);
  private readonly snack = inject(MatSnackBar);

  async ask(data: ConfirmData): Promise<boolean> {
    // Se espera a que el aviso termine de cerrarse: durante su animación de salida su botón aún podría recibir el foco.
    const open = this.snack._openedSnackBarRef;
    if (open) {
      const closed = firstValueFrom(open.afterDismissed());
      open.dismiss();
      await closed;
    }
    const ref = this.dialog.open<ConfirmDialogComponent, ConfirmData, boolean>(ConfirmDialogComponent, {
      data,
      autoFocus: 'dialog',
      restoreFocus: true,
      ariaModal: true,
      ariaDescribedBy: 'af-confirm-message',
    });
    return (await firstValueFrom(ref.afterClosed())) === true;
  }
}
