import AxeBuilder from '@axe-core/playwright';
import { Page, TestInfo, expect } from '@playwright/test';

/** WCAG 2.1 A y AA, incluido el contraste de color, en navegador real. */
export async function expectNoAxeViolations(page: Page, info: TestInfo, label: string): Promise<void> {
  // Se analiza el estado estable: sin animaciones en curso (por ejemplo, la aparición de un diálogo).
  await page.waitForFunction(() => document.getAnimations().every((a) => a.playState !== 'running'));
  const result = await new AxeBuilder({ page }).withTags(['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa']).analyze();
  const summary = result.violations.map((v) => `${v.id} (${v.impact}): ${v.nodes.map((n) => n.target.join(' ') + ' → ' + (n.failureSummary ?? '').replace(/\s+/g, ' ')).join(' | ')}`);
  await info.attach(`axe-${label}.json`, { body: JSON.stringify({ url: page.url(), passes: result.passes.length, violations: result.violations }, null, 2), contentType: 'application/json' });
  expect(summary, `violaciones de axe en «${label}»`).toEqual([]);
}

/** Sin desplazamiento horizontal: el contenido se adapta al ancho (WCAG 1.4.10 reflujo). */
export async function expectNoHorizontalScroll(page: Page, label: string): Promise<void> {
  const { scroll, width, offenders } = await page.evaluate(() => {
    const w = document.documentElement.clientWidth;
    const bad = [...document.querySelectorAll<HTMLElement>('body *')]
      .filter((e) => { const r = e.getBoundingClientRect(); return r.width > 0 && r.right > w + 1 && getComputedStyle(e).position !== 'fixed' && !e.closest('.table-wrap'); })
      .slice(0, 5).map((e) => `${e.tagName.toLowerCase()}.${[...e.classList].join('.')}`);
    return { scroll: document.documentElement.scrollWidth, width: w, offenders: bad };
  });
  expect(scroll, `desplazamiento horizontal en «${label}»: ${offenders.join(', ')}`).toBeLessThanOrEqual(width);
}

/** El elemento con foco tiene un indicador visible (contorno o sombra). */
export async function expectVisibleFocus(page: Page): Promise<string> {
  const info = await page.evaluate(() => {
    const el = document.activeElement as HTMLElement | null;
    if (!el || el === document.body) return { ok: false, what: 'sin foco' };
    const own = getComputedStyle(el);
    const ripple = el.querySelector('.mat-focus-indicator, .mat-mdc-focus-indicator, .mdc-checkbox__ripple, .mat-mdc-button-persistent-ripple');
    const indicator = ripple ? getComputedStyle(ripple, '::before') : null;
    const field = el.closest('mat-form-field');
    if (field) {
      // En los campos de Material el foco se muestra con el contorno y la línea inferior reforzados (styles.scss).
      const box = field.querySelector('.mdc-text-field');
      const st = box ? getComputedStyle(box) : null;
      const ok = field.classList.contains('mat-focused') && !!st && st.outlineStyle !== 'none' && parseFloat(st.outlineWidth) >= 2;
      return { ok, what: `campo ${field.querySelector('label')?.textContent?.trim() ?? ''}` };
    }
    const outline = own.outlineStyle !== 'none' && parseFloat(own.outlineWidth) > 0;
    const shadow = own.boxShadow !== 'none';
    const material = !!indicator && indicator.display !== 'none' && (indicator.borderStyle !== 'none' || indicator.opacity !== '0');
    return { ok: outline || shadow || material, what: `${el.tagName.toLowerCase()} ${el.getAttribute('aria-label') ?? el.textContent?.trim().slice(0, 30) ?? ''}` };
  });
  expect(info.ok, `foco visible en ${info.what}`).toBe(true);
  return info.what;
}
