import { inject } from '@angular/core';
import { Routes } from '@angular/router';
import { authGuard, guestGuard, roleGuard } from './core/guards';
import { SessionStore } from './core/session.store';

/**
 * Las guardas son ayuda de navegación: el backend vuelve a validar sesión, rol y propiedad en cada solicitud.
 * Los textos de usuario van en español y las rutas técnicas en inglés.
 */
export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'app' },
  { path: 'login', canActivate: [guestGuard], loadComponent: () => import('./pages/auth/login.page').then((m) => m.LoginPage), title: 'Iniciar sesión · App Fitness' },
  { path: 'register', canActivate: [guestGuard], loadComponent: () => import('./pages/auth/register.page').then((m) => m.RegisterPage), title: 'Crear cuenta · App Fitness' },
  { path: 'verify-email', loadComponent: () => import('./pages/auth/verify-email.page').then((m) => m.VerifyEmailPage), title: 'Confirmar correo · App Fitness' },
  { path: 'forgot-password', loadComponent: () => import('./pages/auth/forgot-password.page').then((m) => m.ForgotPasswordPage), title: 'Recuperar contraseña · App Fitness' },
  { path: 'reset-password', loadComponent: () => import('./pages/auth/reset-password.page').then((m) => m.ResetPasswordPage), title: 'Contraseña nueva · App Fitness' },
  { path: 'accept-invitation', loadComponent: () => import('./pages/invitation/accept-invitation.page').then((m) => m.AcceptInvitationPage), title: 'Invitación · App Fitness' },
  {
    path: 'app',
    canActivate: [authGuard],
    loadComponent: () => import('./shell/shell.component').then((m) => m.ShellComponent),
    children: [
      {
        path: '',
        pathMatch: 'full',
        redirectTo: () => {
          const s = inject(SessionStore);
          if (s.isTeacher()) return '/app/teacher/home';
          if (s.isStudent()) return '/app/student/plans';
          return '/app/no-roles';
        },
      },
      { path: 'profile', loadComponent: () => import('./pages/account/profile.page').then((m) => m.ProfilePage), title: 'Mi perfil · App Fitness' },
      { path: 'activate-teacher', loadComponent: () => import('./pages/account/activate-teacher.page').then((m) => m.ActivateTeacherPage), title: 'Activar perfil de profesor · App Fitness' },
      { path: 'no-roles', loadComponent: () => import('./pages/system/message.pages').then((m) => m.NoRolesPage), title: 'Sin rol activo · App Fitness' },
      { path: 'not-available', loadComponent: () => import('./pages/system/message.pages').then((m) => m.NotAvailablePage), title: 'No disponible · App Fitness' },
      {
        path: 'teacher',
        canActivate: [roleGuard('TEACHER')],
        children: [
          { path: '', pathMatch: 'full', redirectTo: 'home' },
          { path: 'home', loadComponent: () => import('./pages/plans/teacher-home.page').then((m) => m.TeacherHomePage), title: 'Inicio · App Fitness' },
          { path: 'plans/new', loadComponent: () => import('./pages/plans/plan-editor.page').then((m) => m.PlanEditorPage), title: 'Nueva planificación · App Fitness' },
          { path: 'plans/:planId', loadComponent: () => import('./pages/plans/plan-editor.page').then((m) => m.PlanEditorPage), title: 'Planificación · App Fitness' },
          { path: 'plans/:planId/versions/:version', loadComponent: () => import('./pages/plans/version-view.page').then((m) => m.VersionViewPage), title: 'Versión · App Fitness' },
          { path: 'students', loadComponent: () => import('./pages/teacher/students.page').then((m) => m.StudentsPage), title: 'Alumnos · App Fitness' },
          { path: 'students/:linkId', loadComponent: () => import('./pages/teacher/student-detail.page').then((m) => m.StudentDetailPage), title: 'Vinculación · App Fitness' },
          { path: 'invitations', loadComponent: () => import('./pages/teacher/invitations.page').then((m) => m.InvitationsPage), title: 'Invitaciones · App Fitness' },
        ],
      },
      {
        path: 'student',
        canActivate: [roleGuard('STUDENT')],
        children: [
          { path: '', pathMatch: 'full', redirectTo: 'plans' },
          { path: 'plans', loadComponent: () => import('./pages/plans/student-plans.page').then((m) => m.StudentPlansPage), title: 'Mis planificaciones · App Fitness' },
          { path: 'plans/:planId', loadComponent: () => import('./pages/plans/student-plan.page').then((m) => m.StudentPlanPage), title: 'Planificación · App Fitness' },
          { path: 'places', loadComponent: () => import('./pages/student/places.page').then((m) => m.PlacesPage), title: 'Mis lugares · App Fitness' },
          { path: 'places/new', loadComponent: () => import('./pages/student/place-form.page').then((m) => m.PlaceFormPage), title: 'Nuevo lugar · App Fitness' },
          { path: 'places/:placeId', loadComponent: () => import('./pages/student/place-form.page').then((m) => m.PlaceFormPage), title: 'Lugar · App Fitness' },
          { path: 'teachers', loadComponent: () => import('./pages/student/teachers.page').then((m) => m.TeachersPage), title: 'Mis profesores · App Fitness' },
        ],
      },
      { path: '**', loadComponent: () => import('./pages/system/message.pages').then((m) => m.NotFoundPage), title: 'No encontrado · App Fitness' },
    ],
  },
  { path: '**', loadComponent: () => import('./pages/system/message.pages').then((m) => m.NotFoundPage), title: 'No encontrado · App Fitness' },
];
