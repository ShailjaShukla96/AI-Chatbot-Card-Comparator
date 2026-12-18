# AI Credit Card Recommender (Demo)

Demo only. Not financial advice.

Demo auth only, not production auth. Sessions expire after 60 minutes. Cards are fictional.

## Prerequisites

- Java 21 and Maven 3.9+ (`java -version`, `mvn -v`)
- Node.js 22+ and npm (`node -v`, `npm -v`)
- An API key for one LLM provider: Google AI Studio or Anthropic

## Demo data note

All cards are fictional. Card names, banks, tiers, annual fees, lounge visit counts, reward points per ₹100, and waiver thresholds are invented demo values for this training project. Amounts are in Indian rupees (₹). They are not real product terms.

## Env setup

1. Copy the template: `cp .env.example .env` (Windows: `copy .env.example .env`).
2. Fill in `.env`. Never commit it.
   - `AI_PROVIDER_MODE`: `google` or `anthropic`
   - `CHAT_MODEL`: the model name for that provider
   - the matching API key: `GOOGLE_AI_STUDIO_API_KEY` or `ANTHROPIC_API_KEY`
   - `DEMO_USERNAME` and `DEMO_PASSWORD`: the demo sign-in (required, no defaults)
3. Startup stops with a message naming any missing variable.

## Run commands

- macOS/Linux: `chmod +x run.sh && ./run.sh`
- Windows: `run.bat`

Both scripts load `.env`, start the backend on port 8085, wait for `/api/health`, start the frontend on port 5173, and open the browser. Press Ctrl+C (or close the windows on Windows) to stop.

## Test commands

- Backend: `cd backend && mvn test`
- Frontend: `cd frontend && npm test` and `npm run build`

## Demo steps

1. Start the app with `./run.sh` or `run.bat`.
2. Open http://localhost:5173 and sign in with `DEMO_USERNAME` and `DEMO_PASSWORD`.
3. The profile form starts empty. Click **Load demo values** to fill in the sample profile (income ₹70,000, monthly spend ₹25,000, travel, fee limit ₹1,000, airport lounge required, cashback).
4. Click **Get recommendations**.
5. Expected result (deterministic scores):

   | Rank | Card | Bank · tier | Score |
   |---|---|---|---|
   | 1 | Harbor Journey | Harbor Credit · Premium | 94 / 100 |
   | 2 | Alder Voyager | Alder Bank · Premium | 72 / 100 |
   | 3 | Harbor Dine | Harbor Credit · Standard | 67 / 100 |

6. Each card shows plain-language reasons, its lounge and reward benefits, and an explanation. The comparison of the top 2 has a one-line recommendation. The disclaimer is always visible.

Explanations come from Google when the key, model, and quota allow it. If the call fails, each card shows a standard explanation built from its reasons. The ranking does not change either way.

## Troubleshooting

- **"Missing .env"**: copy `.env.example` to `.env` and fill it in.
- **Startup names a missing variable**: set that variable in `.env` and start again.
- **Backend not ready**: check the backend log (path printed by `run.sh`), or the backend window on Windows.
- **Port 8085 or 5173 in use**: stop the other process, then start again. Ports are fixed.
- **"Session expired. Sign in again."**: the 60-minute demo session ended. Sign in again.
- **"Standard explanation (AI unavailable)"**: the Google call failed. The backend log shows the redacted provider error (look for `LLM explanation failed`). A `429` means the quota is used up. Wait for it to reset or use another key. A `404` means `CHAT_MODEL` is retired or wrong.
- **Windows run not yet verified**: `run.bat` is written but has not been run on Windows.

## GitHub MCP setup (optional, local only)

1. Create a GitHub personal access token (PAT).
2. Set it as an environment variable, never in a tracked file:
   - macOS/Linux: `export GITHUB_PAT=<your-token>`
   - Windows PowerShell: `$env:GITHUB_PAT = "<your-token>"`
3. Copy the template to a local, git-ignored file:
   - macOS/Linux: `cp .mcp.json.example .mcp.json`
   - Windows PowerShell: `Copy-Item .mcp.json.example .mcp.json`
4. `.mcp.json` is in `.gitignore`. Do not commit it.
