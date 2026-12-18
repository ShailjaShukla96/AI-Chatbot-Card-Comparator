# Feature Specification: AI Credit Card Recommender (Demo)

**Feature Branch**: N/A (project is not a git repository)

**Created**: 2026-12-12

**Status**: Draft

**Input**: User description: "AI Credit Card Recommender (Demo)" from Project_PLaybook.txt, Prompt 6

**Governed by**: [.specify/memory/constitution.md](../../.specify/memory/constitution.md) and [CLAUDE.md](../../CLAUDE.md)

## Persona

**Student demo user**: a university student who wants to know which of a small set of fictional credit cards fits their income, spending, and preferences. This is a demo for learning and presentation. It is not a financial product.

## Core User Journey

1. The user opens the app on localhost and signs in with the single demo account.
2. The user fills in the profile form: income, monthly spend, spend focus, fee limit, lounge requirement, and preferred benefit.
3. The user submits the form.
4. The app shows the top 3 ranked cards, each with its score, score breakdown, and an AI-written explanation.
5. The results page shows the top 2 cards side by side for comparison.
6. The results page shows the demo disclaimer throughout.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Sign in to the demo (Priority: P1)

The user signs in with the demo account before using any other feature.

**Why this priority**: Every other flow requires sign-in. Without it, nothing else can be tested.

**Independent Test**: Sign in with valid demo credentials and confirm the profile form appears. Sign in with invalid credentials and confirm an error appears and no profile form is shown.

**Acceptance Scenarios**:

1. **Given** the app is open, **When** the user submits valid demo credentials, **Then** the profile form is shown.
2. **Given** the app is open, **When** the user submits invalid credentials, **Then** an error message is shown and the profile form is not shown.

---

### User Story 2 - Get ranked, eligible card recommendations (Priority: P1)

The user submits a profile and receives the top 3 eligible cards, ranked by a deterministic score.

**Why this priority**: This is the core value of the demo.

**Independent Test**: Submit the sample profile from the playbook (income 70000, spend focus travel, fee limit 1000, lounge required yes, preferred benefit cashback). Confirm 3 cards are returned in descending score order, with a score breakdown for each.

**Acceptance Scenarios**:

1. **Given** a signed-in user, **When** the user submits a valid profile, **Then** the app shows exactly 3 ranked cards (or fewer, if fewer than 3 cards are eligible) in descending score order.
2. **Given** a profile whose income is below a card's minimum income, **When** the user submits it, **Then** that card does not appear in the ranked results.
3. **Given** a valid profile, **When** the user submits it twice with the same card data, **Then** both responses have identical scores and rank order.

---

### User Story 3 - Read AI explanations for the top cards (Priority: P2)

The user reads a short explanation under each recommended card. The explanation describes the result but does not change it.

**Why this priority**: It adds the AI element of the demo, but the ranking is valid without it.

**Independent Test**: Submit a valid profile and confirm each of the top 3 cards has a non-empty explanation. Confirm the scores and rank order match the result without the explanation.

**Acceptance Scenarios**:

1. **Given** a ranked result, **When** the results are shown, **Then** each recommended card has an explanation under it.
2. **Given** the LLM call fails, **When** the results are requested, **Then** the ranked cards still appear with scores, and the UI shows an error state for the explanation.

---

### User Story 4 - Compare the top 2 cards (Priority: P3)

The user compares the top 2 recommended cards side by side.

**Why this priority**: It helps the user decide between the two best options. It is useful but optional for the core flow.

**Independent Test**: From a ranked result, open the compare view and confirm both cards show their name, score, score breakdown, and key attributes.

**Acceptance Scenarios**:

1. **Given** a ranked result with at least 2 cards, **When** the user opens compare, **Then** the top 2 cards are shown side by side with their scores.

---

### Edge Cases

