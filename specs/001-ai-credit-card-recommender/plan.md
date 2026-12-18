# Implementation Plan: AI Credit Card Recommender (Demo)

**Spec**: [spec.md](spec.md) | **Constitution**: [../../.specify/memory/constitution.md](../../.specify/memory/constitution.md) | **Guardrails**: [../../CLAUDE.md](../../CLAUDE.md)

**Scope**: Only what the spec and playbook define. Any item marked **DECISION NEEDED** is a proposal that must be approved before the step that depends on it.

## 1. Architecture

```text
 Browser (localhost:5173)
   React 19 + TypeScript (strict) + Vite
   |  fetch /api/*  (Vite dev proxy)
   v
 Spring Boot backend (localhost:8085)
   +-- common/   ApiExceptionHandler, ErrorResponse, HealthController
   +-- config/   SecurityConfig (bearer token), CorsConfig (http://localhost:5173), AiConfig
   +-- auth/     AuthController -> AuthService (one in-memory demo account)
   +-- cards/    CardCatalogController -> CardCatalogService (loads cards.json at startup)
   +-- recommendation/
   |     RecommendationController -> RecommendationService
   |         -> ScoringEngine          (eligibility + scoring + rank; deterministic, no LLM)
   +-- ai/       ExplanationService -> ExplanationPromptFactory (LLM explains only)
                    -> Spring AI ChatClient (Google or Anthropic, selected by AI_PROVIDER_MODE)

 Data: backend/src/main/resources/cards.json (read-only, loaded at startup)
       backend/src/main/resources/prompts/recommendation-explainer.st
```

**Request flow for POST /api/recommend**:
1. Controller validates the request body.
2. `RecommendationService` asks `ScoringEngine` for eligible, scored, ranked cards. The engine returns the top 3.
3. `ExplanationService` sends the profile, the top 3 cards, and their breakdowns to the LLM. It gets back text only.
4. The service merges explanation text into the ranked results. If the LLM call fails, the explanation is marked `UNAVAILABLE` and the ranking is returned unchanged.

**Frontend token**: held in React state only, never in `localStorage` or `sessionStorage`. A page reload requires signing in again.

**Hard rule**: the `ai/` package never writes to scores, ranks, or eligibility. Those are computed in `recommendation/` before `ai/` is called.

## 2. Module Responsibilities

| Module (package) | Files | Responsibility |
|---|---|---|
| `CardAdvisorApplication` | root class | Boots Spring. Fails startup if `AI_PROVIDER_MODE` or the selected provider key is missing or invalid (section 6). |
| `config` | `AiConfig`, `SecurityConfig`, `CorsConfig` | `AiConfig`: builds the `ChatClient` for the selected provider. `SecurityConfig`: bearer-token check on protected routes. `CorsConfig`: allows `http://localhost:5173`. |
| `auth` | `AuthController`, `AuthService`, `LoginRequest`, `LoginResponse` | Checks the demo account. Issues an opaque in-memory token with a 60-minute lifetime, enforced server-side. No refresh, no signup, no database. Never logs the password. |
| `cards` | `CardCatalogService`, `CardCatalogController`, `model/` (`CardProfile`, `SpendCategory`) | Loads and validates `cards.json` at startup. Serves the catalog. |
| `recommendation` | `RecommendationController`, `RecommendationService`, `ScoringEngine`, `dto/`, `model/` | Eligibility gate, scoring, ranking, top-3 selection. `dto/` holds request/response classes. `model/` holds `UserPreference` and `RecommendationResult`. |
| `ai` | `ExplanationService`, `ExplanationPromptFactory`, `ProviderMode` | Builds the explanation prompt from the template. Calls the LLM. Maps `AI_PROVIDER_MODE` to the provider. |
| `common` | `ApiExceptionHandler`, `ErrorResponse`, `HealthController` | Converts exceptions into the error shape in section 5. Serves `GET /api/health`. |
| `util` | none | Stays empty. No helper classes are planned. |

