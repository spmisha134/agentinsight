#!/usr/bin/env node

/**
 * Helper to generate the standardized AgentInsight Implementation Report.
 * Usage: node generate_report.cjs <spec-name> <requirements-json> <files-json> <tests-json> <gaps-json>
 */

const args = process.argv.slice(2);
if (args.length < 1) {
  console.log("Usage: node generate_report.cjs <spec-name>");
  process.exit(1);
}

const specName = args[0];

console.log(`
# AgentInsight Implementation Report: ${specName}

## 🚀 Requirements Implemented
(Summarize the primary requirements satisfied from the specification)

## 📂 Files Changed
(List the key files created or modified)

## ✅ Verification & Testing
- **Acceptance Criteria**: (List ACs satisfied)
- **Tests Added**: (List new test cases/files)
- **Build Status**: (State if gradlew test / npm run build passed)

## ⚠️ Remaining Gaps
(List any requirements not yet met or intentional deviations from the spec)
`);
