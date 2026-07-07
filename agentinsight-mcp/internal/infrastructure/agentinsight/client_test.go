package agentinsight

import (
	"context"
	"io"
	"net/http"
	"strings"
	"testing"
)

func TestHealthReturnsParsedResponse(t *testing.T) {
	client, err := NewClientWithHTTPClient("http://agentinsight.test", &http.Client{Transport: roundTripFunc(func(r *http.Request) (*http.Response, error) {
		if r.URL.Path != "/api/mcp/health" {
			t.Fatalf("path = %s", r.URL.Path)
		}
		return jsonResponse(http.StatusOK, `{"status":"ok","readOnly":true,"apiStatus":"UP","checks":{"database":"OK"},"defaultToolsets":["context"]}`), nil
	})})
	if err != nil {
		t.Fatal(err)
	}

	health, err := client.Health.Get(context.Background())
	if err != nil {
		t.Fatal(err)
	}

	if health.Status != "ok" || !health.ReadOnly || health.APIStatus != "UP" {
		t.Fatalf("health = %#v", health)
	}
}

func TestHealthHandlesNon2xx(t *testing.T) {
	client, err := NewClientWithHTTPClient("http://agentinsight.test", &http.Client{Transport: roundTripFunc(func(r *http.Request) (*http.Response, error) {
		return jsonResponse(http.StatusServiceUnavailable, `down`), nil
	})})
	if err != nil {
		t.Fatal(err)
	}

	if _, err := client.Health.Get(context.Background()); err == nil {
		t.Fatal("expected non-2xx error")
	}
}

func TestHealthHandlesInvalidJSON(t *testing.T) {
	client, err := NewClientWithHTTPClient("http://agentinsight.test", &http.Client{Transport: roundTripFunc(func(r *http.Request) (*http.Response, error) {
		return jsonResponse(http.StatusOK, `not-json`), nil
	})})
	if err != nil {
		t.Fatal(err)
	}

	if _, err := client.Health.Get(context.Background()); err == nil {
		t.Fatal("expected invalid json error")
	}
}

type roundTripFunc func(*http.Request) (*http.Response, error)

func (fn roundTripFunc) RoundTrip(request *http.Request) (*http.Response, error) {
	return fn(request)
}

func jsonResponse(status int, body string) *http.Response {
	return &http.Response{
		StatusCode: status,
		Header:     make(http.Header),
		Body:       io.NopCloser(strings.NewReader(body)),
	}
}
