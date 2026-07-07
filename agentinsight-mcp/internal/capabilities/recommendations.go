package capabilities

import (
	"context"

	"github.com/modelcontextprotocol/go-sdk/mcp"

	"github.com/spmisha134/agentinsight/agentinsight-mcp/internal/infrastructure/agentinsight"
	recommendationsapi "github.com/spmisha134/agentinsight/agentinsight-mcp/internal/infrastructure/agentinsight/recommendations"
)

type recommendContextInput struct {
	RepositoryID       string `json:"repositoryId,omitempty"`
	Task               string `json:"task"`
	MaxFiles           int    `json:"maxFiles,omitempty"`
	MaxEstimatedTokens int    `json:"maxEstimatedTokens,omitempty"`
	IncludeTests       *bool  `json:"includeTests,omitempty"`
	IncludeDocs        *bool  `json:"includeDocs,omitempty"`
	IncludePrompt      *bool  `json:"includePrompt,omitempty"`
}

func RecommendContextTool() Definition {
	return readOnlyDefinition(
		ToolsetRecommend,
		"recommend_context_for_task",
		"Recommend grounded AgentInsight context for the next coding-agent task without calling external LLMs.",
		schemaRecommendContext,
		recommendContextHandler,
	)
}

func recommendContextHandler(client *agentinsight.Client) mcp.ToolHandler {
	return func(ctx context.Context, req *mcp.CallToolRequest) (*mcp.CallToolResult, error) {
		var input recommendContextInput
		if err := decodeArgs(req, &input); err != nil {
			return errorTextResult(err), nil
		}
		task, err := required(input.Task, "task")
		if err != nil {
			return errorTextResult(err), nil
		}
		response, err := client.Recommendations.Context(ctx, recommendationsapi.ContextRequest{
			RepositoryID: input.RepositoryID,
			Task:         task,
			Options: recommendationsapi.Options{
				MaxFiles:           input.MaxFiles,
				MaxEstimatedTokens: input.MaxEstimatedTokens,
				IncludeTests:       input.IncludeTests,
				IncludeDocs:        input.IncludeDocs,
				IncludePrompt:      input.IncludePrompt,
			},
		})
		if err != nil {
			return errorTextResult(err), nil
		}
		return textResult(response, false), nil
	}
}
