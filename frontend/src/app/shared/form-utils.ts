import { AbstractControl, FormGroup, ValidationErrors, ValidatorFn } from '@angular/forms';

/** Longitudes de contraseña de D-032 PR-22 (mínimo provisional de 10). El backend vuelve a validar. */
export const PASSWORD_MIN = 10;
export const PASSWORD_MAX = 128;

/** El control debe tener el mismo valor que otro control hermano (repetir la contraseña). */
export function sameAs(otherName: string): ValidatorFn {
  return (control: AbstractControl): ValidationErrors | null => {
    const other = control.parent?.get(otherName)?.value;
    return control.value && other && control.value !== other ? { mismatch: true } : null;
  };
}

/** Revalida la repetición cuando cambia la contraseña original. */
export function linkConfirm(form: FormGroup, password = 'password', confirm = 'confirm'): void {
  form.get(password)?.valueChanges.subscribe(() => form.get(confirm)?.updateValueAndValidity());
}
