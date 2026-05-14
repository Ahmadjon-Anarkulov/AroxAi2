# AroxAI

Премиум веб-интерфейс чата **AroxAI** с бэкендом на **Spring Boot (Java 21)** и потоковой генерацией через **Anthropic Claude API (SSE)**.

## Быстрый старт

1. Получите API-ключ Anthropic и задайте переменную окружения:

```bash
export ANTHROPIC_API_KEY="sk-ant-..."
```

На Windows (PowerShell):

```powershell
$env:ANTHROPIC_API_KEY="sk-ant-..."
```

2. Запуск бэкенда (из каталога `backend`):

```bash
cd backend
./mvnw spring-boot:run
```

На Windows при необходимости используйте `mvnw.cmd spring-boot:run`.

3. Откройте в браузере: [http://localhost:8080](http://localhost:8080)

Файл `frontend/index.html` при сборке копируется в `target/classes/static` через Maven (`copy-resources`), поэтому интерфейс всегда отдаётся с того же порта, что и API.

## Конфигурация

Основные параметры — в `backend/src/main/resources/application.yml`:

- `aroxai.anthropic.api-key` — ключ (или `ANTHROPIC_API_KEY`)
- `aroxai.models` — список разрешённых моделей и подписи в UI
- `aroxai.chat.default-model`, `default-max-tokens`, `default-temperature`
- `aroxai.rate-limit.requests-per-minute` — простой лимит по IP / `X-Forwarded-For`

Если выбранная по умолчанию модель недоступна для вашего аккаунта, измените `default-model` и список `models` на актуальные идентификаторы из [документации Anthropic](https://docs.anthropic.com/en/api/models-list).

## API

| Метод | Путь | Описание |
|--------|------|-----------|
| `POST` | `/api/chat/stream` | SSE-поток ответа (`event: delta`, `done`, `error`) |
| `POST` | `/api/chat/title` | JSON `{ "title": "..." }` для авто-названия чата |
| `GET` | `/api/models` | Список моделей из конфигурации |

Тело стрима: JSON с полями `messages` (`role`: `user` \| `assistant`, `content`), опционально `model`, `temperature`, `maxTokens`, `system`.

## Стек

- **Backend:** Spring Boot 3.4+, Java 21, `java.net.http.HttpClient`, `SseEmitter`
- **Frontend:** один `index.html` (Marked, DOMPurify, KaTeX, Highlight.js), LocalStorage, fetch + SSE-разбор

## Лицензия

Проект создан как демонстрационный шаблон; при необходимости добавьте свою лицензию.
