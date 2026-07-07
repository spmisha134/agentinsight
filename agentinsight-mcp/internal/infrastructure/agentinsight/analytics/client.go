package analytics

import (
	"context"
	"fmt"
	"net/http"
	"net/url"

	"github.com/spmisha134/agentinsight/agentinsight-mcp/internal/platform/httpclient"
)

const (
	pathTokenUsage        = "/api/mcp/analytics/tokens"
	pathRepositorySummary = "/api/mcp/repos/%s/summary"
)

type Client struct {
	transport *httpclient.Client
}

func NewClient(transport *httpclient.Client) *Client {
	return &Client{transport: transport}
}

func (c *Client) TokenUsageSummary(ctx context.Context) (TokenUsageResponse, error) {
	var response TokenUsageResponse
	if err := c.transport.Do(ctx, httpclient.Request{Method: http.MethodGet, Path: pathTokenUsage}, &response); err != nil {
		return TokenUsageResponse{}, err
	}
	return response, nil
}

func (c *Client) RepositorySummary(ctx context.Context, repository string) (RepositorySummaryResponse, error) {
	var response RepositorySummaryResponse
	if err := c.transport.Do(ctx, httpclient.Request{
		Method: http.MethodGet,
		Path:   fmt.Sprintf(pathRepositorySummary, url.PathEscape(repository)),
	}, &response); err != nil {
		return RepositorySummaryResponse{}, err
	}
	return response, nil
}
