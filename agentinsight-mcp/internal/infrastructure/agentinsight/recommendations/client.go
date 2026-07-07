package recommendations

import (
	"context"
	"net/http"

	"github.com/spmisha134/agentinsight/agentinsight-mcp/internal/platform/httpclient"
)

const pathContext = "/api/mcp/context/recommend"

type Client struct {
	transport *httpclient.Client
}

func NewClient(transport *httpclient.Client) *Client {
	return &Client{transport: transport}
}

func (c *Client) Context(ctx context.Context, request ContextRequest) (ContextResponse, error) {
	var response ContextResponse
	if err := c.transport.Do(ctx, httpclient.Request{
		Method: http.MethodPost,
		Path:   pathContext,
		Body:   request,
	}, &response); err != nil {
		return ContextResponse{}, err
	}
	return response, nil
}
