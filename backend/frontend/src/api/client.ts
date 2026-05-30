import {
  AuthResponse,
  CurrentUserResponse,
  LoginRequest,
  RecipeResult,
  RecipeSearchRequest,
} from '../types';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080';

async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
  const token = localStorage.getItem('rf_token');
  const headers = new Headers(options.headers);
  headers.set('Content-Type', 'application/json');
  if (token) {
    headers.set('Authorization', `Bearer ${token}`);
  }

  const response = await fetch(`${API_BASE_URL}${path}`, {
    ...options,
    headers,
    credentials: 'include',
  });

  if (!response.ok) {
    const message = await response.text();
    throw new Error(message || `Request failed: ${response.status}`);
  }

  if (response.status === 204) {
    return undefined as T;
  }

  return response.json() as Promise<T>;
}

export async function login(payload: LoginRequest) {
  return request<AuthResponse>('/api/auth/login', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export async function me() {
  return request<CurrentUserResponse>('/api/auth/me');
}

export async function searchRecipes(payload: RecipeSearchRequest) {
  return request<RecipeResult[]>('/api/recipes/search', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}
