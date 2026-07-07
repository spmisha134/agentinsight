package errors

import "testing"

func TestAPIErrorIncludesStatusCode(t *testing.T) {
	err := APIError{StatusCode: 503, Body: "service unavailable"}

	if err.Error() != "agentinsight api returned HTTP 503" {
		t.Fatalf("error = %q", err.Error())
	}
}
