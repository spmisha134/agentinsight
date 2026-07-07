package capabilities

import (
	"context"

	"github.com/modelcontextprotocol/go-sdk/mcp"

	"github.com/spmisha134/agentinsight/agentinsight-mcp/internal/infrastructure/agentinsight"
)

type recentSessionsInput struct {
	Limit int `json:"limit,omitempty"`
}

type sessionSummaryInput struct {
	SessionID string `json:"sessionId"`
}

type searchSessionsInput struct {
	Query string `json:"query"`
	Limit int    `json:"limit,omitempty"`
}

func RecentSessionsTool() Definition {
	return readOnlyDefinition(
		ToolsetContext,
		"get_recent_sessions",
		"Return compact summaries for recent AgentInsight sessions.",
		schemaRecentSessions,
		recentSessionsHandler,
	)
}

func SessionSummaryTool() Definition {
	return readOnlyDefinition(
		ToolsetContext,
		"get_session_summary",
		"Return a compact, redacted summary for one AgentInsight session.",
		schemaSessionSummary,
		sessionSummaryHandler,
	)
}

func SearchSessionsTool() Definition {
	return readOnlyDefinition(
		ToolsetContext,
		"search_sessions",
		"Search AgentInsight session summaries by session, repository, model, branch, title, or cwd.",
		schemaSearchSessions,
		searchSessionsHandler,
	)
}

func recentSessionsHandler(client *agentinsight.Client) mcp.ToolHandler {
	return func(ctx context.Context, req *mcp.CallToolRequest) (*mcp.CallToolResult, error) {
		var input recentSessionsInput
		if err := decodeArgs(req, &input); err != nil {
			return errorTextResult(err), nil
		}
		response, err := client.Sessions.Recent(ctx, limitOrDefault(input.Limit))
		if err != nil {
			return errorTextResult(err), nil
		}
		return textResult(response, false), nil
	}
}

func sessionSummaryHandler(client *agentinsight.Client) mcp.ToolHandler {
	return func(ctx context.Context, req *mcp.CallToolRequest) (*mcp.CallToolResult, error) {
		var input sessionSummaryInput
		if err := decodeArgs(req, &input); err != nil {
			return errorTextResult(err), nil
		}
		sessionID, err := required(input.SessionID, "sessionId")
		if err != nil {
			return errorTextResult(err), nil
		}
		response, err := client.Sessions.Summary(ctx, sessionID)
		if err != nil {
			return errorTextResult(err), nil
		}
		return textResult(response, false), nil
	}
}

func searchSessionsHandler(client *agentinsight.Client) mcp.ToolHandler {
	return func(ctx context.Context, req *mcp.CallToolRequest) (*mcp.CallToolResult, error) {
		var input searchSessionsInput
		if err := decodeArgs(req, &input); err != nil {
			return errorTextResult(err), nil
		}
		response, err := client.Sessions.Search(ctx, input.Query, limitOrDefault(input.Limit))
		if err != nil {
			return errorTextResult(err), nil
		}
		return textResult(response, false), nil
	}
}