**Locked DTO names**: `LoginRequest`, `LoginResponse` (in `auth/`); `RecommendRequest`, `RecommendResponse` (in `recommendation/dto/`); `ErrorResponse` (in `common/`). Compare has no DTOs: it is a UI block built from `RecommendResponse`.

## 3. Data Model

### 3.1 SpendCategory (enum, `cards/model/SpendCategory.java`)

Six fixed values. These are the only allowed spend categories, in both the API and `cards.json`.

| Java constant | JSON value |
|---|---|
| `TRAVEL` | `travel` |
| `SHOPPING` | `shopping` |
| `DINING` | `dining` |
| `FUEL` | `fuel` |
| `GROCERIES` | `groceries` |
| `ONLINE` | `online` |

JSON values are lowercase. Parsing uses a case-sensitive `@JsonCreator` that maps these exact strings. Any other value fails validation.

### 3.2 CardProfile (`cards/model/CardProfile.java`), loaded from `cards.json`

| Field | Type | Rule |
|---|---|---|
| `cardId` | string | Unique. Example: `"CARD-001"`. |
| `provider` | string | Fictional bank name. |
| `name` | string | Fictional card name. |
| `annualFee` | integer | ≥ 0. Currency is not specified (demo). |
| `minIncome` | integer | ≥ 0. Used in the eligibility gate. |
| `spendCategoryWeights` | map `SpendCategory` → decimal 0.0–1.0 | Must include all six categories. |
| `benefits` | list of string | Benefit names, e.g. `"cashback"`. |
| `loungeAccess` | boolean | Whether the card includes lounge access. |
| `waiverThreshold` | integer or null | Annual spend needed to waive the annual fee (currency unspecified). Null means no waiver. |

`cards.json` holds exactly 8 cards from 3 fictional banks. Startup fails if the count or any required field is wrong.

### 3.3 UserPreference (`recommendation/model/UserPreference.java`)

| Field | Type | Rule |
|---|---|---|
| `income` | integer | Required. ≥ 0. |
| `monthlySpend` | integer | Required. ≥ 0. Used only by the waiver rule (annual spend = monthlySpend × 12). |
| `spendFocus` | `SpendCategory` | Required. One of the six values. |
| `feeLimit` | integer | Required. ≥ 0. |
| `wantsLounge` | boolean | Required. |
| `preferredBenefit` | string | Required. Non-blank. |

### 3.4 Waiver rule (locked)

`waiverScore = 10 if (monthlySpend * 12) >= waiverThreshold, else 0`. A null `waiverThreshold` scores 0.

### 3.5 RecommendationResult (`recommendation/model/RecommendationResult.java`)

| Field | Type | Notes |
|---|---|---|
| `cardId` | string | |
| `rank` | integer | 1, 2, or 3 in ranked output. |
| `score` | integer | 0–100. Sum of the breakdown. |
| `eligibility` | string | Always `ELIGIBLE` in ranked output. |
| `breakdown` | object | `annualFee`, `spendCategory`, `preferredBenefit`, `lounge`, `waiver`. Each an integer within its max. |
| `reasons` | list of string | Short factual reasons from the scoring rules. Created by code, not by the LLM. |
| `explanation` | string or null | Set by `ExplanationService`. Null when unavailable. |
| `explanationStatus` | string | `OK` or `UNAVAILABLE`. |

## 4. Scoring and Eligibility Rules (deterministic)

**Eligibility gate (runs first)**: a card is eligible if and only if `income >= minIncome`. Ineligible cards are dropped before scoring and never appear in any output.

**Scoring (eligible cards only)**, max 100:

