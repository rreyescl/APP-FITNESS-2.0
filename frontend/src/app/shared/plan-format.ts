import { PlanStatus, Prescription } from '../core/models';

/** Fecha de calendario «2026-12-01» → «01/12/2026», sin conversión de zona horaria (D-027: fechas sin zona). */
export function calendarDate(iso: string | null | undefined): string {
  if (!iso) return '';
  const [y, m, d] = iso.split('-');
  return `${d}/${m}/${y}`;
}

export function validity(start: string, end: string): string {
  return `Del ${calendarDate(start)} al ${calendarDate(end)}`;
}

function n(v: number): string {
  return String(v).replace('.', ',');
}

/** Texto legible de una prescripción: «4 series × 8 repeticiones · 60 kg», «3 series × 45 s». */
export function prescriptionText(p: Prescription): string {
  const parts: string[] = [];
  const volume: string[] = [];
  if (p.sets != null) volume.push(`${n(p.sets)} ${p.sets === 1 ? 'serie' : 'series'}`);
  if (p.reps != null) volume.push(`${n(p.reps)} ${p.reps === 1 ? 'repetición' : 'repeticiones'}`);
  if (p.duration_s != null) volume.push(duration(p.duration_s));
  if (volume.length) parts.push(volume.join(' × '));
  if (p.load_kg != null) parts.push(`${n(p.load_kg)} kg`);
  return parts.join(' · ') || 'Sin prescripción';
}

export function duration(seconds: number): string {
  if (seconds < 60 || seconds % 60 !== 0) return `${n(seconds)} s`;
  return `${seconds / 60} min`;
}

export const PLAN_STATUS_LABEL: Record<PlanStatus, string> = {
  DRAFT: 'Borrador',
  PUBLISHED: 'Publicada',
  PUBLISHED_WITH_CHANGES: 'Publicada · cambios sin publicar',
};

const TUTORIAL_ID = /^[A-Za-z0-9_-]{6,20}$/;

/**
 * Solo se muestran enlaces HTTPS a youtube.com, www.youtube.com o youtu.be con forma de video. Es la misma regla que
 * aplica el backend; aquí evita mostrar un enlace si llegara algo distinto.
 */
export function safeTutorialUrl(url: string | null | undefined): string | null {
  if (!url) return null;
  let u: URL;
  try {
    u = new URL(url);
  } catch {
    return null;
  }
  if (u.protocol !== 'https:' || u.username || u.password || u.port || u.hash) return null;
  if (u.hostname === 'youtu.be') return TUTORIAL_ID.test(u.pathname.slice(1)) ? url : null;
  if (u.hostname !== 'youtube.com' && u.hostname !== 'www.youtube.com') return null;
  if (u.pathname.startsWith('/shorts/')) return TUTORIAL_ID.test(u.pathname.slice('/shorts/'.length)) ? url : null;
  if (u.pathname === '/watch') return TUTORIAL_ID.test(u.searchParams.get('v') ?? '') ? url : null;
  return null;
}

/** Comparación para buscar sin distinguir mayúsculas ni tildes. */
export function searchKey(text: string): string {
  return text.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase().trim();
}
