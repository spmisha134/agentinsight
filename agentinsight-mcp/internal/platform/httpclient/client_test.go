package httpclient

import (
	"context"
	"errors"
	"io"
	stdhttp "net/http"
	"net/url"
	"strings"
	"testing"

	agenterrors "github.com/spmisha134/agentinsight/agentinsight-mcp/internal/platform/errors"
	"github.com/spmisha134/agentinsight/agentinsight-mcp/internal/platform/httpclient/headers"
)

func TestDoSendsJSONRequest(t *testing.T) {
	client := NewClient("http://agentinsight.test/", &stdhttp.Client{Transport: roundTripFunc(func(r *stdhttp.Request) (*stdhttp.Response, error) {
		if r.Method != stdhttp.MethodPost {
			t.Fatalf("method = %s", r.Method)
		}
		if r.URL.String() != "http://agentinsight.test/api/mcp/context/recommend?limit=5" {
			t.Fatalf("url = %s", r.URL.String())
		}
		if r.Header.Get(headers.ContentTypeHeader) != headers.ContentTypeJSON {
			t.Fatalf("content-type = %s", r.Header.Get(headers.ContentTypeHeader))
		}
		body, err := io.ReadAll(r.Body)
		if err != nil {
			t.Fatal(err)
		}
		if string(body) != `{"task":"summarize"}` {
			t.Fatalf("body = %s", string(body))
		}
		return jsonResponse(stdhttp.StatusOK, `{"status":"ok"}`), nil
	})})

	var response struct {
		Status string `json:"status"`
	}
	if err := client.Do(context.Background(), Request{
		Method: stdhttp.MethodPost,
		Path:   "/api/mcp/context/recommend",
		Query:  url.Values{"limit": {"5"}},
		Body:   map[string]string{"task": "summarize"},
	}, &response); err != nil {
		t.Fatal(err)
	}
	if response.Status != "ok" {
		t.Fatalf("status = %s", response.Status)
	}
}

func TestDoReturnsAPIErrorForNonSuccess(t *testing.T) {
	client := NewClient("http://agentinsight.test", &stdhttp.Client{Transport: roundTripFunc(func(r *stdhttp.Request) (*stdhttp.Response, error) {
		return jsonResponse(stdhttp.StatusServiceUnavailable, `down`), nil
	})})

	var response struct{}
	err := client.Do(context.Background(), Request{Method: stdhttp.MethodGet, Path: "/api/mcp/health"}, &response)
	var apiErr agenterrors.APIError
	if !errors.As(err, &apiErr) {
		t.Fatalf("error type = %T", err)
	}
	if apiErr.StatusCode != stdhttp.StatusServiceUnavailable || apiErr.Body != "down" {
		t.Fatalf("api error = %#v", apiErr)
	}
}

type roundTripFunc func(*stdhttp.Request) (*stdhttp.Response, error)

func (fn roundTripFunc) RoundTrip(request *stdhttp.Request) (*stdhttp.Response, error) {
	return fn(request)
}

func jsonResponse(status int, body string) *stdhttp.Response {
	return &stdhttp.Response{
		StatusCode: status,
		Header:     make(stdhttp.Header),
		Body:       io.NopCloser(strings.NewReader(body)),
	}
}
