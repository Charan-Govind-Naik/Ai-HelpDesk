# AI Help Desk
React, Java 17, Spring Boot, Spring Security, MySQL, Ollama

## Run (Mac, three terminals)
1. AI: `brew install ollama node`, then `brew services start ollama` and `ollama pull llama3.2:1b`
2. Backend: `cd backend`, `export DB_PASSWORD=yourpassword`, `mvn spring-boot:run`
3. Frontend: `cd frontend`, `npm install`, `npm run dev`, open http://localhost:5173

 Before starting the backend, also export JWT_SECRET (32+ characters), ADMIN_PASSWORD and AGENT_PASSWORD (8+). Logins are admin and agent. Users sign up.

## Tests
`cd backend && mvn test`
## API docs
http://localhost:8080/swagger-ui.html
## Docker (needs Docker Desktop; Ollama runs on the Mac)
`export DB_PASSWORD=yourpassword && docker compose up --build`, then open http://localhost:3000
