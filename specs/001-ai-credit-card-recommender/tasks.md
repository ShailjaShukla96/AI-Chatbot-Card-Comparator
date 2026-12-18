# Tasks: AI Credit Card Recommender (Demo)

**Input**: [spec.md](spec.md), [plan.md](plan.md), [constitution](../../.specify/memory/constitution.md), [CLAUDE.md](../../CLAUDE.md)

**Hard limit**: 2 days. Estimates are in minutes.

**Scope freeze (in force)**: no new features, no refactors, no extra endpoints, no extra test suites. Only the critical path: login, recommend with AI explanation, frontend flow, run scripts, essential checks.

**Approved cuts**:
- T020 and T021 are merged into one frontend task.
- T025 (README) covers only the required sections: prerequisites, env setup, run commands, test commands, demo steps, troubleshooting.
- Compare is a UI block built from existing results. No backend compare endpoint.
- Essential tests only: scoring unit tests (8), the explanation-only test (2), one API happy path (1), one frontend integration flow (1).

**Locked decisions**:
- Demo account: `DEMO_USERNAME` and `DEMO_PASSWORD` are required in `.env`. No committed defaults. Token is in memory only, 60-minute expiry, no refresh, no signup, no DB token storage.
- Waiver: `10 if (monthlySpend × 12) >= waiverThreshold`, else 0. Weights 20/30/25/15/10.
- DTO names: `LoginRequest`, `LoginResponse`, `RecommendRequest`, `RecommendResponse`, `ErrorResponse`. No compare DTOs.
- `run.sh` and `run.bat` load `.env` before starting any service.

---

## Day 1: Foundation and Backend Core

### Phase: Foundation

- [x] **T001** Backend skeleton (Prompt 9). Maven pom (Boot 4.1.3, Spring AI BOM 2.0.3), `CardAdvisorApplication`, env-first `application.yml`, CORS, security, error handler, health. *Est*: 60.
  - **Done**: `mvn -q -B -DskipTests package` exits 0. `/api/health` returns 200. Protected routes return 401.

- [x] **T002** Demo account config and `.env.example`. `DEMO_USERNAME` and `DEMO_PASSWORD` are required in `.env`, with no committed defaults. Startup fails with a named message if either is missing. *Est*: 45.
  - **Done**: both missing cases verified at startup.

### Phase: Backend Core

- [x] **T004** Card catalog. `cards.json` with 8 fictional cards from 3 banks, six spend weights each, and `waiverThreshold`. `CardCatalogService` validates it at startup. *Est*: 60.

- [x] **T006** Domain models. `SpendCategory` (lowercase JSON), `CardProfile`, `UserPreference`, `RecommendationResult`. *Est*: 60.

- [x] **T007** ScoringEngine. Eligibility gate (`income >= minIncome`). Weights 20/30/25/15/10. Waiver `10 if (monthlySpend × 12) >= waiverThreshold`. *Est*: 90.

- [x] **T008** Essential test: scoring unit tests (8 tests). Includes the demo scenario, ineligible cards never appearing, determinism, tie-break, and a perfect score of 100. *Est*: 45.

- [x] **T009** RecommendationService. Top 3 eligible cards, sorted by score then `cardId`. *Est*: 45.

- [x] **T010** Demo auth. `AuthService` issues an opaque in-memory token with a 60-minute expiry, checked on every protected request. No refresh, signup, or DB storage. *Est*: 90.

- [x] **T011** Auth endpoint. `POST /api/login` returns 200 or 401 with a safe message. `GET /api/cards` is deferred (scope freeze). *Est*: 90.

- [x] **T012** Recommend endpoint. `RecommendRequest` and `RecommendResponse` in `recommendation/dto/`. `POST /api/recommend` returns 200, 400, or 401. Compare has no endpoint. *Est*: 45.

---

## Day 2: AI, Frontend, and Delivery

### Phase: AI Integration

