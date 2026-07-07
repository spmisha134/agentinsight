<div align="center"><pre>
     _                    _   ___           _       _     _
    / \   __ _  ___ _ __ | |_|_ _|_ __  ___(_) __ _| |__ | |_
   / _ \ / _` |/ _ \ '_ \| __|| || '_ \/ __| |/ _` | '_ \| __|
  / ___ \ (_| |  __/ | | | |_ | || | | \__ \ | (_| | | | | |_
 /_/   \_\__, |\___|_| |_|\__|___|_| |_|___/_|\__, |_| |_|\__|
         |___/                                 |___/
          Local-first observability for OpenAI Codex usage
</pre></div>

<p align="center"><strong>Sessions · rollouts · token usage · costs · search · repositories · models · skills</strong></p>

<p align="center">
  <a href="https://github.com/spmisha134/agentinsight/actions/workflows/build.yml"><img src="https://github.com/spmisha134/agentinsight/actions/workflows/build.yml/badge.svg" alt="Build"></a>
  <img src="https://img.shields.io/badge/Spring%20Boot-4.0.0-6DB33F?logo=springboot&logoColor=white" alt="Spring Boot 4.0.0">
  <img src="https://img.shields.io/badge/Java-21-orange?logo=openjdk&logoColor=white" alt="Java 21">
  <img src="https://img.shields.io/badge/Gradle-9.5.1-02303A?logo=gradle&logoColor=white" alt="Gradle 9.5.1">
  <img src="https://img.shields.io/badge/React-TypeScript-61DAFB?logo=react&logoColor=111827" alt="React TypeScript">
  <img src="https://img.shields.io/badge/Vite-frontend-646CFF?logo=vite&logoColor=white" alt="Vite">
  <img src="https://img.shields.io/badge/SQLite-local%20index-003B57?logo=sqlite&logoColor=white" alt="SQLite">
  <img src="https://img.shields.io/badge/Docker%20Compose-ready-2496ED?logo=docker&logoColor=white" alt="Docker Compose">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-Apache%202.0-blue.svg" alt="License: Apache 2.0"></a>
</p>

<p align="center">
  <a href="#get-started">Get started</a> ·
  <a href="#what-it-does">Features</a> ·
  <a href="#how-it-works">Architecture</a> ·
  <a href="#configuration">Configuration</a> ·
  <a href="CONTRIBUTING.md">Contributing</a> ·
  <a href="docs/RUNBOOK.md">Runbook</a>
</p>

---

AgentInsight turns local Codex session data into a private analytics workspace. It discovers sessions, parses rollout
events, estimates cost from token usage, indexes prompts and responses for search, and surfaces dashboard, repository,
model, and skills analytics without uploading your provider files.

## Project status

AgentInsight is in active alpha development. It is intended for local-only usage, private experimentation, and iterative
validation against real Codex usage data. APIs, database tables, and analytics views may still change before a stable
release.

<p align="center">
  <img src="assets/images/dashboard.png" alt="AgentInsight dashboard preview" width="900">
</p>

## What it does

- **Session discovery** - reads local Codex state and session files from configured provider paths.
- **Rollout parsing** - streams `sessions/**/*.jsonl` events without loading large files fully into memory.
- **Cost estimation** - calculates usage from rollout token events with configurable pricing.
- **Search** - indexes prompts, responses, repositories, and models with results linked back to sessions.
- **Dashboard analytics** - summarizes sessions, costs, tokens, cache behavior, and activity over time.
- **Repository analytics** - groups usage and behavior by local project.
- **Model analytics** - compares model usage, cost, and token patterns.
- **Skills analytics** - surfaces usage patterns for coding-agent skills and workflows.
- **Task and prompt insights** - includes token waste analysis, task context recommendations, and prompt optimization.
- **Local-first operation** - reads provider data as source material and stores the AgentInsight index locally.

## Preview

<p align="center">
  <img src="assets/images/context-memory.png" width="45%" alt="Context Memory" />
  <img src="assets/images/session-replay.png" width="45%" alt="Session Replay" />
</p>
<p align="center">
  <img src="assets/images/cache-performance.png" width="45%" alt="Cache Performance" />
  <img src="assets/images/tool-analytics.png" width="45%" alt="Tool Analytics" />
</p>
<p align="center">
  <img src="assets/images/usage-optimization.png" width="45%" alt="Usage Optimization" />
  <img src="assets/images/repository-analytics.png" width="45%" alt="Repository Analytics" />
</p>
<p align="center">
  <img src="assets/images/settings.png" width="45%" alt="Settings" />
</p>

## How it works

```text
Local Codex home
  state_*.sqlite
  sessions/**/*.jsonl
        |
        v
AgentInsight API
  provider adapters -> rollout parser -> local SQLite index -> analytics services
        |
        +--> AgentInsight UI
        |     dashboard -> sessions -> search -> repositories -> costs -> models -> skills -> insights
        |
        +--> AgentInsight MCP
              read-only local context tools for MCP-compatible coding clients
```

AgentInsight treats Codex data as read-only input. Provider-owned files such as `history.jsonl`, `sessions/`, and
`state_*.sqlite` are never modified. Application-owned data is written only to the configured AgentInsight data path.

## Get started

The fastest way to run the full stack is Docker Compose:

```bash
docker compose up --build -d
```

Then open:

| Service | URL |
| ------- | --- |
| UI | <http://localhost:5173> |
| API | <http://localhost:8081> |
| Health check | <http://localhost:8081/api/health> |
| MCP health check | <http://localhost:8081/api/mcp/health> |

Stop the stack with:

```bash
docker compose down
```

For native development, troubleshooting, and AI-assisted implementation workflows, see the
[AgentInsight runbook](docs/RUNBOOK.md).

## Configuration

Runtime configuration lives in a root `.env` file. It is intentionally ignored by Git.

```text
AGENTINSIGHT_CODEX_HOME=/path/to/.codex
AGENTINSIGHT_DATA_PATH=/path/to/.agentinsight
AGENTINSIGHT_DB_PATH=/path/to/.agentinsight/agentinsight.db
AGENTINSIGHT_API_PORT=8081
AGENTINSIGHT_UI_PORT=5173
SERVER_PORT=8081
```

For Docker Compose, `AGENTINSIGHT_CODEX_HOME` is mounted read-only at `/codex` and AgentInsight data is stored in the
`agentinsight-data` volume.

## Native development

Backend:

```bash
cd agentinsight-api
set -a
. ../.env
set +a
./gradlew bootRun
```

Frontend:

```bash
cd agentinsight-ui
npm install
npm run dev
```

MCP CLI:

```bash
cd agentinsight-mcp
go run ./cmd/agentinsight-mcp version
go run ./cmd/agentinsight-mcp tools
go run ./cmd/agentinsight-mcp doctor --api-url http://localhost:8081
```

MCP client setup, including Claude Desktop stdio configuration, is documented in
[agentinsight-mcp/docs/client-config.md](agentinsight-mcp/docs/client-config.md).

Validation commands:

```bash
npm run build
npm run test
cd agentinsight-mcp && go test ./...
```

## Project layout

```text
agentinsight-api/  Spring Boot API, parsing, persistence, analytics services
agentinsight-ui/   React/Vite analytics UI
agentinsight-mcp/  Go MCP adapter for local AgentInsight context
docs/              Local runbooks and operational notes
assets/images/     README screenshots
.github/           Issue, pull request, and release templates
```

## Development model

AgentInsight uses requirement-driven development. New behavior should start from a documented requirement or issue, and
pull requests should explain the requirements implemented, acceptance criteria satisfied, and tests added. See
[CONTRIBUTING.md](CONTRIBUTING.md) for the workflow.

## Key modules

| Area | Description |
| ---- | ----------- |
| Dashboard | Session, cost, token, cache, and activity summaries |
| Sessions | Session explorer and rollout transcript replay |
| Search | Prompt, response, repository, and model search linked to sessions |
| Costs | Configurable cost estimation from token events |
| Repositories | Usage and activity by local project |
| Models | Token, cache, and cost patterns by model |
| Skills | Analytics for coding-agent skill usage |
| Token Waste Advisor | Evidence-backed waste reports and prompt-only analysis |
| Task Context Analyzer | Repository-scoped context recommendations for new tasks |
| Prompt Optimization | Focused prompt generation, review, comparison, and local save workflows |
| MCP Adapter | Read-only local AgentInsight context exposed to MCP-compatible clients |

## Cost accuracy

Cost calculations originate from rollout token events. The preferred source is `token_count`, including input tokens,
cached input tokens, and output tokens. Pricing is configurable in:

```text
agentinsight-api/src/main/resources/pricing.yml
```

Pricing must not be hardcoded into business logic.

## Documentation

| Topic | Link |
| ----- | ---- |
| Runbook | [docs/RUNBOOK.md](docs/RUNBOOK.md) |
| Contributing | [CONTRIBUTING.md](CONTRIBUTING.md) |
| Changelog | [CHANGELOG.md](CHANGELOG.md) |
| Security | [SECURITY.md](SECURITY.md) |
| License | [LICENSE](LICENSE) |
| Root agent instructions | [AGENTS.md](AGENTS.md) |
| API agent instructions | [agentinsight-api/AGENTS.md](agentinsight-api/AGENTS.md) |
| UI agent instructions | [agentinsight-ui/AGENTS.md](agentinsight-ui/AGENTS.md) |
| MCP README | [agentinsight-mcp/README.md](agentinsight-mcp/README.md) |
| MCP agent instructions | [agentinsight-mcp/AGENTS.md](agentinsight-mcp/AGENTS.md) |
| MCP architecture | [agentinsight-mcp/docs/architecture.md](agentinsight-mcp/docs/architecture.md) |
| MCP client config | [agentinsight-mcp/docs/client-config.md](agentinsight-mcp/docs/client-config.md) |
| MCP tools | [agentinsight-mcp/docs/tools.md](agentinsight-mcp/docs/tools.md) |
| MCP privacy | [agentinsight-mcp/docs/privacy.md](agentinsight-mcp/docs/privacy.md) |
| Docker Compose | [docker-compose.yml](docker-compose.yml) |

## Releases

Releases are created from version tags by the GitHub Actions release workflow. The first public release is `v0.1.0`;
release notes are tracked in [CHANGELOG.md](CHANGELOG.md).

## Privacy model

AgentInsight is designed for local analysis of local coding-agent data:

- Provider files are read-only.
- Imports continue past corrupt files and unknown events.
- Metrics are reproducible from imported source data.
- No random sampling or hidden calculations are used for analytics.
- Search and analytics results remain traceable to sessions.
