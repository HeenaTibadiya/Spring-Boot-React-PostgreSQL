# Finance Auth Project Notes

This file explains the project in beginner-friendly language.

## Big Picture

This project is split into two parts:

1. `backend/`
   A Spring Boot API that handles authentication, security, JWT tokens, refresh tokens, and database access.

2. `frontend/`
   A React app that shows login/register screens, stores the logged-in user, and calls the backend API.

The main job of this project is:

- register a user
- login a user
- issue an access token
- store a refresh token in a secure cookie
- refresh expired access tokens
- logout the user

## How Spring Boot Fits Here

If you are new to Spring Boot, think of it like this:

- `controller` = receives HTTP requests
- `service` = contains business logic
- `repository` = talks to the database
- `model` = database entities / Java objects
- `config` = application setup
- `filter` = code that runs before requests reach controllers
- `dto` = request/response objects
- `exception` = custom errors and error formatting

## Request Flow Example

### Register Flow

1. Frontend sends `POST /api/auth/register`
2. `AuthController` receives the request
3. `AuthService.register()` checks whether the email already exists
4. Password is hashed with BCrypt
5. User is saved in PostgreSQL
6. Access token and refresh token are generated
7. Refresh token is saved in the database
8. Refresh token is also sent back as an HttpOnly cookie
9. Frontend stores the access token in memory and user info in localStorage

### Login Flow

1. Frontend sends `POST /api/auth/login`
2. `AuthController` calls `AuthService.login()`
3. `AuthService` loads the user by email
4. Password is checked with BCrypt
5. New access token and refresh token are created
6. Refresh token is stored in DB and cookie
7. Frontend stores access token and user info

### Protected API Flow

1. Frontend sends `Authorization: Bearer <token>`
2. `JwtAuthFilter` reads the token from the request header
3. `JwtService` validates and parses the token
4. Filter loads the user from DB and puts authentication into Spring Security context
5. Controller can now access the authenticated user

### Refresh Flow

1. Frontend gets a `401 Unauthorized`
2. Axios interceptor calls `POST /api/auth/refresh`
3. Backend reads refresh token from cookie
4. Backend validates the refresh token and rotates it
5. Backend returns a new access token
6. Frontend retries the original request with the new access token

### Logout Flow

1. Frontend calls `POST /api/auth/logout`
2. Backend reads refresh token cookie
3. Backend deletes that refresh token from DB
4. Backend clears the cookie
5. Frontend clears local auth state and redirects to login

## Backend Files

### `backend/pom.xml`
This is the Maven build file.

What it does:

- defines the project name and version
- sets Java version to 21
- adds Spring Boot, Security, JPA, PostgreSQL, Validation, Lombok, and JWT dependencies
- enables Spring Boot Maven plugin

Important idea:
This file is like the package manager configuration for the backend.

### `backend/src/main/java/com/finance/auth/FinanceAuthApplication.java`
This is the Spring Boot entry point.

What it does:

- starts the whole backend application
- bootstraps Spring configuration, beans, controllers, services, and repositories

Important idea:
Without this file, Spring Boot would not start.

### `backend/src/main/java/com/finance/auth/config/SecurityConfig.java`
This file configures Spring Security.

What it does:

- disables CSRF for this API-based app
- enables CORS for the frontend URL
- sets stateless session management
- allows unauthenticated access to register, login, and refresh endpoints
- protects all other endpoints
- adds `JwtAuthFilter` before Spring's username/password filter
- creates the BCrypt password encoder

Important idea:
This is the file that tells Spring which routes are public and which routes require a valid JWT.

### `backend/src/main/java/com/finance/auth/controller/AuthController.java`
This is the REST controller for authentication endpoints.

What it does:

- exposes `/api/auth/register`
- exposes `/api/auth/login`
- exposes `/api/auth/refresh`
- exposes `/api/auth/logout`
- exposes `/api/auth/me`
- sets and clears the refresh token cookie

Important idea:
Controllers should stay thin. They receive requests and delegate real work to services.

### `backend/src/main/java/com/finance/auth/service/AuthService.java`
This is the main business logic file for authentication.

What it does:

