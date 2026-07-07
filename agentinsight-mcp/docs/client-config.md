# AgentInsight MCP Client Configuration

AgentInsight MCP runs over stdio and talks only to the configured `agentinsight-api` URL.

Start the AgentInsight API first. In the repository Docker Compose setup, the API is usually available at:

```text
http://localhost:8081
```

Validate the MCP adapter before adding it to a client:

```bash
cd agentinsight-mcp
go run ./cmd/agentinsight-mcp doctor --api-url http://localhost:8081
go run ./cmd/agentinsight-mcp tools --toolsets default
```

## Claude Desktop

Build a local binary:

```bash
cd agentinsight-mcp
go build -o /tmp/agentinsight-mcp ./cmd/agentinsight-mcp
```

Example Claude Desktop MCP server entry:

```json
{
  "mcpServers": {
    "agentinsight": {
      "command": "/tmp/agentinsight-mcp",
      "args": [
        "stdio",
        "--api-url",
        "http://localhost:8081"
      ],
      "env": {
        "AGENTINSIGHT_MCP_TOOLSETS": "default",
        "AGENTINSIGHT_MCP_READ_ONLY": "true",
        "AGENTINSIGHT_MCP_TIMEOUT": "10s"
      }
    }
  }
}
```

Use `AGENTINSIGHT_MCP_TOOLSETS=all` only when the client should see every available AgentInsight toolset.

## Toolsets

Default is intentionally small:

```text
context
analytics
recommend
```

Available values:

```text
default
context
analytics
recommend
skills
all
```

AgentInsight MCP rejects write mode in v0.1. Keep `AGENTINSIGHT_MCP_READ_ONLY=true`.
