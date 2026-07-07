package capabilities

import (
	"context"

	"github.com/modelcontextprotocol/go-sdk/mcp"

	"github.com/spmisha134/agentinsight/agentinsight-mcp/internal/infrastructure/agentinsight"
)

type repositorySummaryInput struct {
	Repository string `json:"repository"`
}

func TokenUsageSummaryTool() Definition {
	return readOnlyDefinition(
		ToolsetAnalytics,
		"get_token_usage_summary",
		"Return compact AgentInsight token usage and estimated cost summary. Costs are estimates from configured AgentInsight pricing.",
		schemaEmptyObject,
		tokenUsageSummaryHandler,
	)
}

func RepositorySummaryTool() Definition {
	return readOnlyDefinition(
		ToolsetAnalytics,
		"get_repository_summary",
		"Return compact AgentInsight activity and estimated cost summary for a repository.",
		schemaRepositorySummary,
		repositorySummaryHandler,
	)
}

func tokenUsageSummaryHandler(client *agentinsight.Client) mcp.ToolHandler {
	return func(ctx context.Context, _ *mcp.CallToolRequest) (*mcp.CallToolResult, error) {
		response, err := client.Analytics.TokenUsageSummary(ctx)
		if err != nil {
			return errorTextResult(err), nil
		}
		return textResult(response, false), nil
	}
}

func repositorySummaryHandler(client *agentinsight.Client) mcp.ToolHandler {
	return func(ctx context.Context, req *mcp.CallToolRequest) (*mcp.CallToolResult, error) {
		var input repositorySummaryInput
		if err := decodeArgs(req, &input); err != nil {
			return errorTextResult(err), nil
		}
		repository, err := required(input.Repository, "repository")
		if err != nil {
			return errorTextResult(err), nil
		}
		response, err := client.Analytics.RepositorySummary(ctx, repository)
		if err != nil {
			return errorTextResult(err), nil
		}
		return textResult(response, false), nil
	}
}
