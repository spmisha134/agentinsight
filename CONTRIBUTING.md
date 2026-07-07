# Contributing to AgentInsight

AgentInsight uses requirement-driven development. Before changing behavior, read the relevant documented requirement and acceptance criteria, then keep the implementation scoped to that requirement.

## Development setup

Run the full stack:

```bash
docker compose up --build -d
```

Run the backend:

```bash
cd agentinsight-api
set -a
. ../.env
set +a
./gradlew bootRun
```

Run the frontend:

```bash
cd agentinsight-ui
npm install
npm run dev
```

## Validation

Before opening a pull request, run:

```bash
npm run build
npm run test
```

For focused package work:

```bash
cd agentinsight-api && ./gradlew test
cd agentinsight-ui && npm run build
```

## Pull requests

Every pull request should include:

- the requirement or issue being implemented
- requirements satisfied
- acceptance criteria validated
- tests added or updated
- documentation changes, if applicable

Keep controllers thin, keep business logic in services, and keep persistence or provider-source access in repositories/source adapters.

## Data safety

AgentInsight must never modify provider-owned files:

- `~/.codex`
- `history.jsonl`
- `sessions/`
- `state_*.sqlite`

Use fixtures or temporary directories in tests.
