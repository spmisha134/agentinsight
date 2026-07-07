package main

import (
	"fmt"
	"os"

	"github.com/spmisha134/agentinsight/agentinsight-mcp/internal/app"
)

var (
	version = "0.1.0-dev"
	commit  = "unknown"
	date    = "unknown"
)

func main() {
	application := app.New(app.BuildInfo{
		Version: version,
		Commit:  commit,
		Date:    date,
	})
	if err := application.Run(os.Args[1:]); err != nil {
		fmt.Fprintln(os.Stderr, err)
		os.Exit(1)
	}
}
