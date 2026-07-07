# AgentInsight MCP v0.1.0 Release Notes Draft

## Summary

This release introduces the Go-based AgentInsight MCP adapter for exposing local AgentInsight context to MCP-compatible coding clients.

## Highlights

* Go CLI with `version`, `tools`, `doctor`, and `stdio` commands.
* stdio MCP server using `github.com/modelcontextprotocol/go-sdk`.
* Read-only default mode for v0.1.
* Context, analytics, and recommendation toolsets.
* MCP resources for recent sessions, session summaries, repository summaries, and token summaries.
* Workflow prompts for latest-run analysis, next-task preparation, and prompt optimization.
* Best-effort redaction for common secrets in tool/resource output and errors.
* CI coverage for MCP tests, build, and CLI smoke validation.

## Validation

From `agentinsight-mcp/`:

```bash
go test ./...
go build -o /tmp/agentinsight-mcp ./cmd/agentinsight-mcp
bash e2e/smoke.sh
```

## Notes

AgentInsight MCP talks only to the configured `agentinsight-api` URL. It does not read provider files directly and does not expose raw provider logs by default.
