# AgentInsight MCP

These instructions apply to all files under `agentinsight-mcp/`.

The root `../AGENTS.md` remains authoritative. This file only adds MCP-specific guardrails.

## Source Of Truth

Before changing MCP behavior, read the relevant documented requirement, issue, and acceptance criteria.

Do not implement MCP tools, resources, prompts, transports, backend API calls, flags, or runtime behavior that are not described by documented requirements.

If the MCP contract, backend API contract, tool schema, resource URI, prompt contract, transport behavior, or package ownership is unclear, stop and request clarification.

## References

Operational documentation belongs in:

```text
README.md
docs/architecture.md
```

Use `README.md` for local commands, configuration, toolsets, and client setup.

Use `docs/architecture.md` for package ownership, implementation rules, infrastructure layout, and validation expectations.

## Guardrails

Use Go and `github.com/modelcontextprotocol/go-sdk`.

Keep AgentInsight MCP read-only unless documented requirements explicitly introduce write behavior.

MCP must call the configured `agentinsight-api`; it must not parse provider source files directly unless a documented requirement explicitly requires that behavior.

Never modify:

```text
~/.codex
history.jsonl
sessions/
state_*.sqlite
```

Do not recreate a `pkg/` tree. Shared code for this binary belongs under `internal/platform`.

Do not commit generated binaries such as `agentinsight-mcp/agentinsight-mcp`.
