# Finance Auth Flow

For a beginner-friendly explanation of what each file does, see `README_NOTES.md`.

Full-stack login and registration flow using:

- Frontend: React (Vite), Zustand, Axios, React Router v6, Tailwind CSS
- Backend: Spring Boot 3, Spring Security, Spring Data JPA
- Database: PostgreSQL

## Prerequisites

- Java 21
- Node.js 18+
- Docker

## Run Steps

1. Start PostgreSQL:
   - `docker compose up -d`
2. Start backend:
   - `cd backend`
   - `mvn spring-boot:run`
3. Start frontend:
   - `cd frontend`
   - `npm install`
   - `npm run dev`
4. Open app:
   - http://localhost:5173

## Notes

- Backend runs on `http://localhost:8080`
- Frontend API base URL is configured in `frontend/.env`
- Refresh token is stored in HttpOnly cookie with strict security attributes
- Access token is kept in memory (Zustand) and refreshed automatically on 401
