# AgentInsight Implementation Guardrails

To prevent architectural drift and ensure a stable codebase, adhere to these strict guardrails during implementation.

## Architectural Integrity
- **No Unrelated Changes**: Do not modify files or features that are not directly related to the specification being implemented.
- **No Global Refactoring**: Do not perform repository-wide refactoring.
- **Stable Identifiers**: Do not rename:
    - Packages or modules
    - Public APIs or contract paths
    - Database tables or columns
    - UI component names or shared CSS classes
- **Exception**: Only rename if the specification explicitly mandates it as a task.

## Leverage Existing Assets
Before implementing a new utility or service, check for existing implementations in:
- `agentinsight-api/.../service/` (Analytics, Cost, etc.)
- `agentinsight-api/.../importpipeline/` (Parsers, Rollout logic)
- `agentinsight-ui/src/components/ui/` (Shared UI primitives)
- `agentinsight-ui/src/hooks/` (Shared hooks)

**Rule**: Prefer extending an existing component or service over creating a parallel implementation.

## Scoped Implementation
- Keep all new logic within the relevant feature package (e.g., `com.agentinsight.newfeature` or `src/features/new-feature`).
- Avoid adding dependencies between unrelated features.
- Preserve backward compatibility for existing data and APIs.

## Verification Protocol
- **Empirical Proof**: Every Acceptance Criterion must be manually or automatically verified.
- **Automated Tests**: A change is not complete without corresponding tests in the relevant `test/` directory.
- **Build Safety**: Always run `./gradlew test` (backend) and `npm run build` (frontend) before declaring a task finished.
