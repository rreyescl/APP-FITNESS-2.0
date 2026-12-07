/** Modelos del contrato /api/v1. Nombres técnicos en inglés, tal como los entrega el backend. */
export type ProfileRole = 'TEACHER' | 'STUDENT';

export interface Me {
  personId: string;
  displayName: string;
  profiles: ProfileRole[];
}

export type InvitationStatus = 'PENDING' | 'ACCEPTED' | 'EXPIRED' | 'CANCELLED';

export interface Invitation {
  id: string;
  email: string;
  status: InvitationStatus;
  expiresAt: string;
  createdAt: string;
}

export interface StudentLink {
  linkId: string;
  displayName: string;
  since: string;
}

export interface TeacherLink {
  linkId: string;
  displayName: string;
  since: string;
}

export interface PublicInvitation {
  teacherDisplayName: string;
  invitedEmail: string;
  expiresAt: string;
}

export type AcceptOutcome = 'LINKED' | 'ALREADY_LINKED' | 'ALREADY_ACCEPTED';

export interface Acceptance {
  outcome: AcceptOutcome;
  linkId: string;
  teacherDisplayName: string;
}

export interface RegistrationRequest {
  email: string;
  displayName: string;
  password: string;
  acceptTerms: boolean;
}

export interface InvitedRegistrationRequest {
  token: string;
  displayName: string;
  password: string;
  acceptTerms: boolean;
}

/** Error normalizado de la API (RFC 9457 con código estable). */
export class ApiError extends Error {
  constructor(
    readonly status: number,
    readonly code: string,
    readonly retryAfterSeconds?: number,
    readonly fieldErrors: { field: string; code: string }[] = [],
  ) {
    super(code);
  }
}

// ------------------------------------------------------------------ planificaciones (D-004, D-007, D-023, D-029)

export type ExerciseKind = 'REPETITIONS' | 'TIME' | 'UNSPECIFIED';
export type PrescriptionCode = 'sets' | 'reps' | 'duration_s' | 'load_kg';
export type Prescription = Partial<Record<PrescriptionCode, number>>;

export interface Exercise { id: string; name: string; kind: ExerciseKind; tutorialUrl: string | null; }
export interface PrescriptionParameter { code: PrescriptionCode; label: string; unit: string; valueType: 'INTEGER' | 'DECIMAL'; min: number; max: number; }

export interface PlannedExerciseInput { exerciseId: string; prescription: Prescription; notes?: string | null; }
export interface SessionInput { label: string; exercises: PlannedExerciseInput[]; }
export interface PlanContentInput {
  name: string;
  description?: string | null;
  startDate: string;
  endDate: string;
  blocks: { name?: string | null; weeks: { sessions: SessionInput[] }[] }[];
}

export interface SnapshotExercise { order: number; exerciseId: string; exerciseName: string; exerciseKind: ExerciseKind; prescription: Prescription; notes: string | null; tutorialUrl?: string | null; }
export interface SnapshotSession { order: number; label: string; exercises: SnapshotExercise[]; }
export interface PlanSnapshot {
  name: string;
  description: string | null;
  startDate: string;
  endDate: string;
  blocks: { order: number; name: string; weeks: { number: number; sessions: SnapshotSession[] }[] }[];
}

export type PlanStatus = 'DRAFT' | 'PUBLISHED' | 'PUBLISHED_WITH_CHANGES';

export interface PlanSummary {
  id: string; linkId: string; studentDisplayName: string; name: string; startDate: string; endDate: string;
  latestVersion: number; publishedVersion: number | null; status: PlanStatus; updatedAt: string;
}
export interface VersionSummary { version: number; name: string; startDate: string; endDate: string; createdAt: string; publishedAt: string | null; }
export interface PlanDetail {
  id: string; linkId: string; studentDisplayName: string; latestVersion: number; publishedVersion: number | null;
  status: PlanStatus; content: PlanSnapshot; versions: VersionSummary[]; warnings: string[];
}
export interface VersionView { version: number; createdAt: string; publishedAt: string | null; content: PlanSnapshot; }
export interface TeacherOverview { activeStudents: number; publishedPlans: number; plansWithDrafts: number; recentPlans: PlanSummary[]; }
export interface StudentPlanSummary { id: string; name: string; description: string | null; startDate: string; endDate: string; teacherDisplayName: string; version: number; }
export interface StudentPlanView { id: string; teacherDisplayName: string; version: number; content: PlanSnapshot; }
// Lugares de entrenamiento e inventario (P0 #4).
export type PlaceKind = 'GYM' | 'CENTER' | 'HOME' | 'OTHER';
export interface EquipmentItem { code: string; name: string; }
export interface EquipmentCategory { code: string; name: string; items: EquipmentItem[]; }
export interface PlaceItem { code: string; name: string; categoryCode: string; retired: boolean; }
export interface PlaceInput { name: string; kind: PlaceKind; equipment: string[]; customEquipment: string[]; }
export interface Place {
  id: string; name: string; kind: PlaceKind; equipment: PlaceItem[]; customEquipment: string[];
  version: number; createdAt: string; updatedAt: string; archivedAt: string | null;
}
/** Vista de solo lectura del profesor: sin versión ni autoría de los cambios. */
export interface TeacherPlace { id: string; name: string; kind: PlaceKind; equipment: PlaceItem[]; customEquipment: string[]; updatedAt: string; }
