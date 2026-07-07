<div align="center"><pre>
    _                    _   ___           _       _     _      __  __  ____ ____
   / \   __ _  ___ _ __ | |_|_ _|_ __  ___(_) __ _| |__ | |_   |  \/  |/ ___|  _ \
  / _ \ / _` |/ _ \ '_ \| __|| || '_ \/ __| |/ _` | '_ \| __|  | |\/| | |   | |_) |
 / ___ \ (_| |  __/ | | | |_ | || | | \__ \ | (_| | | | | |_   | |  | | |___|  __/
/_/   \_\__, |\___|_| |_|\__|___|_| |_|___/_|\__, |_| |_|\__|  |_|  |_|\____|_|
        |___/                                |___/
          Read-only MCP adapter for local AgentInsight context
</pre></div>

<p align="center"><strong>Context tools · analytics tools · recommendations · stdio transport · local API bridge</strong></p>

<p align="center">
  <img src="https://img.shields.io/badge/Go-1.25-00ADD8?logo=go&logoColor=white" alt="Go 1.25">
  <img src="https://img.shields.io/badge/MCP-go--sdk-111827" alt="MCP Go SDK">
  <img src="https://img.shields.io/badge/transport-stdio-4B5563" alt="stdio transport">
  <img src="https://img.shields.io/badge/mode-read--only-16A34A" alt="Read-only">
</p>

<p align="center">
  <a href="#get-started">Get started</a> ·
  <a href="#toolsets">Toolsets</a> ·
  <a href="#configuration">Configuration</a> ·
  <a href="#architecture">Architecture</a> ·
  <a href="docs/client-config.md">Client config</a> ·
  <a href="docs/tools.md">Tools</a> ·
  <a href="docs/privacy.md">Privacy</a> ·
  <a href="../docs/RUNBOOK.md">Runbook</a>
</p>

---

`agentinsight-mcp` is a local-first, read-only Go adapter over `agentinsight-api`. It exposes selected AgentInsight
context, analytics, and recommendations to MCP-compatible coding clients without reading or modifying provider source
files directly.

## What it does

- **Health checks** - verifies the configured AgentInsight API and MCP bridge status.
- **Context tools** - exposes recent sessions, session summaries, and session search through the backend API.
- **Analytics tools** - exposes token usage and repository summaries through the backend API.
- **Recommendation tools** - exposes task-context recommendations from AgentInsight.
- **Skills toolset** - reserves skill summary access for the configured skills capability.
- **Resources and prompts** - exposes common context URIs and short workflow prompts for MCP clients.
- **stdio transport** - runs as an MCP server for local client integration.
- **Read-only operation** - enforces read-only mode for the current release line.

## Current status

This module contains the CLI, config loading, API client, toolsets, resources, prompts, `doctor` health check,
and a stdio MCP server.

## How it works

```text
MCP-compatible client
        |
        v
agentinsight-mcp stdio
        |
        v
MCP tool handlers
        |
        v
AgentInsight API client
        |
        v
agentinsight-api
        |
        v
AgentInsight-owned SQLite analytics index
```

The MCP server calls the configured API URL only. Provider import, rollout parsing, indexing, cost calculation, and
analytics remain backend responsibilities.

## Get started

Start `agentinsight-api` first. The full stack can be launched from the repository root:

```bash
docker compose up --build -d
```

For native API development:

```bash
cd ../agentinsight-api
set -a
. ../.env
set +a
./gradlew bootRun
```

Then run MCP commands from this directory.

## Commands

```bash
go run ./cmd/agentinsight-mcp version
go run ./cmd/agentinsight-mcp tools
go run ./cmd/agentinsight-mcp doctor --api-url http://localhost:8081
go run ./cmd/agentinsight-mcp stdio --api-url http://localhost:8081
```

Use `doctor` before configuring an MCP client. It validates configuration and calls the backend MCP health endpoint.

## Toolsets

| Toolset | Purpose |
| ------- | ------- |
| `default` | Expands to `context`, `analytics`, and `recommend` |
| `context` | Recent sessions, session summaries, and session search |
| `analytics` | Token usage and repository summaries |
| `recommend` | Task-context recommendations |
| `skills` | Skill run summaries |
| `all` | Enables every available toolset |

List enabled tools:

```bash
go run ./cmd/agentinsight-mcp tools --toolsets default
go run ./cmd/agentinsight-mcp tools --toolsets all
```

## Resources and prompts

Resources:

| URI | Purpose |
| --- | ------- |
| `agentinsight://sessions/recent` | Recent session summaries |
| `agentinsight://sessions/{sessionId}` | Summary for one session |
| `agentinsight://repos/{repo}/summary` | Repository activity and estimated cost summary |
| `agentinsight://tokens/summary` | Token usage and estimated cost summary |

Prompts:

| Prompt | Purpose |
| ------ | ------- |
| `analyze_latest_run` | Review the latest session with compact AgentInsight context |
| `prepare_next_task` | Gather grounded context before starting a task |
| `optimize_prompt` | Tighten a draft prompt using AgentInsight context |

## Environment

```text
AGENTINSIGHT_API_URL=http://localhost:8081
AGENTINSIGHT_MCP_TOOLSETS=default
AGENTINSIGHT_MCP_READ_ONLY=true
AGENTINSIGHT_MCP_TIMEOUT=10s
AGENTINSIGHT_MCP_DEBUG=false
```

Flags override environment variables.

| Variable | Purpose | Default |
| -------- | ------- | ------- |
| `AGENTINSIGHT_API_URL` | Base URL for `agentinsight-api` | `http://localhost:8080` |
| `AGENTINSIGHT_MCP_TOOLSETS` | Comma-separated enabled toolsets | `default` |
| `AGENTINSIGHT_MCP_READ_ONLY` | Enforce read-only mode | `true` |
| `AGENTINSIGHT_MCP_TIMEOUT` | API request timeout | `10s` |
| `AGENTINSIGHT_MCP_DEBUG` | Enable debug-oriented runtime behavior | `false` |

The repository Docker setup commonly exposes the API on `http://localhost:8081`; pass `--api-url` or set
`AGENTINSIGHT_API_URL` when using that port.

## MCP client configuration

Example stdio command:

```json
{
  "command": "go",
  "args": [
    "run",
    "./cmd/agentinsight-mcp",
    "stdio",
    "--api-url",
    "http://localhost:8081"
  ],
  "env": {
    "AGENTINSIGHT_MCP_TOOLSETS": "default",
    "AGENTINSIGHT_MCP_READ_ONLY": "true"
  }
}
```

Run it from the `agentinsight-mcp` directory, or replace the relative command with a built binary path.

## Architecture

```text
cmd/agentinsight-mcp     CLI entrypoint
internal/app            command parsing and orchestration
internal/config         environment and flag configuration
internal/mcp            server registration and stdio transport
internal/capabilities   toolsets, tool definitions, schemas, handlers, result shaping
internal/infrastructure AgentInsight API client and DTOs
internal/platform       HTTP and error helpers
docs/architecture.md    package ownership and implementation rules
```

See [docs/architecture.md](docs/architecture.md) for package ownership, MCP rules, infrastructure layout, and validation
expectations.

Client setup is documented in [docs/client-config.md](docs/client-config.md).

Tool, resource, and prompt reference is documented in [docs/tools.md](docs/tools.md).

Slice implementation progress is tracked in [docs/slice-progress.md](docs/slice-progress.md).

Privacy behavior is documented in [docs/privacy.md](docs/privacy.md).

## Development

```bash
go test ./...
GOCACHE=/private/tmp/agentinsight-go-cache go test ./...
go build ./cmd/agentinsight-mcp
bash e2e/smoke.sh
go run ./cmd/agentinsight-mcp tools --toolsets all
```

Build a local binary:

```bash
go build -o /tmp/agentinsight-mcp ./cmd/agentinsight-mcp
```

Do not commit generated binaries.

## Safety model

- AgentInsight MCP is read-only for the current release line.
- Provider-owned files such as `~/.codex`, `history.jsonl`, `sessions/`, and `state_*.sqlite` are never modified.
- MCP calls go through `agentinsight-api`; MCP does not import or parse provider files directly.
- Backend API failures are surfaced as CLI or MCP errors rather than hidden.
- Tool and resource outputs are best-effort redacted for common secrets before they are returned.
- Redaction is defensive, not a guarantee of complete secret detection.
- Outputs should remain deterministic JSON text results traceable to AgentInsight data.
