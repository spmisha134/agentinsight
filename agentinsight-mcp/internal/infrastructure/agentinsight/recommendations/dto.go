package recommendations

type ContextRequest struct {
	RepositoryID string  `json:"repositoryId,omitempty"`
	Task         string  `json:"task"`
	Options      Options `json:"options,omitempty"`
}

type Options struct {
	MaxFiles           int   `json:"maxFiles,omitempty"`
	MaxEstimatedTokens int   `json:"maxEstimatedTokens,omitempty"`
	IncludeTests       *bool `json:"includeTests,omitempty"`
	IncludeDocs        *bool `json:"includeDocs,omitempty"`
	IncludePrompt      *bool `json:"includePrompt,omitempty"`
}

type ContextResponse struct {
	RecommendationID  string            `json:"recommendationId"`
	RepositoryID      string            `json:"repositoryId"`
	Task              string            `json:"task"`
	TaskType          string            `json:"taskType"`
	Confidence        float64           `json:"confidence"`
	ExtractedKeywords []string          `json:"extractedKeywords"`
	RecommendedFiles  []RecommendedFile `json:"recommendedFiles"`
	Warnings          []string          `json:"warnings"`
	SuggestedPrompt   string            `json:"suggestedPrompt"`
	GeneratedAt       string            `json:"generatedAt"`
}

type RecommendedFile struct {
	Path                   string  `json:"path"`
	Role                   string  `json:"role"`
	Reason                 string  `json:"reason"`
	Confidence             float64 `json:"confidence"`
	EstimatedTokens        int     `json:"estimatedTokens"`
	HistoricalSupportCount int     `json:"historicalSupportCount"`
	Required               bool    `json:"required"`
}
