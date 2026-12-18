# AI Credit Card Recommender (Demo) Constitution

## Core Principles

### I. Deterministic Scoring Authority in Backend
Eligibility, scoring, and ranking are computed only by backend deterministic code (`ScoringEngine`, `RecommendationService`). The same profile and the same `cards.json` MUST always produce the same eligibility result, scores, and rank order. No randomness, no LLM calls, and no frontend logic may influence these results.

### II. LLM Explanation-Only Role
The LLM receives the user profile, the top 3 cards, and the score breakdown, and returns explanation text only. The LLM MUST NOT change, add, remove, or reorder scores or ranks. Any LLM output that conflicts with the computed result is discarded, and the deterministic result is returned.

### III. Demo-Data Transparency
All card data is fictional demo data (8 cards from 3 fictional banks). The UI MUST show a demo banner on every results page, and the text "Demo only. Not financial advice." MUST appear on the results page and in the README.

### IV. Secret Safety
API keys and tokens (`GOOGLE_AI_STUDIO_API_KEY`, `ANTHROPIC_API_KEY`, `GITHUB_PAT`) are read from environment variables on the server only. They MUST NOT appear in committed files, frontend code, client responses, error payloads, or logs. `.env` and `.mcp.json` MUST stay git-ignored.

### V. Simplicity and Time-Boxing
The demo is scoped to a 2-day build. Code MUST be simple and readable. Speculative features, unused abstractions, and any work outside the in-scope list in `CLAUDE.md` are prohibited. A new dependency or module requires a written justification in the plan.

### VI. Validation-First
Each milestone is complete only when its listed check command has been run and its real output reported. Ranking logic MUST have unit tests covering at least 5 profile scenarios. Core API flows MUST have controller and service tests. Tests and checks are never marked passed without being run.

## Additional Constraints

- Stack is fixed: Java 21, Maven, Spring Boot 4.1.x, Spring AI 2.0.x; React 19, TypeScript (strict), Vite.
- Data store is `cards.json`, loaded at startup. No database.
- Auth is demo-only: a single in-memory user. Production auth flows are prohibited.
- The LLM provider is selected by `AI_PROVIDER_MODE` (`google` or `anthropic`). Missing keys for the selected provider MUST fail startup with a clear message.
- Localhost only: `run.sh` and `run.bat` start the backend on port 8085 and the frontend on port 5173.
- Client error responses MUST NOT include stack traces, secrets, or internal class names.

## Development Workflow

- Work follows the SpecKit flow: constitution, spec, plan, tasks, analyze, converge, implement.
- Implement one task at a time. Validate each step before starting the next.
- Review gate: every change must pass the principles above. A violation blocks merge until fixed or the principle is formally amended.

## Governance

This constitution supersedes all other practices for this project, including `CLAUDE.md` where they conflict on architecture or security. Amendments require a written change to this file, a version bump, and a note of the reason. Complexity beyond these principles must be justified in the plan.

**Version**: 1.0.0 | **Ratified**: 2026-12-12 | **Last Amended**: 2026-12-12
