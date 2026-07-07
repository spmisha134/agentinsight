package transports

import (
	"context"
	"fmt"
	"os"
	"os/signal"
	"syscall"

	mcpsdk "github.com/modelcontextprotocol/go-sdk/mcp"

	mcpserver "github.com/spmisha134/agentinsight/agentinsight-mcp/internal/mcp"
)

type Config = mcpserver.Config

func RunStdio(cfg Config) error {
	ctx, stop := signal.NotifyContext(context.Background(), os.Interrupt, syscall.SIGTERM)
	defer stop()

	server, err := mcpserver.New(ctx, cfg)
	if err != nil {
		return fmt.Errorf("failed to create MCP server: %w", err)
	}

	errC := make(chan error, 1)
	go func() {
		errC <- server.Run(ctx, &mcpsdk.IOTransport{Reader: os.Stdin, Writer: os.Stdout})
	}()

	_, _ = fmt.Fprintln(os.Stderr, "AgentInsight MCP Server running on stdio")

	select {
	case <-ctx.Done():
		return nil
	case err := <-errC:
		if err != nil {
			return fmt.Errorf("error running stdio MCP server: %w", err)
		}
		return nil
	}
}
