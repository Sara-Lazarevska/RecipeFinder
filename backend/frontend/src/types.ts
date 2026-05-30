export type Role = 'ROLE_USER' | 'ROLE_ADMIN';

export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  username: string;
  roles: Role[];
  expiresInSeconds: number;
}

export interface CurrentUserResponse {
  username: string;
  roles: Role[];
  authenticated: boolean;
}

export interface LoginRequest {
  username: string;
  password: string;
}

export interface RecipeSearchRequest {
  query?: string;
  diet?: string;
  ingredients?: string[];
  availableIngredients?: string[];
  maxResults?: number;
}

export interface RecipeResult {
  externalId?: string;
  title: string;
  sourceName?: string;
  sourceUrl?: string;
  imageUrl?: string;
  readyInMinutes?: number;
  diets?: string[];
  ingredients?: string[];
  missingIngredients?: string[];
}

export interface ShoppingListItem {
  id?: number;
  ingredientText: string;
  sourceMeal?: string;
  checked: boolean;
}

export interface ShoppingList {
  id?: number;
  generatedAt: string;
  items: ShoppingListItem[];
}
