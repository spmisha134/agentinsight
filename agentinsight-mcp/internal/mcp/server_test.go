package mcp

import (
	"context"
	"io"
	"net/http"
	"net/url"
	"strings"
	"testing"

	"github.com/modelcontextprotocol/go-sdk/mcp"

	"github.com/spmisha134/agentinsight/agentinsight-mcp/internal/config"
	"github.com/spmisha134/agentinsight/agentinsight-mcp/internal/infrastructure/agentinsight"
)

func TestServerExposesHealthTool(t *testing.T) {
	apiClient, err := agentinsight.NewClientWithHTTPClient("http://agentinsight.test", &http.Client{
		Transport: roundTripFunc(func(r *http.Request) (*http.Response, error) {
			switch r.URL.Path {
			case "/api/mcp/health":
				return jsonResponse(`{"status":"ok","readOnly":true,"apiStatus":"UP","checks":{"database":"OK","auth":"Bearer abcdefghijklmnopqrstuvwxyz0123456789"},"defaultToolsets":["context","analytics","recommend"]}`), nil
			case "/api/mcp/sessions/recent":
				return jsonResponse(`{"sessions":[{"sessionId":"s1","title":"MCP implementation","repository":"repo-a","cwd":"/work/repo-a","branch":"main","model":"gpt-5","createdAtMs":1,"updatedAtMs":2,"tokensUsed":1000,"estimatedCost":0.12}]}`), nil
			case "/api/mcp/sessions/s1":
				return jsonResponse(`{"session":{"sessionId":"s1","title":"MCP implementation","repository":"repo-a","cwd":"/work/repo-a","branch":"main","model":"gpt-5","createdAtMs":1,"updatedAtMs":2,"tokensUsed":1000,"estimatedCost":0.12},"dataCompleteness":"complete","totalEvents":12,"eventTypes":["session_meta","token_count"],"warnings":[],"evidence":{"source":"mcp-test","apiKey":"sk-abcdefghijklmnopqrstuvwxyz123456"}}`), nil
			case "/api/mcp/analytics/tokens":
				return jsonResponse(`{"totalSessions":1,"totalTokens":1000,"estimatedCost":0.12,"cacheSavings":0.01,"models":[{"model":"gpt-5","sessions":1,"tokens":1000,"estimatedCost":0.12}]}`), nil
			case "/api/mcp/repos/repo-a/summary":
				return jsonResponse(`{"repository":"repo-a","sessions":1,"tokens":1000,"estimatedCost":0.12,"dataCompleteness":"complete","warnings":[]}`), nil
			case "/api/mcp/context/recommend":
				if r.Method != http.MethodPost {
					t.Fatalf("recommend method = %s", r.Method)
				}
				return jsonResponse(`{"recommendationId":"rec_1","repositoryId":"repo-a","task":"Build MCP analytics tools","taskType":"feature","confidence":0.91,"extractedKeywords":["mcp","analytics"],"recommendedFiles":[{"path":"agentinsight-mcp/internal/capabilities/analytics.go","role":"source","reason":"analytics tool implementation","confidence":0.9,"estimatedTokens":800,"historicalSupportCount":2,"required":true}],"warnings":[],"suggestedPrompt":"Implement analytics tools with password=hunter2.","generatedAt":"2026-07-06T00:00:00Z"}`), nil
			default:
				return &http.Response{
					StatusCode: http.StatusNotFound,
					Header:     make(http.Header),
					Body:       io.NopCloser(strings.NewReader(`not found`)),
				}, nil
			}
		}),
	})
	if err != nil {
		t.Fatal(err)
	}

	server, err := New(context.Background(), Config{
		Version:   "test",
		Config:    config.Default(),
		APIClient: apiClient,
	})
	if err != nil {
		t.Fatal(err)
	}

	ctx := context.Background()
	clientSession, err := connect(ctx, server)
	if err != nil {
		t.Fatal(err)
	}
	defer clientSession.Close()

	tools, err := clientSession.ListTools(ctx, nil)
	if err != nil {
		t.Fatal(err)
	}
	if len(tools.Tools) != 7 {
		t.Fatalf("tool count = %d", len(tools.Tools))
	}
	byName := map[string]*mcp.Tool{}
	for _, tool := range tools.Tools {
		byName[tool.Name] = tool
	}
	healthTool, ok := byName["agentinsight_health"]
	if !ok {
		t.Fatal("agentinsight_health tool is missing")
	}
	for _, name := range []string{"get_recent_sessions", "get_session_summary", "search_sessions"} {
		if _, ok := byName[name]; !ok {
			t.Fatalf("%s tool is missing", name)
		}
	}
	for _, name := range []string{"get_token_usage_summary", "get_repository_summary", "recommend_context_for_task"} {
		if _, ok := byName[name]; !ok {
			t.Fatalf("%s tool is missing", name)
		}
	}
	if healthTool.Annotations == nil || !healthTool.Annotations.ReadOnlyHint {
		t.Fatal("health tool must be explicitly marked read-only")
	}

	result, err := clientSession.CallTool(ctx, &mcp.CallToolParams{Name: "agentinsight_health"})
	if err != nil {
		t.Fatal(err)
	}
	if result.IsError {
		t.Fatalf("unexpected tool error: %#v", result.Content)
	}
	if len(result.Content) != 1 {
		t.Fatalf("content count = %d", len(result.Content))
	}
	text, ok := result.Content[0].(*mcp.TextContent)
	if !ok {
		t.Fatalf("content type = %T", result.Content[0])
	}
	if !strings.Contains(text.Text, `"status":"ok"`) {
		t.Fatalf("health text = %s", text.Text)
	}
	assertNoLeak(t, text.Text, "abcdefghijklmnopqrstuvwxyz0123456789")

	recent, err := clientSession.CallTool(ctx, &mcp.CallToolParams{Name: "get_recent_sessions"})
	if err != nil {
		t.Fatal(err)
	}
	if recent.IsError {
		t.Fatalf("unexpected recent sessions tool error: %#v", recent.Content)
	}
	recentText, ok := recent.Content[0].(*mcp.TextContent)
	if !ok {
		t.Fatalf("recent content type = %T", recent.Content[0])
	}
	if !strings.Contains(recentText.Text, `"sessionId":"s1"`) {
		t.Fatalf("recent sessions text = %s", recentText.Text)
	}

	tokenUsage, err := clientSession.CallTool(ctx, &mcp.CallToolParams{Name: "get_token_usage_summary"})
	if err != nil {
		t.Fatal(err)
	}
	if tokenUsage.IsError {
		t.Fatalf("unexpected token usage tool error: %#v", tokenUsage.Content)
	}
	tokenText, ok := tokenUsage.Content[0].(*mcp.TextContent)
	if !ok {
		t.Fatalf("token content type = %T", tokenUsage.Content[0])
	}
	if !strings.Contains(tokenText.Text, `"totalTokens":1000`) {
		t.Fatalf("token usage text = %s", tokenText.Text)
	}

	recommend, err := clientSession.CallTool(ctx, &mcp.CallToolParams{
		Name:      "recommend_context_for_task",
		Arguments: map[string]any{"repositoryId": "repo-a", "task": "Build MCP analytics tools"},
	})
	if err != nil {
		t.Fatal(err)
	}
	if recommend.IsError {
		t.Fatalf("unexpected recommend tool error: %#v", recommend.Content)
	}
	recommendText, ok := recommend.Content[0].(*mcp.TextContent)
	if !ok {
		t.Fatalf("recommend content type = %T", recommend.Content[0])
	}
	if !strings.Contains(recommendText.Text, `"recommendationId":"rec_1"`) {
		t.Fatalf("recommend text = %s", recommendText.Text)
	}
	assertNoLeak(t, recommendText.Text, "hunter2")

	resources, err := clientSession.ListResources(ctx, nil)
	if err != nil {
		t.Fatal(err)
	}
	resourceNames := map[string]bool{}
	for _, resource := range resources.Resources {
		resourceNames[resource.Name] = true
	}
	for _, name := range []string{"recent_sessions", "token_summary"} {
		if !resourceNames[name] {
			t.Fatalf("%s resource is missing", name)
		}
	}

	templates, err := clientSession.ListResourceTemplates(ctx, nil)
	if err != nil {
		t.Fatal(err)
	}
	templateNames := map[string]bool{}
	for _, template := range templates.ResourceTemplates {
		templateNames[template.Name] = true
	}
	for _, name := range []string{"session_summary", "repository_summary"} {
		if !templateNames[name] {
			t.Fatalf("%s resource template is missing", name)
		}
	}

	recentResource, err := clientSession.ReadResource(ctx, &mcp.ReadResourceParams{URI: "agentinsight://sessions/recent"})
	if err != nil {
		t.Fatal(err)
	}
	assertResourceContains(t, recentResource, `"sessionId":"s1"`)

	sessionResource, err := clientSession.ReadResource(ctx, &mcp.ReadResourceParams{URI: "agentinsight://sessions/s1"})
	if err != nil {
		t.Fatal(err)
	}
	assertResourceContains(t, sessionResource, `"totalEvents":12`)
	assertNoLeak(t, sessionResource.Contents[0].Text, "sk-abcdefghijklmnopqrstuvwxyz123456")

	repoResource, err := clientSession.ReadResource(ctx, &mcp.ReadResourceParams{URI: "agentinsight://repos/" + url.PathEscape("repo-a") + "/summary"})
	if err != nil {
		t.Fatal(err)
	}
	assertResourceContains(t, repoResource, `"repository":"repo-a"`)

	tokenResource, err := clientSession.ReadResource(ctx, &mcp.ReadResourceParams{URI: "agentinsight://tokens/summary"})
	if err != nil {
		t.Fatal(err)
	}
	assertResourceContains(t, tokenResource, `"totalTokens":1000`)

	prompts, err := clientSession.ListPrompts(ctx, nil)
	if err != nil {
		t.Fatal(err)
	}
	promptNames := map[string]bool{}
	for _, prompt := range prompts.Prompts {
		promptNames[prompt.Name] = true
	}
	for _, name := range []string{"analyze_latest_run", "prepare_next_task", "optimize_prompt"} {
		if !promptNames[name] {
			t.Fatalf("%s prompt is missing", name)
		}
	}

	promptChecks := map[string]string{
		"analyze_latest_run": "get_session_summary",
		"prepare_next_task":  "recommend_context_for_task",
		"optimize_prompt":    "recommend_context_for_task",
	}
	for name, expected := range promptChecks {
		prompt, err := clientSession.GetPrompt(ctx, &mcp.GetPromptParams{Name: name, Arguments: map[string]string{
			"task":   "Build MCP support for AgentInsight",
			"prompt": "Build MCP support for AgentInsight",
		}})
		if err != nil {
			t.Fatal(err)
		}
		if len(prompt.Messages) != 1 {
			t.Fatalf("%s prompt message count = %d", name, len(prompt.Messages))
		}
		promptText, ok := prompt.Messages[0].Content.(*mcp.TextContent)
		if !ok {
			t.Fatalf("%s prompt content type = %T", name, prompt.Messages[0].Content)
		}
		if !strings.Contains(promptText.Text, expected) {
			t.Fatalf("%s prompt text = %s", name, promptText.Text)
		}
	}
}

