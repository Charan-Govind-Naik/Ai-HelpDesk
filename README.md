# AI Help Desk

A full-stack IT help desk. Users raise tickets, a local AI model suggests a category, priority and reply, and an agent reviews it before sending.

## Features
- User, agent and admin roles with JWT login
- AI triage and draft replies that run in the background (Ollama)
- Ticket comments, search, filters and dashboard charts
- Dark mode
- Login attempt limit and API tests

## Tech stack
React, Vite, Java, Spring Boot, Spring Security, Spring Data JPA, MySQL, Ollama (llama3.2:1b)

## Screenshots (sample data)
![Login](screenshots/login.png)
![Dashboard](screenshots/dashboard.png)
![Tickets](screenshots/tickets.png)
![Dark mode](screenshots/dark.png)

## Run locally (Mac)
Needs JDK 17+, Maven, MySQL, Node.js and Ollama.

```
brew services start mysql
brew services start ollama
ollama pull llama3.2:1b
```

Backend:
```
cd backend
export DB_PASSWORD='your-mysql-password'
export JWT_SECRET="$(openssl rand -hex 32)"
export ADMIN_PASSWORD='choose-8-or-more'
export AGENT_PASSWORD='choose-8-or-more'
mvn spring-boot:run
```

Frontend (new terminal):
```
cd frontend
npm install
npm run dev
```

Open http://localhost:5173. Log in as `admin` or `agent` with the passwords you chose, or create a user account.

## Tests
```
cd backend
mvn test
```

## Limitations
No HTTPS or pagination yet. AI suggestions can be wrong, so an agent reviews them.
