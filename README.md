# React + Spring Boot + PostgreSQL + OpenAI/Gemini

Minimal starter project scaffold.

Run with Docker Compose (recommended):

```bash
cd react-spring-ai-app
docker-compose up --build
```

- Frontend: http://localhost:3000
- Backend: http://localhost:8080

Set environment variables for AI providers in the backend service:

- `OPENAI_API_KEY`: API key for OpenAI (optional if using Gemini)
- `GEMINI_API_KEY`: API key for Gemini (optional)
- `GEMINI_API_URL`: Full Gemini HTTP endpoint (example: `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent`)
- `AI_PROVIDER`: `openai` or `gemini` (defaults to `openai`)

Copy `.env.example` to `.env`, then put your real keys in `.env`. Do not commit `.env` or any file containing real API keys.

`.env` and `.env.*` are ignored by Git. Only `.env.example` should be committed, and it must contain placeholders instead of real secrets.

Do not wrap keys in quotes in `.env`; the backend will clean quoted values, but raw values are recommended.

The frontend includes a provider selector, and the backend saves each prompt/result to PostgreSQL. You can also specify the provider per-request by sending JSON `{ "prompt": "...", "provider": "gemini" }` to `/api/ai`.

## Chat history logging

To preserve chat history in the repository so it is available after cloning elsewhere, add your conversation notes to `CHAT_HISTORY.md` and commit them.

You can use the helper scripts:

- PowerShell: `./scripts/log-chat.ps1 -Message "Your chat text here"`
- Shell: `./scripts/log-chat.sh "Your chat text here"`

This will append the entry to `CHAT_HISTORY.md` with a timestamp.

# TV-IT
