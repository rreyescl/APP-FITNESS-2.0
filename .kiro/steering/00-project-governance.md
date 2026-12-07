# APP FITNESS 2.0 — PROJECT GOVERNANCE

## 1. PROJECT OVERVIEW

App Fitness 2.0 es una plataforma SaaS comercial de gestión deportiva para profesores independientes y sus alumnos (decisiones D-010, D-011, D-013 en `docs/decisiones-producto.md`).

Nace del análisis de un sistema existente desarrollado con Google Apps Script, Google Sheets, HTML, CSS y JavaScript, almacenado en el directorio `legacy/`. Ese sistema es **solo una versión de muestra y referencia funcional**: Google Apps Script no será utilizado en App Fitness 2.0 (D-009). App Fitness 2.0 no es una migración ni una réplica del sistema existente.

## 2. CURRENT PROJECT PHASE

**CURRENT PHASE: IMPLEMENTATION — INCREMENT 1** (authorized by the developer on 2026-12-06; bounded phase, see §10.1 and §10.3)

Historial de fases:

| Fase | Estado | Cierre |
|---|---|---|
| DISCOVERY AND SYSTEM ANALYSIS | Completada | 2026-12-05, por autorización expresa del desarrollador |
| ARCHITECTURE DESIGN | Completada para el Incremento 1 | 2026-12-06, por autorización expresa del desarrollador. Cumplimiento documental de PR-24 (G3b sigue abierto) |
| IMPLEMENTATION — INCREMENTO 1 | **Vigente** | Autorizada el 2026-12-06. Acotada al Incremento 1 (ver §10.1 y §10.3) |

La fase de arquitectura tiene como objetivo diseñar y comparar alternativas de arquitectura para el producto aprobado, y someterlas a revisión del desarrollador. No incluye implementación.

Kiro must respect the current project phase at all times.

## 3. PHASE POLICY — ARCHITECTURE DESIGN

### 3.1 Actions that remain strictly prohibited

* Do not write application code.
* Do not generate frontend components, backend services or API implementations.
* Do not create prototypes, proofs of concept or executable spikes.
* Do not install dependencies.
* Do not initialize application frameworks, application projects or code repositories.
* Do not create executable database artifacts: SQL/DDL scripts, migrations, seeds or schema files outside `docs/`.
* Do not create infrastructure-as-code, CI/CD pipelines, containers or deployment configuration.
* Do not modify, refactor or replace existing source files.
* Do not automatically fix problems identified in the legacy system.
* Do not execute commands that modify project files (except documentation in `docs/`) or system configuration.
* Do not change the project phase or begin implementation without explicit developer authorization.

These prohibitions remain in force during ARCHITECTURE DESIGN. They can be relaxed only inside a bounded implementation phase for Increment 1, and only after the developer expressly authorizes starting implementation (see §10.1).

### 3.2 Actions that are allowed in this phase

* Read and inspect existing source files and documentation.
* Create and update documentation in `docs/`, including a subdirectory `docs/arquitectura/` for architecture work.
* Design and document architecture alternatives: contexto, componentes, flujos, despliegue, seguridad, pruebas.
* Create diagrams (Mermaid or equivalent text-based) and technical reports.
* Describe conceptual data models, API contracts and schemas **as documentation** (Markdown/Mermaid), always labelled as proposals.
* Compare technologies and services across alternatives, using public information. When external sources are consulted, no project data may be sent to external services (see §5).
* Record architecture decision records (ADR) in `docs/arquitectura/`.
* Update `docs/preguntas-pendientes.md` and `docs/decisiones-producto.md` to keep traceability of product questions and decisions.
* Ask questions when product or business rules are unclear.

Documentation generation is the only permitted form of file creation or modification during this phase, unless and until the developer expressly authorizes a bounded implementation phase under §10.1.

### 3.3 Product documents of the previous phase

