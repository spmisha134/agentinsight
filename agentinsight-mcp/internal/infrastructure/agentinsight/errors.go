package agentinsight

import "errors"

var (
	ErrAPIURLRequired     = errors.New("api url is required")
	ErrHTTPClientRequired = errors.New("http client is required")
)
