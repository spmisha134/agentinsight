<div align="center"><pre>
    _                    _   ___           _       _     _      _    ____ ___
   / \   __ _  ___ _ __ | |_|_ _|_ __  ___(_) __ _| |__ | |_   / \  |  _ \_ _|
  / _ \ / _` |/ _ \ '_ \| __|| || '_ \/ __| |/ _` | '_ \| __| / _ \ | |_) | |
 / ___ \ (_| |  __/ | | | |_ | || | | \__ \ | (_| | | | | |_ / ___ \|  __/| |
/_/   \_\__, |\___|_| |_|\__|___|_| |_|___/_|\__, |_| |_|\__/_/   \_\_|  |___|
        |___/                                |___/
              Spring Boot API for local Codex analytics
</pre></div>

<p align="center"><strong>Provider import · rollout parsing · local SQLite index · analytics APIs · cost estimation</strong></p>

<p align="center">
  <img src="https://img.shields.io/badge/Spring%20Boot-4.0.0-6DB33F?logo=springboot&logoColor=white" alt="Spring Boot 4.0.0">
  <img src="https://img.shields.io/badge/Java-21-orange?logo=openjdk&logoColor=white" alt="Java 21">
  <img src="https://img.shields.io/badge/Gradle-9.5.1-02303A?logo=gradle&logoColor=white" alt="Gradle 9.5.1">
  <img src="https://img.shields.io/badge/SQLite-local%20index-003B57?logo=sqlite&logoColor=white" alt="SQLite">
  <img src="https://img.shields.io/badge/Flyway-migrations-CC0200?logo=flyway&logoColor=white" alt="Flyway">
  <img src="https://img.shields.io/badge/Docker-ready-2496ED?logo=docker&logoColor=white" alt="Docker">
</p>

<p align="center">
  <a href="#get-started">Get started</a> ·
  <a href="#api-surface">API surface</a> ·
  <a href="#configuration">Configuration</a> ·
  <a href="#architecture">Architecture</a> ·
  <a href="../docs/RUNBOOK.md">Runbook</a>
</p>

---

`agentinsight-api` is the Spring Boot backend for AgentInsight. It reads local Codex provider data, imports normalized
session and rollout records, stores AgentInsight-owned state in SQLite, and exposes the analytics contract consumed by
the React UI.

The API is local-first by design: provider-owned files are source material only, and writes are limited to the configured
AgentInsight data path.

## What it does

- **Provider setup** - discovers, validates, and activates local provider roots.
- **Session import** - reads Codex `state_*.sqlite` and `sessions/**/*.jsonl` as read-only sources.
- **Rollout parsing** - streams JSONL event files and tolerates corrupt or unknown events where specs require it.
- **Cost estimation** - calculates cost from token events using configurable pricing.
- **Analytics services** - provides dashboard, context, cache, tool, command, replay, optimization, and repository data.
- **Insight workflows** - powers token waste reports, task context recommendations, context recommendations, and prompt optimization.
- **MCP support** - exposes read-only context and analytics endpoints consumed by `agentinsight-mcp`.
- **Persistence** - manages AgentInsight-owned SQLite tables through Flyway migrations.

## How it works

```text
Codex source path
  state_*.sqlite
  sessions/**/*.jsonl
        |
        v
Provider and source adapters
        |
        v
Import/parser services
        |
        v
AgentInsight SQLite database
        |
        v
Feature services
        |
        v
Thin REST controllers under /api/**
```

## Get started

From the repository root, the full stack is usually run through Docker Compose:

```bash
docker compose up --build -d
```

For API-only local development:

```bash
cd agentinsight-api
set -a
. ../.env
set +a
./gradlew bootRun
```

The service listens on `SERVER_PORT`, defaulting to `8081`.

Health check:

```bash
curl http://localhost:8081/api/health
```

## Configuration

Runtime settings are loaded through Spring configuration and environment variables.

| Variable | Purpose | Default |
| -------- | ------- | ------- |
| `SERVER_PORT` | HTTP port for the API | `8081` |
| `AGENTINSIGHT_CODEX_HOME` | Read-only Codex source directory | required |
| `AGENTINSIGHT_DATA_PATH` | AgentInsight-owned data directory | required |
| `AGENTINSIGHT_DB_PATH` | AgentInsight SQLite database path | required |
| `AGENTINSIGHT_CONTEXT_RECOMMENDATION_MAX_DEPTH` | Scanner depth for context recommendations | `14` |
| `AGENTINSIGHT_CONTEXT_RECOMMENDATION_MAX_FILES` | Scanner file limit for context recommendations | `10000` |

Important resource files:

| File | Purpose |
| ---- | ------- |
| `src/main/resources/application.yml` | Spring application and AgentInsight configuration |
| `src/main/resources/pricing.yml` | Configurable model pricing used by cost services |
| `src/main/resources/db/migration/` | Flyway migrations for AgentInsight-owned tables |
| `src/main/resources/context-recommendations/profiles/` | Scanner profiles for common, JVM, Spring, and Node projects |

## API surface

| Endpoint group | Purpose |
| -------------- | ------- |
| `/api/health` | Runtime health |
| `/api/providers` | Provider registry, discovery, validation, and activation |
| `/api/dashboard` | Dashboard summary |
| `/api/sessions` | Session list data |
| `/api/repositories` | Repository summaries |
| `/api/models` | Model summaries |
| `/api/live-usage-monitoring` | Active and recent usage signals |
| `/api/context-memory-analytics` | Context usage analytics |
| `/api/cache-performance` | Cache behavior and impact analytics |
| `/api/tool-call-analytics` | Tool call analytics |
| `/api/command-analytics` | Command analytics |
| `/api/agent-session-replay` | Replay summaries, timelines, and warnings |
| `/api/usage-optimization` | Optimization summaries and warnings |
| `/api/context-recommendations` | Recommendation views derived from local patterns |
| `/api/task-context-analyzer` | Task analysis, recommendations, feedback, and reindexing |
| `/api/prompt-optimization` | Prompt generation, review, comparison, and saved history |
| `/api/token-waste` | Waste overview, session reports, instruction analysis, and markdown export |
| `/api/mcp` | Read-only MCP bridge endpoints for health, sessions, analytics, repositories, and context recommendations |

## Architecture

The backend follows the repository's Clean Architecture rules.

```text
api/          Controllers and request/response records
service/      Business logic and analytics calculations
repository/   AgentInsight-owned persistence access
source/       Provider/source integration, including SQLite reads
model/        Feature-owned read models and domain records
config/       Spring configuration and application wiring
```

Controllers should remain thin: request mapping, validation, delegation, and response return. Business logic belongs in
services. Persistence logic belongs in repositories or source adapters.

## Development commands

```bash
./gradlew test
./gradlew build
./gradlew bootRun
```

Docker image build:

```bash
docker build -t agentinsight-backend .
```

## Testing expectations

Backend changes should include focused unit tests and integration tests when persistence, filesystem access, provider
import, or API behavior changes.

Minimum coverage by feature:

- happy path
- invalid input
- missing data
- duplicate data
- corrupted data

Tests must use temporary directories or fixtures. They must not read from or write to a real `~/.codex`.

## Safety rules

- Never modify `~/.codex`, `history.jsonl`, `sessions/`, or `state_*.sqlite`.
- Open provider-owned SQLite databases in read-only mode.
- Continue imports past corrupt files when requirements call for it.
- Ignore unknown provider events safely and traceably.
- Keep pricing configurable; do not hardcode model prices in business logic.
- Keep analytics deterministic and traceable to imported source data.
