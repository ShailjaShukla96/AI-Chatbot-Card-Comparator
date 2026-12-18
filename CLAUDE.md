# CLAUDE.md - Implementation Guardrails (AI Credit Card Recommender, Demo)

## 1) Scope lock
- In scope: login, profile form, deterministic ranking, AI explanation, compare top 2, localhost run scripts.
- Out of scope: payment integrations, real-time bank APIs, admin portal, production auth complexity.

## 2) Architecture lock
- Ranking and eligibility are backend deterministic logic only.
- The LLM can only explain results. It cannot alter scores or rank order.

## 3) Security/data lock
- Demo dataset only.
- Secrets server-side only.
- No secrets in logs.

## 4) Execution lock
- Implement step-by-step. Validate each step before moving on.
- Keep code simple and readable. Avoid speculative features.