- [x] **T014** Provider wiring (Prompt 11). `AI_PROVIDER_MODE` maps to Spring AI's chat selector (`google` → `google-genai`, `anthropic` → `anthropic`). API keys and `CHAT_MODEL` come from `application.yml`. Verified: each mode loads only its own chat auto-configuration. A missing key stops startup. *Est*: 45.

- [x] **T015** Explanation prompt. `prompts/recommendation-explainer.st` plus `ExplanationPromptFactory`. Input is limited to the profile and one card's breakdown. *Est*: 45.

- [x] **T016** ExplanationService. Explanation-only. Adds text and the safety line, and never changes score, rank, or breakdown. On failure it marks the result `UNAVAILABLE`. *Est*: 60.

- [x] **T017** Explanation-only test (Prompt 11 check). Text is added and ranking is unchanged. An LLM failure keeps the ranking and marks `UNAVAILABLE`. *Est*: 45.

### Phase: API Test

- [x] **T019** Essential test: 1 API happy path. Login with the demo account, then recommend with the sample profile. Expects 3 cards, top CARD-005 at 94, and `explanationStatus` OK. *Est*: 45.

### Phase: Frontend

- [x] **T020** Frontend flow (merged T020 + T021, approved). Vite React TypeScript, strict. `/api` proxy to 8085. API layer with the token in React state only. `LoginForm`, `RequirementForm` (pre-filled sample profile), and `useRecommendationFlow` with loading, error, and 401 handling. *Est*: 150 (merged; above the 120-minute cap, by approval).
  - **Done**: `tsc -b` has zero errors in strict mode. No `localStorage` or `sessionStorage` use.

- [x] **T022** Results page. `RecommendationList`, `RecommendationCard`, `AiExplanation` (shows the unavailable state), `Banner` (disclaimer), and `CompareCards` (side-by-side block for the top 2 results). Empty-result message. *Est*: 75.

- [x] **T023** Essential test: 1 frontend integration flow. Sign in, submit the sample profile, and check the ranked cards, explanations, comparison, disclaimer, and the Authorization header. *Est*: 45.

### Phase: Delivery

- [x] **T024** Run scripts. `run.sh` and `run.bat` both load `.env` first, start the backend, wait for `/api/health`, start the frontend on 5173, open the browser, and print stop instructions. Verified: `run.sh` end to end on Linux in a temp copy. `run.bat` is written but not yet run on Windows. *Est*: 90.

- [x] **T025** README (reduced to required sections, approved). Prerequisites, env setup, run commands, test commands, demo steps, troubleshooting, the disclaimer, and the demo-auth note. *Est*: 45.

- [ ] **T026** Final verification. **Done**: backend tests (11 pass); frontend test, strict type-check, and production build (pass); secret scan (no key-shaped strings); no `localStorage` or `sessionStorage`; headless-Chrome smoke test on localhost with a placeholder key (sign-in, sample profile, ranked cards with breakdowns, compare block, disclaimer visible, explanation unavailable state, no page errors). **Blocked on you**: (1) a real `GOOGLE_AI_STUDIO_API_KEY` and `CHAT_MODEL` in `.env`, then a real-key smoke run to confirm explanations render; (2) `run.bat` end to end on Windows. *Est*: 60.

---

## Estimate Summary

| Status | Tasks | Estimated minutes |
|---|---|---|
| Done | T001, T002, T004, T006–T012, T014–T017, T019, T020, T022–T025 | 1275 |
| Open | T026 | 60 |

The planning overrun is accepted as planning variance for this training demo. The critical path is built. The open items are the real-provider check and the Windows run. Both need your environment, not more build time.

## Deferred (post-demo backlog)

- `GET /api/cards` and its controller (not on the critical path).
- Startup config tests, catalog validation tests, expired-token and log-check tests.
- Extra API tests beyond the one happy path.
- Extra frontend component tests.
- Windows run of `run.bat`.
- Compare as a backend endpoint (cut; compare stays UI-only).
- Fix: the disclaimer sits in its own element so it can be checked by text (done in `Banner.tsx`; no backlog action).
- UI polish beyond the basic styling.
- Cloud deployment (optional Prompt 16).
