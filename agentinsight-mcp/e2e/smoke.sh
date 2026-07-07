#!/usr/bin/env bash
set -euo pipefail

tmpdir="$(mktemp -d)"
trap 'rm -rf "$tmpdir"' EXIT

binary="$tmpdir/agentinsight-mcp"

go build -o "$binary" ./cmd/agentinsight-mcp

"$binary" version

"$binary" tools --toolsets default | grep -q "get_recent_sessions"
"$binary" tools --toolsets default | grep -q "get_token_usage_summary"
"$binary" tools --toolsets default | grep -q "recommend_context_for_task"

"$binary" tools --toolsets all | grep -q "get_skill_run_summary"
