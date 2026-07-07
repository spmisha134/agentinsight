# AgentInsight Runbook

This document provides operational instructions for running, developing, and managing AgentInsight.

## 🚀 Running the Project (Recommended)

The easiest way to run the full stack is using Docker Compose. This ensures all environment variables and dependencies are correctly isolated.

### Prerequisites
- Docker & Docker Compose
- A valid `.env` file in the root directory

### Start the Stack
```bash
docker compose up --build -d
```

### Accessing the Services
- **Frontend (UI)**: [http://localhost:5173](http://localhost:5173)
- **Backend (API)**: [http://localhost:8081](http://localhost:8081)
- **Health Check**: [http://localhost:8081/api/health](http://localhost:8081/api/health)

### Stop the Stack
```bash
docker compose down
```

---

## 🛠️ Native Development

If you need to run services natively for faster iteration:

### Backend (Spring Boot)
```bash
cd agentinsight-api
# Load env variables and run
set -a && . ../.env && set +a
./gradlew bootRun
```

### Frontend (React/Vite)
```bash
cd agentinsight-ui
npm install
npm run dev
```

---

## 🤖 AI-Assisted Development

AgentInsight is optimized for use with **Gemini CLI**.

### Foundational Instructions
- **Project Entry**: [GEMINI.md](./GEMINI.md)
- **Core Mandates**: [AGENTS.md](./AGENTS.md)
- **Sub-Project Rules**: `agentinsight-api/AGENTS.md` and `agentinsight-ui/AGENTS.md`

### Custom Skill: `agentinsight-feature-implementer`
This workspace includes a specialized skill for implementing features based on documented requirements.

#### 1. Activation
To activate the skill in a session, you must first reload your skills:
```bash
/skills reload
```

#### 2. Usage Examples
- "Implement task context analyzer requirements"
- "Complete the next usage optimization slice"

#### 3. Maintenance
The skill source lives in `.agents/skills/`. To update the skill:
1. Edit files in `.agents/skills/agentinsight-feature-implementer/`.
2. Re-package: `node <path-to-skill-creator>/scripts/package_skill.cjs .agents/skills/agentinsight-feature-implementer .agents/skills/`
3. Re-install: `gemini skills install .agents/skills/agentinsight-feature-implementer.skill --scope workspace --consent`

---

## ⚙️ Configuration

Runtime paths are managed in `.env`.

| Variable | Description |
| --- | --- |
| `AGENTINSIGHT_CODEX_HOME` | Path to your local `.codex` home directory. |
| `AGENTINSIGHT_DATA_PATH` | Path where AgentInsight stores its local index. |
| `AGENTINSIGHT_API_PORT` | Port for the backend (default: 8081). |
| `AGENTINSIGHT_UI_PORT` | Port for the frontend (default: 5173). |
