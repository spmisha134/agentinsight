package privacy

import (
	"errors"
	"regexp"
)

const redacted = "[REDACTED]"

var redactionPatterns = []struct {
	pattern     *regexp.Regexp
	replacement string
}{
	{
		pattern:     regexp.MustCompile(`(?i)(bearer\s+)[A-Za-z0-9._~+/=-]+`),
		replacement: `${1}` + redacted,
	},
	{
		pattern:     regexp.MustCompile(`(?i)\bsk-[A-Za-z0-9_-]{20,}\b`),
		replacement: redacted,
	},
	{
		pattern:     regexp.MustCompile(`(?i)\b(api[_-]?key|access[_-]?token|refresh[_-]?token|password|passwd|secret|authorization)(["']?\s*[:=]\s*["']?)([^"',}\s]+)`),
		replacement: `${1}${2}` + redacted,
	},
	{
		pattern:     regexp.MustCompile(`(?i)([?&](?:api[_-]?key|access[_-]?token|refresh[_-]?token|password|passwd|secret|token)=)[^&#\s]+`),
		replacement: `${1}` + redacted,
	},
	{
		pattern:     regexp.MustCompile(`://([^:@/\s]+):([^@/\s]+)@`),
		replacement: `://` + redacted + `:` + redacted + `@`,
	},
	{
		pattern:     regexp.MustCompile(`\b[A-Za-z0-9_-]{40,}\b`),
		replacement: redacted,
	},
}

func Redact(value string) string {
	redactedValue := value
	for _, entry := range redactionPatterns {
		redactedValue = entry.pattern.ReplaceAllString(redactedValue, entry.replacement)
	}
	return redactedValue
}

func RedactError(err error) error {
	if err == nil {
		return nil
	}
	return errors.New(Redact(err.Error()))
}