| Criterion | Max | Rule |
|---|---|---|
| Annual fee fit | 20 | 20 if `annualFee <= feeLimit`, else 0. |
| Spend category match | 30 | `round(30 × spendCategoryWeights[spendFocus])`. |
| Preferred benefit | 25 | 25 if `benefits` contains `preferredBenefit` (exact match, case-sensitive), else 0. |
| Lounge requirement | 15 | If `wantsLounge` is false: 15. If true: 15 when `loungeAccess` is true, else 0. |
| Waiver achievability | 10 | `10 if (monthlySpend × 12) >= waiverThreshold`, else 0. Null threshold scores 0. |

**Ranking**: sort by `score` descending, then `cardId` ascending as the tie-break. Return the top 3 (or fewer if fewer are eligible).

**Determinism**: no randomness, no clock, no LLM. Same input and same `cards.json` always give the same output.

## 5. API Contracts

**Common conventions**:
- Base path `/api`. JSON in and out. Timestamps, if any, are ISO-8601 UTC.
- Protected routes require header `Authorization: Bearer <token>`. Public routes: `POST /api/login`, `GET /api/health`.
- Token rules (demo auth only): opaque, in-memory, 60-minute lifetime enforced server-side. No refresh flow, no signup, no database persistence. Expired or invalid tokens return `401` with `detail` = "Session expired or invalid. Sign in again."
- Error body (RFC 7807-like, see section 7):

```json
{
  "type": "about:blank",
  "title": "Validation failed",
  "status": 400,
  "detail": "One or more fields are invalid.",
  "path": "/api/recommend",
  "errors": [{ "field": "income", "message": "must be greater than or equal to 0" }]
}
```

`errors` is present only for validation failures.

### 5.1 POST /api/login (public)

Request:
```json
{ "username": "string, required, non-blank", "password": "string, required, non-blank" }
```

| Status | When | Response |
|---|---|---|
| 200 | Username and password match the demo account. | `{ "token": "string", "username": "string" }` |
| 400 | Missing or blank field. | Error body. |
| 401 | Wrong username or password. | Error body, `detail` = "Invalid username or password." |

Token: a random opaque value held in memory. Expires 60 minutes after issue; expiry is checked on every protected request. Expired tokens return `401` (section 5 conventions).

### 5.2 GET /api/cards (protected)

| Status | When | Response |
|---|---|---|
| 200 | Valid token. | `{ "cards": [CardProfile, ...] }` (all 8 cards). |
| 401 | Missing or invalid token. | Error body. |

### 5.3 POST /api/recommend (protected)

Request (`UserPreference`):
```json
{
  "income": 70000,
  "monthlySpend": 25000,
  "spendFocus": "travel",
  "feeLimit": 1000,
  "wantsLounge": true,
  "preferredBenefit": "cashback"
}
```

Validation: `income` ≥ 0, `monthlySpend` ≥ 0, `feeLimit` ≥ 0, `spendFocus` in the six values, `preferredBenefit` non-blank.

| Status | When | Response |
|---|---|---|
| 200 | Valid input. Includes the case where no card is eligible. | `{ "results": [RecommendationResult, ...] }` (0–3 items). |
| 400 | Validation fails, or the body is not valid JSON. | Error body with `errors`. |
| 401 | Missing or invalid token. | Error body. |
| 500 | Unexpected backend failure in scoring. | Error body, generic `detail`. |

**Edge-case behavior**:
- No eligible card: `200` with `"results": []`. The UI shows the empty-result message.
- LLM failure or timeout: `200` with ranked results. Each result has `explanation: null` and `explanationStatus: "UNAVAILABLE"`. Scores and ranks are unchanged.

### 5.4 Compare (UI only, no backend endpoint)

The results page shows the top 2 results from `POST /api/recommend` side by side. There is no `/api/compare` endpoint and no extra compare logic (cut for the 2-day limit).

### 5.5 GET /api/health (public)

| Status | When | Response |
|---|---|---|
| 200 | Backend is running and the card catalog loaded. | `{ "status": "UP" }` |
| 503 | Catalog or AI configuration failed to load. | `{ "status": "DOWN" }` |

