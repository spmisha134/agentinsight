package config

import (
	"os"
	"strconv"
	"strings"
	"time"
)

const (
	DefaultAPIURL  = "http://localhost:8080"
	DefaultTimeout = 10 * time.Second
)

type Config struct {
	APIURL   string
	Toolsets []string
	ReadOnly bool
	Timeout  time.Duration
	Debug    bool
}

func Default() Config {
	return Config{
		APIURL:   DefaultAPIURL,
		Toolsets: []string{"default"},
		ReadOnly: true,
		Timeout:  DefaultTimeout,
		Debug:    false,
	}
}

func FromEnv() Config {
	cfg := Default()
	if value := strings.TrimSpace(os.Getenv("AGENTINSIGHT_API_URL")); value != "" {
		cfg.APIURL = value
	}
	if value := strings.TrimSpace(os.Getenv("AGENTINSIGHT_MCP_TOOLSETS")); value != "" {
		cfg.Toolsets = ParseToolsets(value)
	}
	if value := strings.TrimSpace(os.Getenv("AGENTINSIGHT_MCP_READ_ONLY")); value != "" {
		if parsed, err := strconv.ParseBool(value); err == nil {
			cfg.ReadOnly = parsed
		}
	}
	if value := strings.TrimSpace(os.Getenv("AGENTINSIGHT_MCP_TIMEOUT")); value != "" {
		if parsed, err := time.ParseDuration(value); err == nil {
			cfg.Timeout = parsed
		}
	}
	if value := strings.TrimSpace(os.Getenv("AGENTINSIGHT_MCP_DEBUG")); value != "" {
		if parsed, err := strconv.ParseBool(value); err == nil {
			cfg.Debug = parsed
		}
	}
	return cfg
}

func ParseToolsets(value string) []string {
	parts := strings.Split(value, ",")
	toolsets := make([]string, 0, len(parts))
	for _, part := range parts {
		trimmed := strings.TrimSpace(part)
		if trimmed != "" {
			toolsets = append(toolsets, trimmed)
		}
	}
	if len(toolsets) == 0 {
		return []string{"default"}
	}
	return toolsets
}
