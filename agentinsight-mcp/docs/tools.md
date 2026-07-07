# AgentInsight MCP Tools

AgentInsight MCP exposes compact, read-only tools backed by `agentinsight-api`.

## Always Enabled

| Tool | Purpose |
| ---- | ------- |
| `agentinsight_health` | Return MCP and AgentInsight API health information. |

## Context Toolset

| Tool | Backend endpoint | Purpose |
| ---- | ---------------- | ------- |
| `get_recent_sessions` | `GET /api/mcp/sessions/recent` | Return compact recent session summaries. |
| `get_session_summary` | `GET /api/mcp/sessions/{sessionId}` | Return one compact session summary. |
| `search_sessions` | `GET /api/mcp/sessions/search` | Search session summaries. |

## Analytics Toolset

| Tool | Backend endpoint | Purpose |
| ---- | ---------------- | ------- |
| `get_token_usage_summary` | `GET /api/mcp/analytics/tokens` | Return token usage and estimated cost summary. |
| `get_repository_summary` | `GET /api/mcp/repos/{repo}/summary` | Return repository activity and estimated cost summary. |

## Recommend Toolset

| Tool | Backend endpoint | Purpose |
| ---- | ---------------- | ------- |
| `recommend_context_for_task` | `POST /api/mcp/context/recommend` | Recommend grounded context for a coding task. |

## Skills Toolset

| Tool | Purpose |
| ---- | ------- |
| `get_skill_run_summary` | Reserved for AgentInsight skill run summary support. |

## Resources

| URI | Purpose |
| --- | ------- |
| `agentinsight://sessions/recent` | Recent session summaries. |
| `agentinsight://sessions/{sessionId}` | Summary for one session. |
| `agentinsight://repos/{repo}/summary` | Repository activity and estimated cost summary. |
| `agentinsight://tokens/summary` | Token usage and estimated cost summary. |

## Prompts

| Prompt | Purpose |
| ------ | ------- |
| `analyze_latest_run` | Review the latest session with compact AgentInsight context. |
| `prepare_next_task` | Gather grounded context before starting a task. |
| `optimize_prompt` | Tighten a draft prompt using AgentInsight context. |

Tool and resource output is best-effort redacted for common secrets. Raw provider logs are not exposed by default.
