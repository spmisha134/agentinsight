#!/usr/bin/env bash
set -euo pipefail

tmpdir="$(mktemp -d)"
trap 'rm -rf "$tmpdir"' EXIT

go test ./...
go build -o "$tmpdir/agentinsight-mcp" ./cmd/agentinsight-mcp
bash e2e/smoke.sh
