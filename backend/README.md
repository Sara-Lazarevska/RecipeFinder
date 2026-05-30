# Recipe Finder Backend

Spring Boot backend for recipe search with JWT auth.

## What works

- Search recipes through a provider-agnostic service
- Uses Spoonacular when API key is present
- Uses TheMealDB as an additional development-friendly provider
- JWT login and current-user endpoint

## Local run

This backend is configured to boot against H2 in-memory storage so it can run on a basic local setup.

> Verified in this workspace with the Java 8 terminal JDK; IntelliJ can still use JDK 17 if you prefer.

### Using Docker + Postgres (recommended for local development)

1. Copy the example env file and edit the values if needed:

   ```bash
   cp .env.example .env
   # Edit .env to set SPOONACULAR_API_KEY and any DB values you want.
   ```

2. Start Postgres with docker-compose:

   ```bash
   docker-compose up -d db
   ```

3. Run the Spring Boot app:

   ```bash
   mvn spring-boot:run
   ```

If you prefer the in-memory H2 database for quick testing, no changes are needed.

### Endpoints

- `POST /api/auth/login`
- `GET /api/auth/me`
- `POST /api/recipes/search`

## Authentication

The backend uses JWT bearer tokens.

### Seeded test users

These are created automatically on startup if they do not already exist:

- `demo` / `demo123` — `USER`
- `planner` / `planner123` — `USER`
- `admin` / `admin123` — `ADMIN`

To call protected endpoints from Postman, log in first and send the returned token as:

`Authorization: Bearer <token>`

## Notes

- Spoonacular key property: `recipefinder.providers.spoonacular.api-key`
- The build targets Spring Boot 2.7.x and Java 8.
