---
name: agentinsight-feature-implementer
description: Specialized skill for executing the end-to-end implementation of AgentInsight specifications. Triggers on requests like "Implement specs/XXX", "Implement Slice X of...", or "Complete remaining ACs for...". It enforces Spec Driven Development and preserves architectural integrity.
---

# AgentInsight Feature Implementation Workflow

Follow this procedure to implement specifications while minimizing architectural drift.

## 1. Discovery & Research
- Read `GEMINI.md` and the authoritative `AGENTS.md` (root and subprojects).
- Locate and read the target specification (e.g., `../application-build-resources/AgentInsight/specs/XXX`).
- Map all requirements, acceptance criteria (AC), and tasks.
- **Stop and clarify** if the specification or requirements are ambiguous.

## 2. Implementation Guardrails
Before making changes, read the detailed [Implementation Guardrails](references/guardrails.md).
- **No Refactoring**: Do not perform repository-wide refactoring or rename stable APIs/tables/packages.
- **Reuse & Extend**: Reuse existing AgentInsight services, parsers, and UI patterns. Prefer extending over duplication.
- **Surgical Changes**: Keep changes strictly scoped to the feature. Do not modify unrelated modules.

## 3. Development Cycle
- Implement strictly according to the specification's tasks.
- Preserve backward compatibility.
- Add unit and integration tests for every new behavior.

## 4. Validation & Definition of Done
A feature is only done when:
- Every Acceptance Criterion from the specification is verified.
- `./gradlew test` (Backend) and `npm run build` (Frontend) pass.
- Documentation (including `README.md` if applicable) is updated.

## 5. Implementation Report
Upon completion, you MUST generate a final implementation report.
Use the `scripts/generate_report.cjs` tool or follow its format to summarize:
- **Requirements**: Which requirements were fulfilled.
- **Changes**: List of files modified/created.
- **Verification**: Tests added and ACs satisfied.
- **Gaps**: Any remaining work or deviation from the spec.
