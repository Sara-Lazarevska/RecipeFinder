# Recipe Finder Frontend

A React + Vite frontend for recipe search, saved meals, and local shopping lists.

## What it includes

- JWT login against the Spring Boot backend
- Ingredient-based recipe search
- Saved meals page
- Shopping lists page generated from recipes
- Shared nav, protected routes, loading, and error UI

## Backend endpoints used

- `POST /api/auth/login`
- `GET /api/auth/me`
- `POST /api/recipes/search`

## How React works here

- React renders the UI from components.
- `App.tsx` defines routes.
- `AuthContext` keeps the JWT and current user in state.
- Recipe pages call the backend through `src/api/client.ts`.
- Saved recipes and shopping lists are persisted in localStorage.

## Run locally

1. Install dependencies:
   `npm install`
2. Start the dev server:
   `npm run dev`
3. Make sure the backend is running on `http://localhost:8080`

Optional environment variable:

- `VITE_API_BASE_URL` — override the backend URL if needed
