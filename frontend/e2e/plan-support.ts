import { Page, expect } from '@playwright/test';

export interface ExerciseSpec { name: string; sets: string; reps?: string; duration?: string; load?: string; notes?: string }
export interface SessionSpec { label: string; exercises: ExerciseSpec[] }

function iso(offsetDays: number): string {
  const d = new Date();
  d.setDate(d.getDate() + offsetDays);
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
}

/** Rellena el editor de planificaciones con la interfaz real (sin atajos por la API). */
export async function fillPlan(page: Page, name: string, sessions: SessionSpec[], startOffset = -2, endOffset = 28): Promise<void> {
  await page.getByLabel('Nombre de la planificación').fill(name);
  await page.getByLabel('Descripción (opcional)').fill('Planificación ficticia de la demo.');
  await page.getByLabel('Inicio de la vigencia').fill(iso(startOffset));
  await page.getByLabel('Término de la vigencia').fill(iso(endOffset));
  for (let si = 0; si < sessions.length; si++) {
    if (si > 0) await page.getByRole('button', { name: 'Añadir sesión' }).click();
    const label = page.locator('fieldset').nth(si).getByLabel('Nombre o día de la sesión');
    await label.fill(sessions[si].label);
    for (let ei = 0; ei < sessions[si].exercises.length; ei++) {
      const e = sessions[si].exercises[ei];
      await page.getByRole('button', { name: `Añadir ejercicio a la sesión ${si + 1}` }).click();
      const row = page.getByRole('group', { name: `Ejercicio ${ei + 1} de la sesión ${si + 1}`, exact: true });
      await row.getByRole('combobox', { name: 'Ejercicio' }).fill(e.name);
      await page.getByRole('option', { name: new RegExp(`^${e.name.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}(, con tutorial)?$`) }).click();
      await row.getByLabel('Series').fill(e.sets);
      if (e.reps) await row.getByLabel('Repeticiones').fill(e.reps);
      if (e.duration) await row.getByLabel('Duración (segundos)').fill(e.duration);
      if (e.load) await row.getByLabel('Carga en kg (opcional)').fill(e.load);
      if (e.notes) await row.getByLabel('Indicaciones (opcional)').fill(e.notes);
    }
  }
}

export async function saveDraft(page: Page, expectedVersion: number): Promise<void> {
  await page.getByRole('button', { name: 'Guardar borrador' }).click();
  await expect(page.getByText(`Borrador guardado (versión ${expectedVersion}).`)).toBeVisible();
}

export async function publish(page: Page, version: number): Promise<void> {
  await page.getByRole('button', { name: `Publicar versión ${version}` }).click();
  const dialog = page.getByRole('dialog');
  await expect(dialog).toContainText('podrá consultarla desde');
  await dialog.getByRole('button', { name: 'Publicar' }).click();
  await expect(page.getByRole('button', { name: `Versión ${version} publicada` })).toBeVisible();
}

/** Ejercicios del catálogo real (importado de la referencia). «side plank rotation» no tiene tutorial. */
export const DEMO_SESSIONS: SessionSpec[] = [
  { label: 'Día 1 — Piernas', exercises: [
    { name: 'back squat', sets: '4', reps: '8', load: '50', notes: 'Baja controlado' },
    { name: 'Leg curl', sets: '3', reps: '12' }] },
  { label: 'Día 2 — Empuje', exercises: [
    { name: 'Doble d.b press pecho en banco plano', sets: '4', reps: '8', load: '35' },
    { name: 'Seated row', sets: '4', reps: '10', load: '30' }] },
  { label: 'Día 3 — Core', exercises: [
    { name: 'plancha', sets: '3', duration: '45', notes: 'Espalda neutra' },
    { name: 'side plank rotation', sets: '3', reps: '10' }] },
];