## 6. Configuration (environment)

Read by `application.yml` using environment variables. Nothing is hardcoded.

| Variable | Required | Purpose |
|---|---|---|
| `AI_PROVIDER_MODE` | Yes | `google` or `anthropic`. Other values fail startup. |
| `GOOGLE_AI_STUDIO_API_KEY` | Only when `AI_PROVIDER_MODE=google` | Google provider key. Missing key fails startup with a message naming it. |
| `ANTHROPIC_API_KEY` | Only when `AI_PROVIDER_MODE=anthropic` | Anthropic provider key. Missing key fails startup with a message naming it. |
| `CHAT_MODEL` | Yes | Model name passed to the selected provider. |
| `SERVER_PORT` | No, default `8085` | Backend port. |

**Demo account (required)**: `DEMO_USERNAME` and `DEMO_PASSWORD` must be set in `.env` (see `.env.example`). There are no committed defaults. Startup fails with a named message if either is missing. The password is never logged or returned.

Frontend: no secrets. Vite proxies `/api` to `http://localhost:8085`.

## 7. Error Handling Conventions

- All errors go through `ApiExceptionHandler` and return `ErrorResponse` (section 5 shape).
- Status codes: 400 validation or malformed input, 401 auth failure, 404 unknown card, 500 unexpected error, 503 health down.
- Client-facing `detail` text is fixed and generic. It never includes stack traces, class names, keys, or the demo password.
- Full exception details are logged server-side only, and the log line never includes passwords, tokens, or API keys.
- The LLM is an optional dependency. Its failure never changes the HTTP status of `/api/recommend` (it stays 200) and never changes scores.

## 8. Local Run Strategy

- **Ports**: backend 8085, frontend 5173 (`strictPort` on Vite, so a conflict fails loudly).
- **`run.sh` (macOS/Linux) and `run.bat` (Windows)**, in order:
  1. Load `.env` into the environment if the file exists. Spring does not read `.env` by itself.
  2. Start the backend (`mvn -q -B -f backend/pom.xml spring-boot:run` or the packaged jar, per Prompt 9).
  3. Poll `GET http://localhost:8085/api/health` until it returns 200, with a timeout.
  4. Start the frontend dev server (`npm run dev` in `frontend/`).
  5. Open `http://localhost:5173` in the default browser.
  6. Print stop instructions (close the terminal or press Ctrl+C in each window).
- **Build check**: `mvn -q -B -DskipTests package` (backend) and `npm run build` (frontend).
- **Tests**: backend `mvn test`, covering at least 5 scoring scenarios, the eligibility gate, the explanation-only integration test, and controller/service tests for the core flow.

**Locked**: `run.sh` and `run.bat` load `.env` into the environment before starting any service.

## 9. Spec Coverage Check

| Spec item | Covered by |
|---|---|
| FR-001 demo sign-in | 5.1, `AuthService` |
| FR-002 profile form fields | 3.3, 5.3 |
| FR-003 server validation | 5.3, section 7 |
| FR-004 eligibility gate | section 4 |
| FR-005 weights 20/30/25/15/10 | section 4 |
| FR-006 top 3 with breakdown | 3.5, 5.3 |
| FR-007 deterministic backend | section 1 hard rule, section 4 |
| FR-008 LLM input limited | section 1 request flow |
| FR-009 safety line | `recommendation-explainer.st` (Prompt 11) |
| FR-010 provider selection and startup check | section 6 |
| FR-011 top 2 side by side on results page | 5.3 data, Prompt 13 UI |
| FR-012 loading and error states | Prompt 13 UI |
| FR-013 disclaimer | Prompt 13 `Banner`, Prompt 15 README |
| FR-014 health endpoint | 5.5 |
| FR-015 bundled 8 cards | 3.2 |
| SC-001 2-second target | No LLM in the scoring path (section 1) |
| SC-009 no secrets in output | section 7 |
