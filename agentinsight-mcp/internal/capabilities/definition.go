package capabilities

import (
	"github.com/google/jsonschema-go/jsonschema"
	"github.com/modelcontextprotocol/go-sdk/mcp"

	"github.com/spmisha134/agentinsight/agentinsight-mcp/internal/infrastructure/agentinsight"
)

const (
	ToolsetAlways    = ""
	ToolsetContext   = NameContext
	ToolsetAnalytics = NameAnalytics
	ToolsetRecommend = NameRecommend
)

var (
	schemaEmptyObject    = objectSchema(nil, nil)
	schemaRecentSessions = objectSchema(map[string]*jsonschema.Schema{
		"limit": integerSchema(min(1), max(50)),
	}, nil)
	schemaSessionSummary = objectSchema(map[string]*jsonschema.Schema{
		"sessionId": stringSchema(),
	}, []string{"sessionId"})
	schemaSearchSessions = objectSchema(map[string]*jsonschema.Schema{
		"query": stringSchema(),
		"limit": integerSchema(min(1), max(50)),
	}, []string{"query"})
	schemaRepositorySummary = objectSchema(map[string]*jsonschema.Schema{
		"repository": stringSchema(),
	}, []string{"repository"})
	schemaRecommendContext = objectSchema(map[string]*jsonschema.Schema{
		"repositoryId":       stringSchema(),
		"task":               stringSchema(),
		"maxFiles":           integerSchema(min(1), max(50)),
		"maxEstimatedTokens": integerSchema(min(1), nil),
		"includeTests":       booleanSchema(),
		"includeDocs":        booleanSchema(),
		"includePrompt":      booleanSchema(),
	}, []string{"task"})
)

type Definition struct {
	Toolset string
	Tool    mcp.Tool
	Handler func(*agentinsight.Client) mcp.ToolHandler
}

func All() []Definition {
	return []Definition{
		HealthTool(),
		RecentSessionsTool(),
		SessionSummaryTool(),
		SearchSessionsTool(),
		TokenUsageSummaryTool(),
		RepositorySummaryTool(),
		RecommendContextTool(),
	}
}

func (d Definition) AlwaysEnabled() bool {
	return d.Toolset == ToolsetAlways
}

func readOnlyDefinition(toolset string, name string, description string, inputSchema *jsonschema.Schema, handler func(*agentinsight.Client) mcp.ToolHandler) Definition {
	return Definition{
		Toolset: toolset,
		Tool: mcp.Tool{
			Name:        name,
			Description: description,
			Annotations: &mcp.ToolAnnotations{
				ReadOnlyHint: true,
			},
			InputSchema: inputSchema,
		},
		Handler: handler,
	}
}

func objectSchema(properties map[string]*jsonschema.Schema, required []string) *jsonschema.Schema {
	if properties == nil {
		properties = map[string]*jsonschema.Schema{}
	}
	return &jsonschema.Schema{
		Type:       "object",
		Properties: properties,
		Required:   required,
	}
}

func stringSchema() *jsonschema.Schema {
	return &jsonschema.Schema{Type: "string"}
}

func booleanSchema() *jsonschema.Schema {
	return &jsonschema.Schema{Type: "boolean"}
}

func integerSchema(minimum *float64, maximum *float64) *jsonschema.Schema {
	return &jsonschema.Schema{
		Type:    "integer",
		Minimum: minimum,
		Maximum: maximum,
	}
}

func min(value float64) *float64 {
	return &value
}

func max(value float64) *float64 {
	return &value
}
