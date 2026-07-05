<div align="center"><pre>
    _                    _   ___           _       _     _   _   _ ___
   / \   __ _  ___ _ __ | |_|_ _|_ __  ___(_) __ _| |__ | | | | |_ _|
  / _ \ / _` |/ _ \ '_ \| __|| || '_ \/ __| |/ _` | '_ \| | | |  | |
 / ___ \ (_| |  __/ | | | |_ | || | | \__ \ | (_| | | | | |_| |  | |
/_/   \_\__, |\___|_| |_|\__|___|_| |_|___/_|\__, |_| |_|\___/  |___|
        |___/                                |___/
             React workspace for local Codex analytics
</pre></div>

<p align="center"><strong>Dashboard · sessions · replay · cache · context · tools · commands · insights</strong></p>

<p align="center">
  <img src="https://img.shields.io/badge/React-TypeScript-61DAFB?logo=react&logoColor=111827" alt="React TypeScript">
  <img src="https://img.shields.io/badge/Vite-frontend-646CFF?logo=vite&logoColor=white" alt="Vite">
  <img src="https://img.shields.io/badge/Recharts-analytics%20charts-FF6384" alt="Recharts">
  <img src="https://img.shields.io/badge/lucide-icons-111827" alt="Lucide icons">
  <img src="https://img.shields.io/badge/Docker-ready-2496ED?logo=docker&logoColor=white" alt="Docker">
</p>

<p align="center">
  <a href="#get-started">Get started</a> ·
  <a href="#screens">Screens</a> ·
  <a href="#configuration">Configuration</a> ·
  <a href="#project-structure">Structure</a> ·
  <a href="../docs/RUNBOOK.md">Runbook</a>
</p>

---

`agentinsight-ui` is the React/Vite frontend for AgentInsight. It presents the local analytics workspace backed by
`agentinsight-api`, including dashboard metrics, session exploration, replay, token/cost insights, and task/prompt
recommendation workflows.

The UI is feature based: each domain owns its API client, components, and screen-level behavior.

## What it does

- **Provider onboarding** - guides users through local provider activation when no provider is active.
- **Operational dashboard** - shows session, token, cost, cache, and activity summaries.
- **Observability screens** - exposes live usage, context memory, cache performance, tool calls, and command analytics.
- **Insight workflows** - supports replay, usage optimization, token waste, task context analysis, context recommendations, and prompt optimization.
- **Repository and session views** - links analytics back to concrete local sessions and projects.
- **Responsive app shell** - uses a grouped navigation model for dashboard, observability, insights, data, and settings.

## Preview

<p align="center">
  <img src="../assets/images/dashboard.png" alt="AgentInsight dashboard preview" width="900">
</p>

## Get started

Run the backend first, then start Vite:

```bash
cd agentinsight-ui
npm install
npm run dev
```

Open:

```text
http://localhost:5173
```

The Vite dev server proxies `/api` to the backend. By default, the target is:

```text
http://localhost:8081
```

## Configuration

| Variable | Purpose | Default |
| -------- | ------- | ------- |
| `VITE_API_PROXY_TARGET` | Vite dev proxy target for `/api` | `http://localhost:8081` |
| `VITE_API_BASE` | Runtime API base used by frontend fetch helpers | `/api` |

Common development override:

```bash
VITE_API_PROXY_TARGET=http://localhost:8082 npm run dev
```

## Scripts

| Command | Purpose |
| ------- | ------- |
| `npm run dev` | Start the Vite dev server on all interfaces |
| `npm run build` | Run TypeScript and produce a production Vite build |
| `npm run preview` | Preview the production build locally |

Docker image build:

```bash
docker build -t agentinsight-ui .
```

## Screens

| Navigation group | Screens |
| ---------------- | ------- |
| Dashboard | Dashboard |
| Observability | Live Usage, Context Memory, Cache Performance, Tool Analytics, Command Analytics |
| Insights | Agent Replay, Usage Optimization, Task Context Analyzer, Context Recommendations, Prompt Optimization, Token Waste Advisor, Repository Analytics |
| Data | Sessions |
| Settings | Settings |

Screen registration lives in `src/config/navigation.tsx`; route-level screen loading lives in `src/app/app.tsx`.

## Data flow

```text
Feature screen
    |
    v
Feature API client or shared data hook
    |
    v
src/lib/api.ts
    |
    v
VITE_API_BASE, default /api
    |
    v
agentinsight-api
```

The shared fetch helpers throw user-facing errors on failed responses. Feature screens should handle loading, empty,
error, and unsupported states where relevant.

## Project structure

```text
src/app/                  Application shell and screen composition
src/components/layouts/   Shared layout primitives
src/components/ui/        Shared UI primitives
src/config/               Navigation and app configuration
src/features/             Feature-owned API clients and components
src/hooks/                Shared data hooks
src/lib/                  Shared infrastructure helpers
src/utils/                Small shared utilities
```

Feature modules follow this shape:

```text
src/features/<feature>/
  api/
  components/
  hooks/
  routes/
```

Use shared locations only for true shared infrastructure. A component that belongs to one feature should stay in that
feature.

## UI conventions

- Use existing UI primitives before adding new primitives.
- Use `lucide-react` icons for navigation, actions, and affordances when an icon exists.
- Keep analytics pages dense, scannable, and operational rather than marketing-oriented.
- Keep text responsive and prevent overflow in buttons, panels, tables, and charts.
- Preserve route-level or feature-level lazy loading for heavier analytics screens.
- Run `npm run build` before finishing frontend changes.

## Backend contract

The frontend expects the API groups documented in `../agentinsight-api/README.md`. API clients should stay close to the
feature that consumes them and should use `src/lib/api.ts` for shared request behavior.

When adding a feature, update:

- `src/config/navigation.tsx`
- `src/app/app.tsx`
- `src/features/<feature>/api`
- `src/features/<feature>/components`
- relevant backend API contract and tests
