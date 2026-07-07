package health

type Response struct {
	Status          string            `json:"status"`
	ReadOnly        bool              `json:"readOnly"`
	APIStatus       string            `json:"apiStatus"`
	Checks          map[string]string `json:"checks"`
	DefaultToolsets []string          `json:"defaultToolsets"`
}