- What happens when no card is eligible? The app shows an empty-result message, not an error and not an ineligible card.
- What happens when the profile form is submitted with a missing or invalid field? The API rejects it with a validation error and the UI shows which field is wrong. No stack trace is shown.
- What happens when the backend is not running? The frontend shows an error state, not a blank page.
- What happens when the selected AI provider key is missing? The backend fails at startup with a clear message naming the missing key. It does not start in a half-working state.
- What happens when the LLM returns text that conflicts with the ranking? The ranking is unchanged. The explanation text is the only LLM output shown.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: System MUST let a user sign in with the single in-memory demo account and reject any other credentials. The session lasts 60 minutes, enforced server-side. Expired or invalid sessions return 401 with a safe message. Demo auth only; not production auth.
- **FR-002**: System MUST show a profile form that collects income, monthly spend, spend focus (travel, shopping, dining, fuel, groceries, or online), fee limit, lounge requirement (yes/no), and preferred benefit.
- **FR-003**: System MUST validate profile input on the server and return a structured error for invalid input.
- **FR-004**: System MUST apply an eligibility gate before scoring. Cards that fail the gate MUST NOT appear in any ranked output.
- **FR-005**: System MUST score only eligible cards using these weights, for a maximum of 100 points: annual fee fit (20), spend category match (30), preferred benefit (25), lounge requirement (15), waiver achievability (10).
- **FR-006**: System MUST return the top 3 eligible cards in descending score order, each with its score breakdown.
- **FR-007**: System MUST compute eligibility, scores, and rank order in backend deterministic code only. The LLM MUST NOT be called to compute any of these.
- **FR-008**: System MUST send the LLM only the user profile, the top 3 cards, and the score breakdown, and request a concise explanation per card.
- **FR-009**: System MUST include the safety line "Demo recommendation only, not financial advice." in the explanation output.
- **FR-010**: System MUST let the user choose the LLM provider (Google or Anthropic) via configuration, and fail startup with a clear message if the selected provider's key is missing.
- **FR-011**: System MUST show the top 2 ranked cards side by side on the results page.
- **FR-012**: System MUST show loading and error states in the UI for login, recommendation, explanation, and compare requests.
- **FR-013**: System MUST show the demo disclaimer on the results page and in the README.
- **FR-014**: System MUST expose a health check endpoint that reports whether the backend is ready.
- **FR-015**: System MUST load all card data from a bundled JSON file of 8 fictional cards from 3 fictional banks.

### Key Entities *(include if feature involves data)*

- **CardProfile**: One fictional credit card. Attributes: card ID, provider (bank), annual fee, minimum income, spend category weights, benefits, lounge access, and waiver threshold (annual spend).
- **UserPreference**: The user's input. Attributes: income, monthly spend, spend focus, fee limit, lounge requirement, and preferred benefit.
- **RecommendationResult**: One ranked card. Attributes: card ID, score, eligibility status, reasons, and AI explanation (empty or error if unavailable).

The full field types and API schemas are defined in the plan (Prompt 7), not here.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Submitting the profile returns ranked cards within 2 seconds, measured without LLM latency.
- **SC-002**: 0 ineligible cards appear in ranked output across the test profiles.
- **SC-003**: Every recommended card has a non-empty explanation, or a visible error state if the LLM call fails.
- **SC-004**: The results page shows the top 2 cards side by side for any result with at least 2 eligible cards.
- **SC-005**: The disclaimer is visible on the results page in every result state.
- **SC-006**: Repeated submissions with the same profile return identical scores and rank order.
- **SC-007**: Scores and rank order are the same with the LLM enabled and with it disabled.
- **SC-008**: Startup with a missing provider key fails with a message naming the missing key.
- **SC-009**: No API key or token appears in any API response, error payload, or log line, checked by test.

## Non-Functional Constraints

- **Localhost only**: backend on port 8085 and frontend on port 5173, started by `run.sh` or `run.bat`.
- **Speed**: see SC-001. LLM latency is excluded from this target.
- **Reliability**: the ranking must work when the LLM is unavailable.
- **Data**: fictional demo data only. No real bank or card data.
- **Security**: secrets are server-side environment variables only. Client errors contain no stack traces or secrets.

## In Scope

- Demo sign-in (single in-memory account)
- Profile form
- Deterministic eligibility and ranking (8 fictional cards, 3 banks)
- AI explanation of the top 3 results (explanation only)
- Side-by-side comparison of the top 2 cards on the results page
- Localhost run scripts (`run.sh`, `run.bat`)

## Out of Scope

- Payment integrations
- Real-time bank APIs
- Admin portal
- Production authentication (password hashing, account registration, password reset, sessions across devices, token refresh, persisted tokens)
- Cloud deployment (optional Prompt 16 only if an evaluator asks)
- Any card data other than the 8 bundled fictional cards

## Assumptions

- Demo credentials are one account, read from backend configuration and environment variables (`DEMO_USERNAME`, `DEMO_PASSWORD`). They are required in `.env`, with no committed defaults.
- The spend focus field is one of six fixed categories: travel, shopping, dining, fuel, groceries, online. The same six keys are used in `cards.json`.
- The fee-limit and waiver formulas are defined in the plan, not here.
- The user has Java 21, Maven, Node, and a browser available for the localhost run.