- checks for duplicate email during registration
- hashes passwords before saving users
- verifies passwords on login
- creates access and refresh tokens
- stores refresh tokens in the database
- rotates refresh tokens during refresh
- deletes refresh tokens during logout
- returns the current authenticated user's info

Important idea:
If you want to understand the auth rules of the app, this is one of the most important files to read.

### `backend/src/main/java/com/finance/auth/service/JwtService.java`
This file handles JWT creation and validation.

What it does:

- reads JWT secret and expiry settings from properties
- creates access tokens
- creates refresh tokens
- extracts email from a token
- validates token expiration and signature

Important idea:
`AuthService` decides when to create a token. `JwtService` knows how to create and parse it.

### `backend/src/main/java/com/finance/auth/filter/JwtAuthFilter.java`
This is a Spring Security request filter.

What it does:

- reads `Authorization` header from incoming requests
- checks whether it starts with `Bearer `
- validates token with `JwtService`
- loads the user from DB using email inside the token
- stores authenticated user in `SecurityContextHolder`

Important idea:
This is what makes protected endpoints recognize the logged-in user.

### `backend/src/main/java/com/finance/auth/model/User.java`
This is the JPA entity for the `users` table.

What it does:

- maps Java fields to DB columns
- stores name, email, password hash, role, and created time
- implements `UserDetails` so Spring Security can use it directly
- returns authorities like `ROLE_USER`

Important idea:
This file represents a real user record in the database.

### `backend/src/main/java/com/finance/auth/model/RefreshToken.java`
This is the JPA entity for the `refresh_tokens` table.

What it does:

- stores refresh token value
- links the token to a user
- stores expiry time

Important idea:
This lets the backend control refresh tokens from the server side instead of trusting only the browser cookie.

### `backend/src/main/java/com/finance/auth/repository/UserRepository.java`
This is the JPA repository for `User`.

What it does:

- provides built-in CRUD database methods
- adds `findByEmail()`
- adds `existsByEmail()`

Important idea:
A repository is the database access layer. You do not write SQL manually for basic operations here.

### `backend/src/main/java/com/finance/auth/repository/RefreshTokenRepository.java`
This is the JPA repository for refresh tokens.

What it does:

- finds refresh tokens by token string
- deletes a token by token string
- can delete all tokens for a user

Important idea:
This repository is used during refresh and logout.

### `backend/src/main/java/com/finance/auth/dto/RegisterRequest.java`
DTO for incoming register requests.

What it does:

- receives `name`, `email`, and `password`
- validates required fields
- validates email format
- validates password length

Important idea:
DTOs help keep API request shapes separate from database entities.

### `backend/src/main/java/com/finance/auth/dto/LoginRequest.java`
DTO for incoming login requests.

What it does:

- receives email and password
- validates presence and email format

### `backend/src/main/java/com/finance/auth/dto/AuthResponse.java`
DTO for successful auth responses.

What it does:

- returns access token
- returns user name
- returns user email

### `backend/src/main/java/com/finance/auth/exception/DuplicateEmailException.java`
Custom exception for duplicate registration.

What it does:

- signals that email already exists

### `backend/src/main/java/com/finance/auth/exception/InvalidTokenException.java`
Custom exception for bad or expired refresh tokens.

What it does:

- signals invalid token problems

### `backend/src/main/java/com/finance/auth/exception/GlobalExceptionHandler.java`
Global API error formatter.

What it does:

- catches custom exceptions and validation exceptions
- converts them into JSON error responses
- keeps error responses consistent

Important idea:
Instead of returning raw Java errors, this file shapes clean API responses like:

```json
{
  "error": "Email already registered",
  "status": 409
}
```

### `backend/src/main/resources/application.properties`
This is the backend configuration file.

What it does:

- sets server port
- sets PostgreSQL connection details
- enables Hibernate schema update
- enables SQL logging
- configures JWT secret and expiry times

Important note:
This file currently contains a real-looking database password and JWT secret. In a real project, these should move to environment variables.

### `backend/src/main/resources/schema.sql`
This file defines the database tables.

What it does:

- enables `pgcrypto` extension
- creates `users` table
- creates `refresh_tokens` table

Important idea:
Even though Hibernate can create/update tables, this file documents the intended schema clearly.

## Frontend Files

