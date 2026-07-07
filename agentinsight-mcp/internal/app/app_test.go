package app

import (
	"bytes"
	"strings"
	"testing"
)

func TestVersionCommand(t *testing.T) {
	app := New(BuildInfo{Version: "v1", Commit: "c1", Date: "d1"})
	var stdout bytes.Buffer
	app.stdout = &stdout

	if err := app.Run([]string{"version"}); err != nil {
		t.Fatal(err)
	}

	if got := stdout.String(); !strings.Contains(got, "agentinsight-mcp v1 commit=c1 date=d1") {
		t.Fatalf("version output = %q", got)
	}
}

func TestToolsCommandUsesConfiguredToolsets(t *testing.T) {
	app := New(BuildInfo{Version: "test"})
	var stdout bytes.Buffer
	app.stdout = &stdout

	if err := app.Run([]string{"tools", "--toolsets", "analytics"}); err != nil {
		t.Fatal(err)
	}

	output := stdout.String()
	if !strings.Contains(output, "get_token_usage_summary") {
		t.Fatalf("tools output = %q", output)
	}
	if strings.Contains(output, "get_recent_sessions") {
		t.Fatalf("context tools should not be listed for analytics-only config: %q", output)
	}
}

func TestToolsCommandExpandsAllToolsets(t *testing.T) {
	app := New(BuildInfo{Version: "test"})
	var stdout bytes.Buffer
	app.stdout = &stdout

	if err := app.Run([]string{"tools", "--toolsets", "all"}); err != nil {
		t.Fatal(err)
	}

	output := stdout.String()
	for _, expected := range []string{
		"get_recent_sessions",
		"get_session_summary",
		"search_sessions",
		"get_token_usage_summary",
		"get_repository_summary",
		"recommend_context_for_task",
		"get_skill_run_summary",
	} {
		if !strings.Contains(output, expected) {
			t.Fatalf("%s should be listed for all toolsets: %q", expected, output)
		}
	}
}

func TestDoctorCommandRedactsAPIURL(t *testing.T) {
	app := New(BuildInfo{Version: "test"})
	var stdout bytes.Buffer
	app.stdout = &stdout

	if err := app.Run([]string{"doctor", "--api-url", "http://user:secret-password@example .test"}); err == nil {
		t.Fatal("expected invalid URL error")
	}

	output := stdout.String()
	if strings.Contains(output, "secret-password") || strings.Contains(output, "user:") {
		t.Fatalf("doctor output leaked API URL credentials: %q", output)
	}
	if !strings.Contains(output, "[REDACTED]") {
		t.Fatalf("doctor output was not redacted: %q", output)
	}
}
