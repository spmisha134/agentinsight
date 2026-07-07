# AgentInsight MCP Privacy

AgentInsight MCP is local-first and read-only in v0.1.

The MCP server talks only to the configured `agentinsight-api` URL. It does not read provider files directly, does not parse raw session logs, and does not provide write, delete, or update tools.

Provider-owned files remain outside MCP write paths:

```text
~/.codex
history.jsonl
sessions/
state_*.sqlite
```

## Redaction

MCP applies best-effort redaction to tool outputs, resource outputs, error messages, and doctor output where secrets may appear.

The redactor targets common high-risk patterns:

```text
API keys
Bearer tokens
password fields
secret fields
access and refresh tokens
URL credentials
sensitive query parameters
long token-like values
```

Redaction is defensive, not perfect. It is intended to reduce accidental exposure in MCP client conversations and logs, not to replace careful backend API design.

## Raw Logs

MCP resources and tools return compact AgentInsight summaries. They must not expose raw provider logs by default, even after redaction.

If future requirements introduce raw-log access, it must be explicit, read-only, opt-in, and separately documented.
