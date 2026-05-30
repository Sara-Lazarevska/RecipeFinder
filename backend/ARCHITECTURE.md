# Recipe Finder & Meal Planner — Architecture & Implementation Guide

## Overview

This is a Spring Boot backend that powers a recipe-finding and weekly meal-planning application. The app lets users search for recipes, organize them into weekly plans, and automatically generate shopping lists.

---

## What the App Has

### 1. **Recipe Search Engine**
Users can search recipes by:
- Free-text query (e.g., "chicken bowl")
- Diet type (e.g., "vegetarian", "keto")
- Available ingredients they already have at home
- Preferred ingredients

**Status**: Fully implemented with provider fallback

### 2. **Weekly Meal Planning**
Users can:
- Create a weekly meal plan by dragging recipes into day/meal slots
- Assign recipes to specific days (Monday–Sunday) and meal types (breakfast, lunch, dinner)
- Add serving sizes and custom notes
- Persist the entire week to the database

**Status**: Data model & API endpoints ready; React UI deferred

### 3. **Shopping List Generation**
The app automatically:
- Extracts all ingredients from a saved weekly meal plan
- Deduplicates identical ingredients (e.g., "tomato" appears in two recipes → one line item)
- Tags each ingredient with which meal it came from
- Persists a snapshot of the shopping list for later reference

**Status**: Fully implemented with deduplication logic

### 4. **Multi-Provider Recipe Search**
The backend can fetch recipes from:
- **Spoonacular API** (if configured with an API key)
- **Starter Recipe Catalog** (built-in fallback with 3 sample recipes)

All providers return normalized recipe data so the frontend doesn't know which API was used.

**Status**: Abstraction layer complete; adapters ready for Spoonacular and a local starter catalog

---

## How It's Achieved

### Architecture Layers

```
┌─────────────────────────────────────────┐
│   REST Controllers                      │
│  (RecipeController, MealPlanController) │
└──────────────┬──────────────────────────┘
               │
┌──────────────▼──────────────────────────┐
│   Business Logic (Services)             │
│ (RecipeSearchService, MealPlanService,  │
│  ShoppingListService)                   │
└──────────────┬──────────────────────────┘
               │
┌──────────────▼──────────────────────────┐
│   Data Access (JPA Repositories)        │
│ (MealPlanRepository, ShoppingListRepo)  │
└──────────────┬──────────────────────────┘
               │
┌──────────────▼──────────────────────────┐
│   Database (H2 in-memory or PostgreSQL) │
└─────────────────────────────────────────┘
```

### 1. **Recipe Search** — How It Works

**File**: `RecipeSearchService.java`

```java
public List<RecipeResult> search(RecipeSearchRequest request) {
    // Step 1: Fetch from all configured providers
    List<RecipeResult> recipes = new ArrayList<>();
    for (RecipeProviderClient provider : providers) {
        if (provider.isConfigured()) {
            recipes.addAll(provider.search(request));
        }
    }
    
    // Step 2: If no results, fall back to starter catalog
    if (recipes.isEmpty()) {
        recipes.addAll(starterRecipeCatalog.allRecipes());
    }
    
    // Step 3: Filter by query, diet, and available ingredients
    // Step 4: Compute missing ingredients for each recipe
    // Step 5: Sort by cook time and return
}
```

**Provider Abstraction** (`RecipeProviderClient` interface):
- Each provider (Spoonacular) implements the same interface
- The service doesn't know which provider it's using
- Easy to add new providers without changing the search logic

**Adapters**:
- `SpoonacularRecipeClient` — Maps Spoonacular JSON to `RecipeResult` DTO
- `StarterRecipeCatalog` — Returns 3 hardcoded recipes (Mediterranean Chickpea Bowl, Garlic Lemon Salmon, Overnight Oats)

**Result**: Users always get recipe results, even if API keys are missing.

---

### 2. **Meal Plan Persistence** — How It Works

**Entities Involved**:

1. **`MealPlan`** (root entity)
   - `weekStartDate` — What week this plan is for
   - `title` — Auto-generated title like "Weekly plan starting 2026-05-25"
   - `createdAt` — Timestamp for audit trail
   - `days` — List of `MealPlanDay` children (one-to-many)

2. **`MealPlanDay`** (child of MealPlan)
   - `dayOfWeek` — "MONDAY", "TUESDAY", etc.
   - `items` — List of `MealPlanItem` children (one-to-many)

3. **`MealPlanItem`** (child of MealPlanDay)
   - `mealType` — "breakfast", "lunch", "dinner"
   - `recipeTitle` — Name of the recipe
   - `recipeSourceUrl` — Link back to original recipe
   - `servings` — How many people this recipe feeds
   - `ingredients` — List of ingredient strings (stored in a separate join table)
   - `notes` — User's custom notes

**How Saving Works** (in `MealPlanService.saveWeeklyPlan()`):

