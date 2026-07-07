package app

import (
	"context"
	"flag"
	"fmt"
	"io"
	"os"
	"strings"

	"github.com/spmisha134/agentinsight/agentinsight-mcp/internal/capabilities"
	"github.com/spmisha134/agentinsight/agentinsight-mcp/internal/config"
	"github.com/spmisha134/agentinsight/agentinsight-mcp/internal/infrastructure/agentinsight"
	mcptransport "github.com/spmisha134/agentinsight/agentinsight-mcp/internal/mcp/transports"
	"github.com/spmisha134/agentinsight/agentinsight-mcp/internal/platform/privacy"
)

const usageText = "usage: agentinsight-mcp <version|doctor|tools|stdio> [flags]"

type BuildInfo struct {
	Version string
	Commit  string
	Date    string
}

type App struct {
	buildInfo BuildInfo
	stdout    io.Writer
	stderr    io.Writer
	commands  map[string]command
}

type command struct {
	run func(config.Config) error
}

func New(buildInfo BuildInfo) *App {
	app := &App{
		buildInfo: buildInfo,
		stdout:    os.Stdout,
		stderr:    os.Stderr,
	}
	app.commands = map[string]command{
		"version": {run: app.version},
		"doctor":  {run: app.doctor},
		"tools":   {run: app.tools},
		"stdio":   {run: app.stdio},
	}
	return app
}

func (a *App) Run(args []string) error {
	if len(args) == 0 {
		fmt.Fprintln(a.stderr, usageText)
		return nil
	}
	cmd, ok := a.commands[args[0]]
	if !ok {
		return fmt.Errorf("unknown command %q", args[0])
	}
	cfg, err := parseConfig(args[0], args[1:], a.stderr)
	if err != nil {
		return err
	}
	return cmd.run(cfg)
}

func parseConfig(commandName string, args []string, stderr io.Writer) (config.Config, error) {
	cfg := config.FromEnv()
	flags := flag.NewFlagSet(commandName, flag.ContinueOnError)
	flags.SetOutput(stderr)

	apiURL := flags.String("api-url", cfg.APIURL, "AgentInsight API URL")
	toolsetValue := flags.String("toolsets", strings.Join(cfg.Toolsets, ","), "enabled toolsets")
	readOnly := flags.Bool("read-only", cfg.ReadOnly, "enforce read-only mode")
	timeout := flags.Duration("timeout", cfg.Timeout, "AgentInsight API timeout")
	debug := flags.Bool("debug", cfg.Debug, "enable debug output")
	if err := flags.Parse(args); err != nil {
		return cfg, err
	}

	cfg.APIURL = *apiURL
	cfg.Toolsets = config.ParseToolsets(*toolsetValue)
	cfg.ReadOnly = *readOnly
	cfg.Timeout = *timeout
	cfg.Debug = *debug
	return cfg, nil
}

func (a *App) version(config.Config) error {
	_, err := fmt.Fprintf(a.stdout, "agentinsight-mcp %s commit=%s date=%s\n", a.buildInfo.Version, a.buildInfo.Commit, a.buildInfo.Date)
	return err
}

func (a *App) doctor(cfg config.Config) error {
	if err := validateConfig(cfg); err != nil {
		return err
	}
	fmt.Fprintf(a.stdout, "AgentInsight API URL: %s\n", privacy.Redact(cfg.APIURL))
	fmt.Fprintf(a.stdout, "Read-only mode: %t\n", cfg.ReadOnly)

	client, err := agentinsight.NewClient(cfg.APIURL, cfg.Timeout)
	if err != nil {
		return privacy.RedactError(err)
	}
	health, err := client.Health.Get(context.Background())
	if err != nil {
		return privacy.RedactError(fmt.Errorf("AgentInsight API health check failed: %w", err))
	}
	fmt.Fprintf(a.stdout, "MCP health: %s\n", privacy.Redact(health.Status))
	fmt.Fprintf(a.stdout, "AgentInsight API status: %s\n", privacy.Redact(health.APIStatus))
	return nil
}

func (a *App) tools(cfg config.Config) error {
	groups, err := capabilities.EnabledTools(cfg.Toolsets)
	if err != nil {
		return err
	}
	fmt.Fprintf(a.stdout, "Enabled toolsets: %s\n", strings.Join(cfg.Toolsets, ","))
	for _, name := range capabilities.AllToolsets {
		tools, ok := groups[name]
		if !ok {
			continue
		}
		fmt.Fprintf(a.stdout, "\n%s\n", name)
		for _, tool := range tools {
			fmt.Fprintf(a.stdout, "  %s\n", tool)
		}
	}
	return nil
}

func (a *App) stdio(cfg config.Config) error {
	if err := validateConfig(cfg); err != nil {
		return err
	}
	return mcptransport.RunStdio(mcptransport.Config{
		Version: a.buildInfo.Version,
		Config:  cfg,
	})
}

func validateConfig(cfg config.Config) error {
	if !cfg.ReadOnly {
		return fmt.Errorf("read-only mode must remain enabled for v0.1")
	}
	for _, name := range cfg.Toolsets {
		if !capabilities.Valid(name) {
			return fmt.Errorf("invalid toolset %q", name)
		}
	}
	return nil
}
