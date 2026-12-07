import { EquipmentCategory, PlaceItem, PlaceKind } from '../core/models';

export const PLACE_KIND_LABEL: Record<PlaceKind, string> = { GYM: 'Gimnasio', CENTER: 'Centro deportivo', HOME: 'Domicilio', OTHER: 'Otro' };
export const PLACE_KINDS: PlaceKind[] = ['GYM', 'CENTER', 'HOME', 'OTHER'];

/**
 * Copia informativa de los límites provisionales (P-09) para avisar antes de enviar.
 * La fuente es la configuración del backend (af.places.*), que vuelve a validar siempre.
 */
export const PLACE_LIMITS = { nameMaxLength: 80, labelMaxLength: 60, maxCustomItems: 30 } as const;

export interface CategoryGroup { code: string; name: string; items: PlaceItem[]; }

/** Agrupa el inventario de un lugar por categoría, en el orden del catálogo. Omite las categorías vacías. */
export function groupByCategory(items: PlaceItem[], catalog: EquipmentCategory[]): CategoryGroup[] {
  return catalog
    .map((c) => ({ code: c.code, name: c.name, items: items.filter((i) => i.categoryCode === c.code) }))
    .filter((g) => g.items.length > 0);
}

export function equipmentCount(n: number, custom: number): string {
  const total = n + custom;
  if (total === 0) return 'Sin equipamiento registrado';
  return total === 1 ? '1 elemento' : `${total} elementos`;
}
