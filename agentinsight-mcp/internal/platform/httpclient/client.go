package httpclient

import (
	"net/http"
	"strings"
)

const DefaultMaxResponseBody = 64 * 1024

type Client struct {
	baseURL          string
	httpClient       *http.Client
	maxResponseBytes int64
}

func NewClient(baseURL string, httpClient *http.Client) *Client {
	return &Client{
		baseURL:          strings.TrimRight(baseURL, "/"),
		httpClient:       httpClient,
		maxResponseBytes: DefaultMaxResponseBody,
	}
}
