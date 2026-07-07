package sessions

type RecentResponse struct {
	Sessions []SessionSummary `json:"sessions"`
}

type SearchResponse struct {
	Query   string           `json:"query"`
	Results []SessionSummary `json:"results"`
}

type SessionSummary struct {
	SessionID     string  `json:"sessionId"`
	Title         string  `json:"title"`
	Repository    string  `json:"repository"`
	CWD           string  `json:"cwd"`
	Branch        string  `json:"branch"`
	Model         string  `json:"model"`
	CreatedAtMs   int64   `json:"createdAtMs"`
	UpdatedAtMs   int64   `json:"updatedAtMs"`
	TokensUsed    int64   `json:"tokensUsed"`
	EstimatedCost float64 `json:"estimatedCost"`
}

type DetailResponse struct {
	Session          SessionSummary `json:"session"`
	DataCompleteness string         `json:"dataCompleteness"`
	TotalEvents      int            `json:"totalEvents"`
	EventTypes       []string       `json:"eventTypes"`
	Warnings         []string       `json:"warnings"`
	Evidence         map[string]any `json:"evidence"`
}
