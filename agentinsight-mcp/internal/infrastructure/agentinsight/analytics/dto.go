package analytics

type TokenUsageResponse struct {
	TotalSessions int64               `json:"totalSessions"`
	TotalTokens   int64               `json:"totalTokens"`
	EstimatedCost float64             `json:"estimatedCost"`
	CacheSavings  float64             `json:"cacheSavings"`
	Models        []ModelTokenSummary `json:"models"`
}

type ModelTokenSummary struct {
	Model         string  `json:"model"`
	Sessions      int64   `json:"sessions"`
	Tokens        int64   `json:"tokens"`
	EstimatedCost float64 `json:"estimatedCost"`
}

type RepositorySummaryResponse struct {
	Repository       string   `json:"repository"`
	Sessions         int64    `json:"sessions"`
	Tokens           int64    `json:"tokens"`
	EstimatedCost    float64  `json:"estimatedCost"`
	DataCompleteness string   `json:"dataCompleteness"`
	Warnings         []string `json:"warnings"`
}
