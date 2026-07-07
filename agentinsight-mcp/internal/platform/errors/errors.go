package errors

import "fmt"

type APIError struct {
	StatusCode int
	Body       string
}

func (e APIError) Error() string {
	return fmt.Sprintf("agentinsight api returned HTTP %d", e.StatusCode)
}