The analysis documents of the legacy system (`analisis-backend.md`, `analisis-frontend.md`, `flujos-funcionales.md`, `analisis-seguridad.md`, `analisis-rendimiento.md`) are historical records and must **not be altered**. They may be cited as functional and technical background.

## 4. LEGACY DIRECTORY PROTECTION

The `legacy/` directory contains the original application and reference data.

It must be treated as READ-ONLY.

Never modify, delete, rename, move, overwrite or reformat files inside this directory.

All analysis must be performed without changing the original files.

The legacy implementation is a functional reference and a source of lessons, not a template to copy, and not a technology constraint.

## 5. DATA PRIVACY AND SECURITY

The project may contain information about real students, trainers and training plans.

The following rules are mandatory:

* Never expose personal information in generated documentation.
* Never copy real student names, access codes or personal information into reports.
* Use anonymized examples when describing records.
* Never reproduce credentials, API keys, tokens or passwords.
* Do not include real student spreadsheets in generated test data.
* Identify sensitive information and report its location without reproducing its contents.
* Do not transmit project data to external services without explicit authorization.
* Never add real data (real students, original spreadsheets, credentials) to the product repository. Development and demonstrations use fictitious data only, until the production conditions (G3b) are met and production is expressly authorized.
* The remote repository is exclusively for App Fitness 2.0, its documentation and the files needed for its development. `legacy/` and real data stay out of it.

Security and privacy principles for the product are defined in D-014 and are mandatory inputs of every architecture decision.

## 6. ANALYSIS AND DESIGN REQUIREMENTS

Before proposing an architecture, understand the following areas (completed in the previous phase; consult `docs/` as source):

* Existing application, business functionality and data architecture of the legacy system.
* Product definition, approved decisions D-001 to D-032, MVP scope (`docs/alcance-mvp.md`) and open questions (`docs/preguntas-pendientes.md`).

Design work in this phase must:

* Derive from approved product decisions; never contradict them.
* Distinguish verified facts, assumptions and open questions.
* Never invent missing business rules; raise them as questions.
* Cover the MVP scope (P0) first; keep P1/P2 evolution possible without committing to it.

## 7. DOCUMENTATION STANDARDS

All design documents must be created inside `docs/` (architecture work in `docs/arquitectura/`).

Documentation should be structured, technically accurate and understandable by a developer unfamiliar with the project.

Existing product documents: `definicion-producto.md`, `decisiones-producto.md`, `alcance-mvp.md`, `preguntas-pendientes.md`.

Do not create documents merely for the sake of creating files. Generate them when sufficient evidence is available.

## 8. ARCHITECTURAL DECISIONS

Kiro may now **evaluate and compare** technologies, patterns and services, but must **not make or record final technology or architecture decisions**.

For every area, Kiro must present alternatives to the developer including:

* Description of each alternative.
* Advantages and disadvantages.
* Fit with the approved product decisions and the MVP scope.
* Operational cost and maintenance implications.
* Security, privacy and scalability implications.
* Risks, reversibility and migration cost.
* A recommendation, clearly marked as a recommendation.

A decision becomes definitive only when the developer explicitly approves it. Approved decisions are recorded as ADRs with date, context, decision, alternatives considered and consequences. Until then they remain proposals.

Architectural decisions of principle approved by the developer are recorded in `docs/decisiones-producto.md` (D-031, D-032). They are not ADRs and do not select technologies. Technology selection and ADRs require the developer's express approval.

## 9. WORKING METHODOLOGY

Work incrementally.

For every design task:

1. Identify the product decisions, requirements and open questions that apply.
2. Present alternatives and consequences.
3. Record proposals and, after approval, ADRs.
4. Identify ambiguities and missing information.
5. Document risks and recommendations.
6. Present conclusions for human review.

Do not proceed to implementation based on assumptions.

## 10. PHASE TRANSITION

The architecture design phase can be considered complete **for Increment 1** (criterion approved in D-032, PR-24) when all of the following hold:

