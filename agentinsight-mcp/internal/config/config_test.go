package config

import (
	"testing"
	"time"
)

func TestDefault(t *testing.T) {
	cfg := Default()

	if cfg.APIURL != "http://localhost:8080" {
		t.Fatalf("APIURL = %q", cfg.APIURL)
	}
	if len(cfg.Toolsets) != 1 || cfg.Toolsets[0] != "default" {
		t.Fatalf("Toolsets = %#v", cfg.Toolsets)
	}
	if !cfg.ReadOnly {
		t.Fatal("ReadOnly should default to true")
	}
	if cfg.Timeout != 10*time.Second {
		t.Fatalf("Timeout = %s", cfg.Timeout)
	}
	if cfg.Debug {
		t.Fatal("Debug should default to false")
	}
}

func TestFromEnv(t *testing.T) {
	t.Setenv("AGENTINSIGHT_API_URL", "http://localhost:8081")
	t.Setenv("AGENTINSIGHT_MCP_TOOLSETS", "context,analytics")
	t.Setenv("AGENTINSIGHT_MCP_READ_ONLY", "false")
	t.Setenv("AGENTINSIGHT_MCP_TIMEOUT", "3s")
	t.Setenv("AGENTINSIGHT_MCP_DEBUG", "true")

	cfg := FromEnv()

	if cfg.APIURL != "http://localhost:8081" {
		t.Fatalf("APIURL = %q", cfg.APIURL)
	}
	if len(cfg.Toolsets) != 2 || cfg.Toolsets[0] != "context" || cfg.Toolsets[1] != "analytics" {
		t.Fatalf("Toolsets = %#v", cfg.Toolsets)
	}
	if cfg.ReadOnly {
		t.Fatal("ReadOnly env override was not applied")
	}
	if cfg.Timeout != 3*time.Second {
		t.Fatalf("Timeout = %s", cfg.Timeout)
	}
	if !cfg.Debug {
		t.Fatal("Debug env override was not applied")
	}
}
