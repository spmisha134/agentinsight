package health

import (
	"context"
	"fmt"
	"net/http"

	"github.com/spmisha134/agentinsight/agentinsight-mcp/internal/platform/httpclient"
)

const pathHealth = "/api/mcp/health"

type Client struct {
	transport *httpclient.Client
}

func NewClient(transport *httpclient.Client) *Client {
	return &Client{transport: transport}
}

func (c *Client) Get(ctx context.Context) (Response, error) {
	var response Response
	if err := c.transport.Do(ctx, httpclient.Request{Method: http.MethodGet, Path: pathHealth}, &response); err != nil {
		return Response{}, err
	}
	if response.Status == "" {
		return Response{}, fmt.Errorf("invalid health response json: missing status")
	}
	return response, nil
}
