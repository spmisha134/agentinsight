package httpclient

import (
	"bytes"
	"context"
	"encoding/json"
	"fmt"
	"io"
	"net/http"
	"net/url"

	agenterrors "github.com/spmisha134/agentinsight/agentinsight-mcp/internal/platform/errors"
	"github.com/spmisha134/agentinsight/agentinsight-mcp/internal/platform/httpclient/headers"
)

type Request struct {
	Method string
	Path   string
	Query  url.Values
	Body   any
}

func (c *Client) Do(ctx context.Context, spec Request, target any) error {
	request, err := c.newRequest(ctx, spec)
	if err != nil {
		return err
	}
	response, err := c.httpClient.Do(request)
	if err != nil {
		return fmt.Errorf("agentinsight api is not reachable: %w", err)
	}
	defer response.Body.Close()

	body, err := io.ReadAll(io.LimitReader(response.Body, c.maxResponseBytes))
	if err != nil {
		return fmt.Errorf("failed to read response: %w", err)
	}
	if response.StatusCode < 200 || response.StatusCode > 299 {
		return agenterrors.APIError{StatusCode: response.StatusCode, Body: string(body)}
	}
	if err := json.Unmarshal(body, target); err != nil {
		return fmt.Errorf("invalid response json: %w", err)
	}
	return nil
}

func (c *Client) newRequest(ctx context.Context, spec Request) (*http.Request, error) {
	body, err := encodeBody(spec.Body)
	if err != nil {
		return nil, err
	}
	endpoint := c.baseURL + spec.Path
	if len(spec.Query) > 0 {
		endpoint += "?" + spec.Query.Encode()
	}
	request, err := http.NewRequestWithContext(ctx, spec.Method, endpoint, body)
	if err != nil {
		return nil, err
	}
	if spec.Body != nil {
		request.Header.Set(headers.ContentTypeHeader, headers.ContentTypeJSON)
	}
	return request, nil
}

func encodeBody(value any) (io.Reader, error) {
	if value == nil {
		return nil, nil
	}
	encoded, err := json.Marshal(value)
	if err != nil {
		return nil, fmt.Errorf("failed to encode request: %w", err)
	}
	return bytes.NewReader(encoded), nil
}
