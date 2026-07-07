package mcp

import (
	"context"

	"github.com/modelcontextprotocol/go-sdk/mcp"
)

type ToolDefinition struct {
	Tool    mcp.Tool
	Handler func(Dependencies) mcp.ToolHandler
}

type ToolRegistry struct {
	tools []ToolDefinition
}

func NewToolRegistry() *ToolRegistry {
	return &ToolRegistry{}
}

func (r *ToolRegistry) Register(tool ToolDefinition) {
	r.tools = append(r.tools, tool)
}

func (r *ToolRegistry) RegisterAll(_ context.Context, server *mcp.Server, deps Dependencies) {
	for _, definition := range r.tools {
		tool := definition.Tool
		server.AddTool(&tool, definition.Handler(deps))
	}
}

func (r *ToolRegistry) Tools() []ToolDefinition {
	copied := make([]ToolDefinition, len(r.tools))
	copy(copied, r.tools)
	return copied
}
