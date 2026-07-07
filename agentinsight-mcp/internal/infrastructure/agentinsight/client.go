package agentinsight

import (
	"net/http"
	"time"

	"github.com/spmisha134/agentinsight/agentinsight-mcp/internal/infrastructure/agentinsight/analytics"
	"github.com/spmisha134/agentinsight/agentinsight-mcp/internal/infrastructure/agentinsight/health"
	"github.com/spmisha134/agentinsight/agentinsight-mcp/internal/infrastructure/agentinsight/recommendations"
	"github.com/spmisha134/agentinsight/agentinsight-mcp/internal/infrastructure/agentinsight/sessions"
	"github.com/spmisha134/agentinsight/agentinsight-mcp/internal/platform/httpclient"
)

type Client struct {
	Analytics       *analytics.Client
	Health          *health.Client
	Recommendations *recommendations.Client
	Sessions        *sessions.Client
}

func NewClient(baseURL string, timeout time.Duration) (*Client, error) {
	return NewClientWithHTTPClient(baseURL, &http.Client{Timeout: timeout})
}

func NewClientWithHTTPClient(baseURL string, httpClient *http.Client) (*Client, error) {
	trimmed, err := normalizeBaseURL(baseURL)
	if err != nil {
		return nil, err
	}
	if httpClient == nil {
		return nil, ErrHTTPClientRequired
	}
	transport := httpclient.NewClient(trimmed, httpClient)
	return &Client{
		Analytics:       analytics.NewClient(transport),
		Health:          health.NewClient(transport),
		Recommendations: recommendations.NewClient(transport),
		Sessions:        sessions.NewClient(transport),
	}, nil
}