* The scope and acceptance criteria of Increment 1 are documented and approved.
* The technologies and the corresponding ADRs are expressly approved by the developer.
* The security and privacy principles of D-014 are translated into concrete controls and verifications for the increment.
* The test plan is approved.
* G3a is verified for development and local demonstration with fictitious data.
* G3b is documented as a prerequisite for production.
* Risks and deferred areas are identified and reviewed.
* The developer expressly authorizes starting implementation.

Gate definitions: **G3a — local development and demonstration:** the ability to develop and demonstrate App Fitness 2.0 locally, with fictitious data, including the privacy, authentication, authorization and isolation controls needed for that environment (to be verified; not satisfied until checked). **G3b — production readiness:** the additional conditions to be met before putting the system into production, including the relevant infrastructure, operations, security, privacy and compliance decisions (open; not satisfied).

Approving this criterion does not authorize coding or change the phase. The developer must expressly authorize closing the architecture phase, the phase change and the start of implementation.

Deferred areas (later work): advanced scalability and performance; production observability and operations; production infrastructure and deployment; CI/CD; advanced administrative security; USR-08 and USR-10; retention and deletion policies; external providers. G3b (conditions for production) is never satisfied implicitly.

### 10.1 Bounded implementation phase (Increment 1)

Only after the developer's express authorization, a bounded implementation phase may start, limited to Increment 1. In that phase:

* Application code, dependencies and the technical files needed to run the product locally are allowed, only for technologies approved in ADRs.
* Production, CI/CD, cloud infrastructure and the contracting of services remain disabled until separately authorized.
* Real data remain prohibited in the repository and in every environment. `legacy/` remains read-only (§4).
* Git operations require express instruction.
* Any further increment or scope change requires a new express authorization.

### 10.2 Exit criterion status (2026-12-06, before the authorization of §10.3; historical)
The phase was then ARCHITECTURE DESIGN. Status of the eight conditions (details in `docs/arquitectura/cierre-arquitectura-incremento-1.md`):
* Acceptance criteria CA-01 to CA-24: proposed, pending developer approval.
* Technologies: ADR-T01 to T11 approved. Detailed selections (JDK distribution, versions, proxy and local CA, template engine, scanners): recommended, not approved.
* D-014 control map and Increment 1 test plan: proposed, pending approval.
* G3a: verified documentally only, with gaps; **not declared satisfied** (no code, no tests executed, container daemon stopped).
* G3b: documented and open.
* Risks: matrix proposed, pending review.
* Express authorization to start implementation: **not granted**.

### 10.3 Authorization of IMPLEMENTATION — INCREMENT 1 (2026-12-06)
The developer expressly authorized closing ARCHITECTURE DESIGN for Increment 1 and changing the phase to **IMPLEMENTATION — INCREMENT 1**. Recorded as D-033 in `docs/decisiones-producto.md`.
* Approved: CA-01 to CA-24, the D-014 control map, the Increment 1 test plan, the technical selections (Temurin 25, Spring Boot 4.2.0, Angular 22.3.x with TypeScript 6.0.x, Caddy, Thymeleaf, gitleaks, npm audit and OSV-Scanner without external queries initially) and the invitation details of ADR-T10 option A. Risk matrix reviewed as baseline; pending and deferred risks stay as such.
* PR-24 is met documentally. **G3a is not verified physically**: it is verified during local implementation and **remains mandatory before Increment 1 is declared finished**. **G3b remains a prerequisite for production.**
* Scope: Increment 1 only (PR-23). No sports features. Fictitious data only. `legacy/` and the five historical analyses stay untouched and outside the product. No new ADR unless indispensable. Git only on express instruction.
* Docker Desktop commercial license acceptance, paid services and any cost require additional authorization. Online/external queries by scanners require additional authorization.
* Production, CI/CD, cloud and external providers remain disabled (§10.1).

**IMPORTANT: Kiro must never autonomously change the project phase or begin implementation beyond the authorization above.**