### `frontend/.env`
Frontend environment variables.

What it does:

- sets `VITE_API_BASE_URL`
- tells the React app where the backend API is running

### `frontend/src/main.jsx`
Frontend entry point.

What it does:

- mounts React into the HTML page
- wraps the app with `BrowserRouter`

### `frontend/src/App.jsx`
Main routing file.

What it does:

- defines app routes
- redirects `/` to `/login`
- protects `/dashboard`
- initializes auth state on app load

Important idea:
This is the central route map of the frontend.

### `frontend/src/api/axios.js`
Central Axios instance.

What it does:

- sets base API URL
- enables cookies with `withCredentials: true`
- attaches access token to outgoing requests
- intercepts `401` responses
- automatically calls refresh endpoint
- retries failed requests after refreshing access token
- redirects to login if refresh fails

Important idea:
This file makes token refresh automatic for the frontend.

### `frontend/src/store/authStore.js`
Zustand auth store.

What it does:

- keeps access token in memory
- keeps user object in state
- persists user object in localStorage
- clears state on logout
- restores session on reload by calling refresh and then `/me`

Important idea:
This is the frontend's source of truth for login state.

### `frontend/src/components/PrivateRoute.jsx`
Protected route wrapper.

What it does:

- checks whether user is authenticated
- redirects to login if not authenticated
- renders the app header and the protected page if authenticated

### `frontend/src/components/Header.jsx`
Top navigation bar for authenticated screens.

What it does:

- shows app name on the left
- shows user initials inside a circular avatar button
- opens a dropdown when avatar is clicked
- shows user name and email
- calls logout API
- clears auth state and redirects to login

### `frontend/src/pages/LoginPage.jsx`
Login screen.

What it does:

- collects email and password
- calls `/api/auth/login`
- stores access token and user in Zustand
- shows loading state and error messages

### `frontend/src/pages/RegisterPage.jsx`
Registration screen.

What it does:

- collects name, email, password, confirm password
- validates fields on client side
- calls `/api/auth/register`
- stores auth result on success
- redirects to dashboard after registration

### `frontend/src/index.css`
Global Tailwind CSS entry.

What it does:

- loads Tailwind base/components/utilities
- sets default font
- applies app-wide background and text color

## Other Important Files

### `docker-compose.yml`
Starts PostgreSQL in Docker.

Use this if you do not want to use a manually installed PostgreSQL server.

### `README.md`
Quick project setup instructions.

Use this when you want to run the project.

## Beginner Tips For Reading This Project

If you want to learn this project step by step, read files in this order:

1. `backend/src/main/java/com/finance/auth/FinanceAuthApplication.java`
2. `backend/src/main/java/com/finance/auth/controller/AuthController.java`
3. `backend/src/main/java/com/finance/auth/service/AuthService.java`
4. `backend/src/main/java/com/finance/auth/service/JwtService.java`
5. `backend/src/main/java/com/finance/auth/config/SecurityConfig.java`
6. `backend/src/main/java/com/finance/auth/filter/JwtAuthFilter.java`
7. `backend/src/main/java/com/finance/auth/model/User.java`
8. `backend/src/main/java/com/finance/auth/repository/UserRepository.java`
9. `frontend/src/App.jsx`
10. `frontend/src/store/authStore.js`
11. `frontend/src/api/axios.js`
12. `frontend/src/pages/LoginPage.jsx`
13. `frontend/src/pages/RegisterPage.jsx`
14. `frontend/src/components/Header.jsx`

## Simple Mental Model

Use this mental model while reading the backend:

- Controller = receives request
- Service = decides what should happen
- Repository = reads/writes DB
- Filter = checks token before request reaches controller
- DTO = request/response shape
- Entity = database table as a Java class

Use this mental model while reading the frontend:

- Page = screen the user sees
- Store = app state
- Axios = API communication
- PrivateRoute = route protection
- Header = logged-in navigation UI

## One Improvement To Make Later

When you are more comfortable with Spring Boot, consider these upgrades:

1. Move secrets from `application.properties` to environment variables
2. Add unit tests for `AuthService`
3. Add integration tests for auth endpoints
4. Add logout for all devices using `deleteAllByUser`
5. Add email verification and password reset
