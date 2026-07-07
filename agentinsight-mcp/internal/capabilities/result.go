package capabilities

import (
	"encoding/json"
	"fmt"
	"strings"

	"github.com/modelcontextprotocol/go-sdk/mcp"

	"github.com/spmisha134/agentinsight/agentinsight-mcp/internal/platform/privacy"
)

const defaultLimit = 10

type errorResult struct {
	Error string `json:"error"`
}

func decodeArgs(req *mcp.CallToolRequest, target any) error {
	if req == nil || req.Params == nil || len(req.Params.Arguments) == 0 {
		return nil
	}
	if err := json.Unmarshal(req.Params.Arguments, target); err != nil {
		return fmt.Errorf("invalid arguments: %w", err)
	}
	return nil
}

func required(value string, field string) (string, error) {
	trimmed := strings.TrimSpace(value)
	if trimmed == "" {
		return "", fmt.Errorf("%s is required", field)
	}
	return trimmed, nil
}

func limitOrDefault(value int) int {
	if value <= 0 {
		return defaultLimit
	}
	return value
}

func errorTextResult(err error) *mcp.CallToolResult {
	return textResult(errorResult{Error: privacy.Redact(err.Error())}, true)
}

func errorMessageResult(message string) *mcp.CallToolResult {
	return textResult(errorResult{Error: privacy.Redact(message)}, true)
}

func textResult(value any, isError bool) *mcp.CallToolResult {
	data, err := json.Marshal(value)
	if err != nil {
		return &mcp.CallToolResult{
			Content: []mcp.Content{
				&mcp.TextContent{Text: fmt.Sprintf(`{"error":"%s"}`, err.Error())},
			},
			IsError: true,
		}
	}
	return &mcp.CallToolResult{
		Content: []mcp.Content{
			&mcp.TextContent{Text: privacy.Redact(string(data))},
		},
		IsError: isError,
	}
}