func TestServerRejectsWritableMode(t *testing.T) {
	cfg := config.Default()
	cfg.ReadOnly = false

	if _, err := New(context.Background(), Config{Version: "test", Config: cfg}); err == nil {
		t.Fatal("expected read-only validation error")
	}
}

func connect(ctx context.Context, server *mcp.Server) (*mcp.ClientSession, error) {
	serverTransport, clientTransport := mcp.NewInMemoryTransports()
	if _, err := server.Connect(ctx, serverTransport, nil); err != nil {
		return nil, err
	}
	client := mcp.NewClient(&mcp.Implementation{Name: "test-client", Version: "test"}, nil)
	return client.Connect(ctx, clientTransport, nil)
}

type roundTripFunc func(*http.Request) (*http.Response, error)

func (fn roundTripFunc) RoundTrip(request *http.Request) (*http.Response, error) {
	return fn(request)
}

func jsonResponse(body string) *http.Response {
	return &http.Response{
		StatusCode: http.StatusOK,
		Header:     make(http.Header),
		Body:       io.NopCloser(strings.NewReader(body)),
	}
}

func assertResourceContains(t *testing.T, result *mcp.ReadResourceResult, expected string) {
	t.Helper()
	if len(result.Contents) != 1 {
		t.Fatalf("resource content count = %d", len(result.Contents))
	}
	if result.Contents[0].MIMEType != "application/json" {
		t.Fatalf("resource MIME type = %s", result.Contents[0].MIMEType)
	}
	if !strings.Contains(result.Contents[0].Text, expected) {
		t.Fatalf("resource text = %s", result.Contents[0].Text)
	}
}

func assertNoLeak(t *testing.T, output string, secret string) {
	t.Helper()
	if strings.Contains(output, secret) {
		t.Fatalf("output leaked %q: %s", secret, output)
	}
	if !strings.Contains(output, "[REDACTED]") {
		t.Fatalf("output did not include redaction marker: %s", output)
	}
}
