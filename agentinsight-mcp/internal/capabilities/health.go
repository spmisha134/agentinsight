package capabilities

import (
	"context"

	"github.com/modelcontextprotocol/go-sdk/mcp"

	"github.com/spmisha134/agentinsight/agentinsight-mcp/internal/infrastructure/agentinsight"
)

func HealthTool() Definition {
	return readOnlyDefinition(
		ToolsetAlways,
		"agentinsight_health",
		"Check whether AgentInsight MCP and the configured AgentInsight API are ready.",
		schemaEmptyObject,
		healthHandler,
	)
}

func healthHandler(client *agentinsight.Client) mcp.ToolHandler {
	return func(ctx context.Context, _ *mcp.CallToolRequest) (*mcp.CallToolResult, error) {
		health, err := client.Health.Get(ctx)
		if err != nil {
			return errorTextResult(err), nil
		}
		return textResult(health, false), nil
	}
}
