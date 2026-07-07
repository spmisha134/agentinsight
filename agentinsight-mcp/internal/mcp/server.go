package mcp

import (
	"context"
	"fmt"
	"log/slog"
	"os"

	"github.com/modelcontextprotocol/go-sdk/mcp"

	"github.com/spmisha134/agentinsight/agentinsight-mcp/internal/capabilities"
	"github.com/spmisha134/agentinsight/agentinsight-mcp/internal/config"
	"github.com/spmisha134/agentinsight/agentinsight-mcp/internal/infrastructure/agentinsight"
)

type Config struct {
	Version   string
	Config    config.Config
	APIClient *agentinsight.Client
}

type Dependencies struct {
	APIClient *agentinsight.Client
}

func New(ctx context.Context, cfg Config) (*mcp.Server, error) {
	if !cfg.Config.ReadOnly {
		return nil, fmt.Errorf("read-only mode must remain enabled for v0.1")
	}
	apiClient := cfg.APIClient
	if apiClient == nil {
		var err error
		apiClient, err = agentinsight.NewClient(cfg.Config.APIURL, cfg.Config.Timeout)
		if err != nil {
			return nil, err
		}
	}

	server := mcp.NewServer(&mcp.Implementation{
		Name:    "agentinsight-mcp",
		Title:   "AgentInsight MCP Server",
		Version: cfg.Version,
	}, &mcp.ServerOptions{
		Instructions: "AgentInsight MCP exposes read-only local AgentInsight analytics and context through compact tools.",
		Logger:       slog.New(slog.NewTextHandler(os.Stderr, &slog.HandlerOptions{})),
	})

	registry := NewToolRegistry()
	enabledTools, err := capabilities.EnabledTools(cfg.Config.Toolsets)
	if err != nil {
		return nil, err
	}
	for _, definition := range capabilities.All() {
		definition := definition
		if definition.AlwaysEnabled() || enabledTools[definition.Toolset] != nil {
			registerDefinition(registry, definition)
		}
	}
	deps := Dependencies{APIClient: apiClient}
	registry.RegisterAll(ctx, server, deps)
	registerResources(server, deps)
	registerPrompts(server)
	return server, nil
}

func registerDefinition(registry *ToolRegistry, definition capabilities.Definition) {
	registry.Register(ToolDefinition{
		Tool: definition.Tool,
		Handler: func(deps Dependencies) mcp.ToolHandler {
			return definition.Handler(deps.APIClient)
		},
	})
}
