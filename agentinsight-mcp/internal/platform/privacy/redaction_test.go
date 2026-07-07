package privacy

import (
	"errors"
	"strings"
	"testing"
)

func TestRedactCommonSecrets(t *testing.T) {
	input := strings.Join([]string{
		`{"apiKey":"sk-abcdefghijklmnopqrstuvwxyz123456"}`,
		`Authorization: Bearer abcdefghijklmnopqrstuvwxyz0123456789`,
		`password=hunter2`,
		`secret: super-secret-value`,
		`https://user:pass@example.test/path?token=abcdefghijklmnopqrstuvwxyz0123456789`,
		`opaque=abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789`,
	}, "\n")

	output := Redact(input)

	for _, leaked := range []string{
		"sk-abcdefghijklmnopqrstuvwxyz123456",
		"abcdefghijklmnopqrstuvwxyz0123456789",
		"hunter2",
		"super-secret-value",
		"user:pass",
		"abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789",
	} {
		if strings.Contains(output, leaked) {
			t.Fatalf("redacted output leaked %q: %s", leaked, output)
		}
	}
	if count := strings.Count(output, redacted); count < 6 {
		t.Fatalf("redaction count = %d output = %s", count, output)
	}
}

func TestRedactPreservesOrdinaryAgentInsightOutput(t *testing.T) {
	input := `{"sessionId":"s1","repository":"repo-a","totalTokens":1000,"estimatedCost":0.12}`

	output := Redact(input)

	if output != input {
		t.Fatalf("output = %s", output)
	}
}

func TestRedactError(t *testing.T) {
	err := RedactError(errors.New("request failed with bearer secret-token-abcdefghijklmnopqrstuvwxyz"))

	if err == nil {
		t.Fatal("expected redacted error")
	}
	if strings.Contains(err.Error(), "secret-token-abcdefghijklmnopqrstuvwxyz") {
		t.Fatalf("error leaked secret: %s", err.Error())
	}
	if !strings.Contains(err.Error(), redacted) {
		t.Fatalf("error was not redacted: %s", err.Error())
	}
}
