import { TestBed } from '@angular/core/testing';
import { MatSnackBar } from '@angular/material/snack-bar';
import { screen, within } from '@testing-library/angular';
import { Component } from '@angular/core';
import { mount } from '../testing/test-utils';
import { ConfirmService } from './confirm.service';

@Component({ template: '<button type="button">Origen</button>' })
class Host {}

describe('ConfirmService', () => {
  it('cierra el aviso abierto antes de mostrar el diálogo, que queda marcado como modal', async () => {
    const { user } = await mount(Host);
    TestBed.inject(MatSnackBar).open('Aviso previo', 'Cerrar');
    expect(await screen.findByText('Aviso previo')).toBeTruthy();
    const answer = TestBed.inject(ConfirmService).ask({ title: 'Confirmar', message: '¿Seguro?', confirmLabel: 'Sí' });
    const dialog = await screen.findByRole('dialog');
    expect(screen.queryByText('Aviso previo')).toBeNull();
    expect(dialog.getAttribute('aria-modal')).toBe('true');
    await user.click(within(dialog).getByRole('button', { name: 'Sí' }));
    expect(await answer).toBe(true);
  });

  it('Cancelar devuelve false', async () => {
    const { user } = await mount(Host);
    const answer = TestBed.inject(ConfirmService).ask({ title: 'Confirmar', message: '¿Seguro?', confirmLabel: 'Sí' });
    await user.click(within(await screen.findByRole('dialog')).getByRole('button', { name: 'Cancelar' }));
    expect(await answer).toBe(false);
  });
});
