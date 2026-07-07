# AgentInsight MCP Architecture

## Package Structure

```text
cmd/
  agentinsight-mcp/
    main.go

internal/
  app/
  capabilities/
  config/
  infrastructure/
    agentinsight/
      client.go
      config.go
      errors.go
      health/
        client.go
        dto.go
      analytics/
        client.go
        dto.go
      sessions/
        client.go
        dto.go
      recommendations/
        client.go
        dto.go
  mcp/
    transports/
  platform/
    httpclient/
      client.go
      client_test.go
      request.go
      headers/
        headers.go
    errors/
      errors.go
      errors_test.go
```

## Package Ownership

* `cmd/agentinsight-mcp` contains only the binary entrypoint.
* `internal/app` owns CLI command orchestration.
* `internal/config` owns environment and flag-derived configuration.
* `internal/mcp` owns MCP server creation, registration, and transport wiring.
* `internal/capabilities` owns MCP tool definitions, schemas, toolset names, and tool handlers.
* `internal/infrastructure/agentinsight` owns AgentInsight backend API integration and DTOs.
* `internal/platform` owns generic reusable process-local support such as HTTP request execution and API error types.

## MCP Rules

MCP server behavior must remain read-only unless documented requirements explicitly introduce write behavior.

Tool definitions must include:

* stable tool names
* explicit input schemas
* read-only annotations for read-only tools
* deterministic JSON text results
* structured error results

Business or analytics logic must not live in MCP transport or registration code.

MCP handlers should:

* decode and validate arguments
* delegate to infrastructure or application services
* map errors into MCP tool error results

## Infrastructure Rules

AgentInsight backend calls belong under `internal/infrastructure/agentinsight`.

Each backend API area owns its own subpackage:

```text
health/
analytics/
sessions/
recommendations/
```

Each area should keep:

* request methods in `client.go`
* backend DTOs in `dto.go`
* endpoint paths close to the client that uses them

Do not leak backend DTO packages into unrelated layers unless documented requirements accept returning those shapes directly from MCP tools.

HTTP transport helpers belong under `internal/platform/httpclient`.

HTTP header constants belong under `internal/platform/httpclient/headers`.

Reusable platform error types belong under `internal/platform/errors`.

## Import And Safety Rules

AgentInsight MCP is read-only with respect to Codex and provider source files.

Never modify:

```text
~/.codex
history.jsonl
sessions/
state_*.sqlite
```

The MCP server may call the configured AgentInsight API only. It must not parse provider source files directly unless documented requirements explicitly require that behavior.

Backend API failures must be surfaced as clear MCP errors or CLI errors. Do not swallow unreachable API, non-2xx responses, invalid JSON, or malformed tool arguments.

## Go Rules

Use:

* small packages with clear ownership
* constructor functions for clients and servers
* explicit DTO structs
* table-driven tests where they make behavior clearer
* `context.Context` for request-scoped calls

Avoid:

* global mutable state
* package-level clients
* broad utility packages
* hidden network calls during package initialization
* changing generated or binary files

## Testing And Validation

Every MCP feature implementation needs tests for:

* happy path
* invalid arguments
* missing required arguments
* backend unavailable or non-2xx response
* invalid backend JSON when relevant

When adding a tool, update or add MCP server tests that verify the tool is registered and returns the expected MCP result shape.
