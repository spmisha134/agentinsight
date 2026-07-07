package sessions

import (
	"context"
	"fmt"
	"net/http"
	"net/url"
	"strconv"

	"github.com/spmisha134/agentinsight/agentinsight-mcp/internal/platform/httpclient"
)

const (
	pathRecent = "/api/mcp/sessions/recent"
	pathDetail = "/api/mcp/sessions/%s"
	pathSearch = "/api/mcp/sessions/search"
)

type Client struct {
	transport *httpclient.Client
}

func NewClient(transport *httpclient.Client) *Client {
	return &Client{transport: transport}
}

func (c *Client) Recent(ctx context.Context, limit int) (RecentResponse, error) {
	var response RecentResponse
	if err := c.transport.Do(ctx, httpclient.Request{
		Method: http.MethodGet,
		Path:   pathRecent,
		Query:  url.Values{"limit": {strconv.Itoa(limit)}},
	}, &response); err != nil {
		return RecentResponse{}, err
	}
	return response, nil
}

func (c *Client) Summary(ctx context.Context, sessionID string) (DetailResponse, error) {
	var response DetailResponse
	if err := c.transport.Do(ctx, httpclient.Request{
		Method: http.MethodGet,
		Path:   fmt.Sprintf(pathDetail, url.PathEscape(sessionID)),
	}, &response); err != nil {
		return DetailResponse{}, err
	}
	return response, nil
}

func (c *Client) Search(ctx context.Context, query string, limit int) (SearchResponse, error) {
	var response SearchResponse
	if err := c.transport.Do(ctx, httpclient.Request{
		Method: http.MethodGet,
		Path:   pathSearch,
		Query:  url.Values{"q": {query}, "limit": {strconv.Itoa(limit)}},
	}, &response); err != nil {
		return SearchResponse{}, err
	}
	return response, nil
}