```
React UI sends:
{
  "weekStartDate": "2026-05-25",
  "days": [
    {
      "dayOfWeek": "MONDAY",
      "items": [
        {
          "mealType": "Dinner",
          "recipeTitle": "Garlic Lemon Salmon",
          "ingredients": ["salmon", "garlic", "lemon"],
          "servings": 2
        }
      ]
    }
  ]
}

↓ (MealPlanService builds nested objects)

MealPlan.builder()
  .weekStartDate(request.getWeekStartDate())
  .title("Weekly plan starting 2026-05-25")
  .build()

  ↓ (adds MealPlanDay)
  
  mealPlan.addDay(
    MealPlanDay.builder().dayOfWeek("MONDAY")
      ↓ (adds MealPlanItem)
      .addItem(
        MealPlanItem.builder()
          .mealType("Dinner")
          .recipeTitle("Garlic Lemon Salmon")
          .ingredients(["salmon", "garlic", "lemon"])
          .servings(2)
          .build()
      )
      .build()
  )

  ↓ (Hibernate persists everything to the database)

  Database tables:
  - meal_plans (1 row)
  - meal_plan_days (7 rows, one per day)
  - meal_plan_items (N rows)
  - meal_plan_item_ingredients (N rows, one per ingredient)
```

**Result**: A single POST request creates a complete weekly plan with cascade persistence.

---

### 3. **Shopping List Generation** — How It Works

**File**: `ShoppingListService.java`

When you call `POST /api/meal-plans/{mealPlanId}/shopping-list`:

```java
public ShoppingList generateForMealPlan(Long mealPlanId) {
    // Step 1: Load the saved MealPlan from the database
    MealPlan mealPlan = mealPlanRepository.findById(mealPlanId);
    
    // Step 2: Create a new ShoppingList entity
    ShoppingList shoppingList = ShoppingList.builder()
        .mealPlan(mealPlan)
        .generatedAt(LocalDateTime.now())
        .build();
    
    // Step 3: Iterate through all days → items → ingredients
    Map<String, ShoppingListItem> uniqueItems = new LinkedHashMap<>();
    
    for (MealPlanDay day : mealPlan.getDays()) {
        for (MealPlanItem item : day.getItems()) {
            for (String ingredient : item.getIngredients()) {
                String key = normalize(ingredient); // "Tomato" → "tomato"
                
                if (!uniqueItems.containsKey(key)) {
                    // First time seeing this ingredient
                    uniqueItems.put(key, ShoppingListItem.builder()
                        .ingredientText(ingredient)
                        .sourceMeal(item.getMealType() + ": " + item.getRecipeTitle())
                        .checked(false)
                        .build());
                }
            }
        }
    }
    
    // Step 4: Add all unique items to the ShoppingList
    for (ShoppingListItem item : uniqueItems.values()) {
        shoppingList.addItem(item);
    }
    
    // Step 5: Save the snapshot to the database
    return shoppingListRepository.save(shoppingList);
}
```

**Example**:
```
Input MealPlan:
  Monday Dinner: Tomato Pasta [tomato, pasta, olive oil]
  Monday Lunch: Tomato Salad [tomato, lettuce]
  
Output ShoppingList:
  ✓ tomato (from Dinner: Tomato Pasta)
  ✓ pasta (from Dinner: Tomato Pasta)
  ✓ olive oil (from Dinner: Tomato Pasta)
  ✓ lettuce (from Lunch: Tomato Salad)
  
Note: "tomato" appears twice in the meal plan but only once in the shopping list.
```

**Result**: Users get a clean, deduplicated shopping list they can check off as they shop.

---

### 4. **Provider Integration** — How It Works

#### Spoonacular (SpoonacularRecipeClient)

```java
private String buildUrl(RecipeSearchRequest request) {
    // Construct: https://api.spoonacular.com/recipes/complexSearch?apiKey=...&query=chicken
    UriComponentsBuilder builder = UriComponentsBuilder
        .fromUriString("https://api.spoonacular.com/recipes/complexSearch")
        .queryParam("apiKey", apiKey)
        .queryParam("query", request.getQuery())
        .queryParam("diet", request.getDiet())
        .queryParam("includeIngredients", String.join(",", request.getIngredients()));
    return builder.toUriString();
}

private List<RecipeResult> mapResponse(Map<String, Object> response) {
    // Response has a "results" array like:
    // { "results": [ { "id": 123, "title": "...", "image": "...", ... } ] }
    
    List<RecipeResult> mapped = new ArrayList<>();
    for (Object resultObject : response.get("results")) {
        mapped.add(RecipeResult.builder()
            .externalId(result.get("id"))
            .title(result.get("title"))
            .sourceUrl(result.get("sourceUrl"))
            .imageUrl(result.get("image"))
            .diets(result.get("diets"))
            .ingredients(result.get("extendedIngredients"))
            .build());
    }
    return mapped;
}
```

#### Starter Recipe Catalog

```java
public List<RecipeResult> allRecipes() {
    return List.of(
        RecipeResult.builder().title("Mediterranean Chickpea Bowl").build(),
        RecipeResult.builder().title("Garlic Lemon Salmon").build(),
        RecipeResult.builder().title("Overnight Oats").build()
    );
}
```

**Why two adapters?**
- Spoonacular and the starter catalog have completely different data sources
- Each adapter normalizes its API's response into a common `RecipeResult` DTO
- The React frontend always sees the same shape, regardless of which API was used

