package mcp

import (
	"context"

	sdk "github.com/modelcontextprotocol/go-sdk/mcp"
)

func registerPrompts(server *sdk.Server) {
	for _, definition := range promptDefinitions() {
		prompt := definition.prompt
		text := definition.text
		server.AddPrompt(&prompt, staticPrompt(text))
	}
}

type promptDefinition struct {
	prompt sdk.Prompt
	text   string
}

func promptDefinitions() []promptDefinition {
	return []promptDefinition{
		{
			prompt: sdk.Prompt{
				Name:        "analyze_latest_run",
				Title:       "Analyze Latest Run",
				Description: "Review the latest AgentInsight session using compact read-only context.",
			},
			text: "Use agentinsight://sessions/recent or get_recent_sessions to find the latest run. Then call get_session_summary for the relevant session and summarize outcome, warnings, token usage signals, and follow-up risks. Do not request raw logs.",
		},
		{
			prompt: sdk.Prompt{
				Name:        "prepare_next_task",
				Title:       "Prepare Next Task",
				Description: "Gather grounded AgentInsight context before starting a new coding task.",
				Arguments: []*sdk.PromptArgument{{
					Name:        "task",
					Description: "The next task to prepare for.",
					Required:    true,
				}},
			},
			text: "Use recommend_context_for_task with the provided task. Use get_recent_sessions or search_sessions only for supporting context. Produce a compact implementation brief with relevant sessions, files or areas, risks, and a suggested starting prompt.",
		},
		{
			prompt: sdk.Prompt{
				Name:        "optimize_prompt",
				Title:       "Optimize Prompt",
				Description: "Use AgentInsight context to tighten a task prompt before execution.",
				Arguments: []*sdk.PromptArgument{{
					Name:        "prompt",
					Description: "The prompt draft to optimize.",
					Required:    true,
				}},
			},
			text: "Use recommend_context_for_task and token summary context to improve the provided prompt. Keep the result specific, grounded in available AgentInsight context, and avoid adding unverified requirements.",
		},
	}
}

func staticPrompt(text string) sdk.PromptHandler {
	return func(context.Context, *sdk.GetPromptRequest) (*sdk.GetPromptResult, error) {
		return &sdk.GetPromptResult{
			Messages: []*sdk.PromptMessage{{
				Role:    sdk.Role("user"),
				Content: &sdk.TextContent{Text: text},
			}},
		}, nil
	}
}
