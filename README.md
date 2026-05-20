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
- `GEMINI_API_URL`: Full Gemini HTTP endpoint (example: `https://.../v1/models/XYZ:predict`)
- `AI_PROVIDER`: `openai` or `gemini` (defaults to `openai`)

The frontend includes a provider selector, and the backend saves each prompt/result to PostgreSQL. You can also specify the provider per-request by sending JSON `{ "prompt": "...", "provider": "gemini" }` to `/api/ai`.

## Chat history logging

To preserve chat history in the repository so it is available after cloning elsewhere, add your conversation notes to `CHAT_HISTORY.md` and commit them.

You can use the helper scripts:

- PowerShell: `./scripts/log-chat.ps1 -Message "Your chat text here"`
- Shell: `./scripts/log-chat.sh "Your chat text here"`

This will append the entry to `CHAT_HISTORY.md` with a timestamp.

# TV-IT
