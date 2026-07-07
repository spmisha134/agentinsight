package mcp

import (
	"context"
	"encoding/json"
	"fmt"
	"net/url"
	"strings"

	sdk "github.com/modelcontextprotocol/go-sdk/mcp"

	"github.com/spmisha134/agentinsight/agentinsight-mcp/internal/platform/privacy"
)

const resourceMIMEJSON = "application/json"

func registerResources(server *sdk.Server, deps Dependencies) {
	server.AddResource(&sdk.Resource{
		URI:         "agentinsight://sessions/recent",
		Name:        "recent_sessions",
		Title:       "Recent Sessions",
		Description: "Compact summaries for recent AgentInsight sessions.",
		MIMEType:    resourceMIMEJSON,
	}, recentSessionsResource(deps))

	server.AddResourceTemplate(&sdk.ResourceTemplate{
		URITemplate: "agentinsight://sessions/{sessionId}",
		Name:        "session_summary",
		Title:       "Session Summary",
		Description: "Compact AgentInsight summary for one session.",
		MIMEType:    resourceMIMEJSON,
	}, sessionSummaryResource(deps))

	server.AddResourceTemplate(&sdk.ResourceTemplate{
		URITemplate: "agentinsight://repos/{repo}/summary",
		Name:        "repository_summary",
		Title:       "Repository Summary",
		Description: "Compact AgentInsight repository activity and estimated cost summary.",
		MIMEType:    resourceMIMEJSON,
	}, repositorySummaryResource(deps))

	server.AddResource(&sdk.Resource{
		URI:         "agentinsight://tokens/summary",
		Name:        "token_summary",
		Title:       "Token Summary",
		Description: "Compact AgentInsight token usage and estimated cost summary.",
		MIMEType:    resourceMIMEJSON,
	}, tokenSummaryResource(deps))
}

func recentSessionsResource(deps Dependencies) sdk.ResourceHandler {
	return func(ctx context.Context, req *sdk.ReadResourceRequest) (*sdk.ReadResourceResult, error) {
		response, err := deps.APIClient.Sessions.Recent(ctx, 10)
		if err != nil {
			return nil, privacy.RedactError(err)
		}
		return jsonResource(req.Params.URI, response)
	}
}

func sessionSummaryResource(deps Dependencies) sdk.ResourceHandler {
	return func(ctx context.Context, req *sdk.ReadResourceRequest) (*sdk.ReadResourceResult, error) {
		sessionID, err := resourceSegment(req.Params.URI, "sessions")
		if err != nil {
			return nil, privacy.RedactError(err)
		}
		response, err := deps.APIClient.Sessions.Summary(ctx, sessionID)
		if err != nil {
			return nil, privacy.RedactError(err)
		}
		return jsonResource(req.Params.URI, response)
	}
}

func repositorySummaryResource(deps Dependencies) sdk.ResourceHandler {
	return func(ctx context.Context, req *sdk.ReadResourceRequest) (*sdk.ReadResourceResult, error) {
		repository, err := repoResourceSegment(req.Params.URI)
		if err != nil {
			return nil, privacy.RedactError(err)
		}
		response, err := deps.APIClient.Analytics.RepositorySummary(ctx, repository)
		if err != nil {
			return nil, privacy.RedactError(err)
		}
		return jsonResource(req.Params.URI, response)
	}
}

func tokenSummaryResource(deps Dependencies) sdk.ResourceHandler {
	return func(ctx context.Context, req *sdk.ReadResourceRequest) (*sdk.ReadResourceResult, error) {
		response, err := deps.APIClient.Analytics.TokenUsageSummary(ctx)
		if err != nil {
			return nil, privacy.RedactError(err)
		}
		return jsonResource(req.Params.URI, response)
	}
}

func jsonResource(uri string, value any) (*sdk.ReadResourceResult, error) {
	data, err := json.Marshal(value)
	if err != nil {
		return nil, err
	}
	return &sdk.ReadResourceResult{
		Contents: []*sdk.ResourceContents{{
			URI:      privacy.Redact(uri),
			MIMEType: resourceMIMEJSON,
			Text:     privacy.Redact(string(data)),
		}},
	}, nil
}

func resourceSegment(rawURI string, expectedHost string) (string, error) {
	parsed, err := url.Parse(rawURI)
	if err != nil {
		return "", fmt.Errorf("invalid resource uri: %w", err)
	}
	if parsed.Scheme != "agentinsight" || parsed.Host != expectedHost {
		return "", fmt.Errorf("unsupported resource uri %q", rawURI)
	}
	value := strings.Trim(parsed.EscapedPath(), "/")
	if value == "" || strings.Contains(value, "/") {
		return "", fmt.Errorf("invalid resource uri %q", rawURI)
	}
	decoded, err := url.PathUnescape(value)
	if err != nil {
		return "", fmt.Errorf("invalid resource uri segment: %w", err)
	}
	return decoded, nil
}

func repoResourceSegment(rawURI string) (string, error) {
	parsed, err := url.Parse(rawURI)
	if err != nil {
		return "", fmt.Errorf("invalid resource uri: %w", err)
	}
	if parsed.Scheme != "agentinsight" || parsed.Host != "repos" {
		return "", fmt.Errorf("unsupported resource uri %q", rawURI)
	}
	path := strings.Trim(parsed.EscapedPath(), "/")
	if !strings.HasSuffix(path, "/summary") {
		return "", fmt.Errorf("invalid repository summary uri %q", rawURI)
	}
	encodedRepo := strings.TrimSuffix(path, "/summary")
	encodedRepo = strings.TrimSuffix(encodedRepo, "/")
	if encodedRepo == "" || strings.Contains(encodedRepo, "/") {
		return "", fmt.Errorf("invalid repository summary uri %q", rawURI)
	}
	repository, err := url.PathUnescape(encodedRepo)
	if err != nil {
		return "", fmt.Errorf("invalid repository uri segment: %w", err)
	}
	return repository, nil
}