**Result**: Easy to swap, add, or remove providers without touching the search logic.

---

### 5. **REST Endpoints** — How They're Used

**RecipeController.java**:
```
POST /api/recipes/search
  Request: { "query": "chicken", "diet": "vegetarian", "availableIngredients": ["..."] }
  Response: [ { "title": "...", "sourceUrl": "...", "missingIngredients": [...] } ]
```

**MealPlanController.java**:
```
POST /api/meal-plans/weekly
  Request: { "weekStartDate": "2026-05-25", "days": [...] }
  Response: { "id": 1, "weekStartDate": "2026-05-25", "days": [...] }

GET /api/meal-plans/weekly?weekStartDate=2026-05-25
  Response: { "id": 1, "title": "Weekly plan starting 2026-05-25", "days": [...] }

POST /api/meal-plans/{mealPlanId}/shopping-list
  Response: { "id": 1, "generatedAt": "2026-05-27T20:23:00", "items": [...] }

GET /api/meal-plans/{mealPlanId}/shopping-list
  Response: { "id": 1, "generatedAt": "2026-05-27T20:23:00", "items": [...] }
```

**ShoppingListController.java**:
```
POST /api/shopping-lists/meal-plans/{mealPlanId}
  Response: { "id": 1, "items": [...] }

GET /api/shopping-lists/meal-plans/{mealPlanId}/latest
  Response: { "id": 1, "items": [...] }
```

**Result**: Clean, predictable REST API that the React frontend can call without knowing implementation details.

---

## Database Schema

```sql
meal_plans
  ├─ id (PK)
  ├─ week_start_date (DATE)
  ├─ title (VARCHAR)
  ├─ created_at (TIMESTAMP)
  └─ notes (VARCHAR)

meal_plan_days
  ├─ id (PK)
  ├─ meal_plan_id (FK → meal_plans)
  └─ day_of_week (VARCHAR: "MONDAY", "TUESDAY", ...)

meal_plan_items
  ├─ id (PK)
  ├─ meal_plan_day_id (FK → meal_plan_days)
  ├─ meal_type (VARCHAR: "breakfast", "lunch", "dinner")
  ├─ recipe_title (VARCHAR)
  ├─ recipe_source_url (VARCHAR)
  ├─ servings (INT)
  └─ notes (VARCHAR)

meal_plan_item_ingredients
  ├─ meal_plan_item_id (FK → meal_plan_items)
  └─ ingredient (VARCHAR)

shopping_lists
  ├─ id (PK)
  ├─ meal_plan_id (FK → meal_plans)
  └─ generated_at (TIMESTAMP)

shopping_list_items
  ├─ id (PK)
  ├─ shopping_list_id (FK → shopping_lists)
  ├─ ingredient_text (VARCHAR)
  ├─ source_meal (VARCHAR)
  └─ checked (BOOLEAN)
```

---

## Configuration

**`application.properties`**:
```properties
# Database
spring.datasource.url=jdbc:h2:mem:recipefinder
spring.jpa.hibernate.ddl-auto=update

# API Keys (optional)
recipefinder.providers.spoonacular.api-key=${SPOONACULAR_API_KEY:}
```

To use real APIs:
```bash
export SPOONACULAR_API_KEY=your-key-here
mvn spring-boot:run
```

---

## Testing

**Files**:
- `RecipeSearchServiceTests.java` — Verifies search filters and missing ingredient computation
- `ShoppingListServiceTests.java` — Verifies ingredient deduplication

**Run**:
```bash
mvn test
```

**Current Status**: All tests pass (3/3).

---

## Technology Stack

| Layer | Technology |
|-------|-----------|
| **Framework** | Spring Boot 2.7.18 |
| **Language** | Java 8 |
| **Build** | Maven |
| **ORM** | Hibernate JPA |
| **Database** | H2 (dev), PostgreSQL (prod-ready) |
| **HTTP Client** | RestTemplate |
| **JSON Mapping** | Jackson (via Spring) |
| **Annotations** | Lombok (`@Data`, `@Builder`, etc.) |
| **Security** | Spring Security (CSRF disabled for now) |
| **Validation** | Spring Validation |

---

## What's Next (Future Slices)

1. **React UI** — Drag-and-drop meal planner, recipe search form, shopping list view
2. **User Authentication** — Sign up, login, per-user meal plans
3. **Saved Recipes** — Users can save favorite recipes
4. **Nutrition Tracking** — Calorie counts, macros per meal plan
5. **Enhanced Search Filters** — Allergen filters, cuisine type, cooking time
6. **Mobile App** — React Native or Flutter

---

## Summary

The app achieves recipe search, meal planning, and shopping list generation by:
1. **Abstracting** recipe providers behind a common interface
2. **Normalizing** diverse API responses into a single DTO shape
3. **Persisting** nested weekly plans with JPA cascade operations
4. **Deduplicating** ingredients via a normalized map during shopping list generation
5. **Exposing** clean REST endpoints for a frontend to consume

All built on a battle-tested Spring Boot stack with comments in the code to guide future extensions.
