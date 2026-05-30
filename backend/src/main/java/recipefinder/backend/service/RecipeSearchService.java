package recipefinder.backend.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import recipefinder.backend.client.RecipeProviderClient;
import recipefinder.backend.client.StarterRecipeCatalog;
import recipefinder.backend.dto.RecipeResult;
import recipefinder.backend.dto.RecipeSearchRequest;

@Service
public class RecipeSearchService {

    private final List<RecipeProviderClient> providers;
    private final StarterRecipeCatalog starterRecipeCatalog;

    public RecipeSearchService(List<RecipeProviderClient> providers, StarterRecipeCatalog starterRecipeCatalog) {
        this.providers = providers;
        this.starterRecipeCatalog = starterRecipeCatalog;
    }

    public List<RecipeResult> search(RecipeSearchRequest request) {
        RecipeSearchRequest normalizedRequest = normalizeRequest(request);
        List<RecipeResult> recipes = new ArrayList<>();

        for (RecipeProviderClient provider : providers) {
            if (provider.isConfigured()) {
                recipes.addAll(provider.search(normalizedRequest));
            }
        }

        // The starter catalog keeps the UI usable even before API keys are configured.
        if (recipes.isEmpty()) {
            recipes.addAll(starterRecipeCatalog.allRecipes());
        }

        List<String> requestedIngredients = combine(normalizedRequest.getIngredients(), normalizedRequest.getAvailableIngredients());
        Set<String> availableIngredientSet = toNormalizedSet(normalizedRequest.getAvailableIngredients());
        Set<String> seenTitles = new LinkedHashSet<>();
        List<RecipeResult> filtered = new ArrayList<>();

        for (RecipeResult recipe : recipes) {
            if (!matchesQuery(recipe, normalizedRequest.getQuery())) {
                continue;
            }
            if (!matchesDiet(recipe, normalizedRequest.getDiet())) {
                continue;
            }
            if (!matchesIngredients(recipe, requestedIngredients)) {
                continue;
            }

            String titleKey = normalize(recipe.getTitle());
            if (!seenTitles.add(titleKey)) {
                continue;
            }

            filtered.add(recipe.withMissingIngredients(computeMissingIngredients(recipe, availableIngredientSet)));
        }

        filtered.sort(Comparator.comparing(RecipeResult::getReadyInMinutes, Comparator.nullsLast(Integer::compareTo)));
        return filtered;
    }

    private RecipeSearchRequest normalizeRequest(RecipeSearchRequest request) {
        if (request == null) {
            return RecipeSearchRequest.builder().maxResults(10).build();
        }
        if (request.getMaxResults() == null || request.getMaxResults() <= 0) {
            request.setMaxResults(10);
        }
        return request;
    }

    private boolean matchesQuery(RecipeResult recipe, String query) {
        if (!StringUtils.hasText(query)) {
            return true;
        }
        String normalized = normalize(query);
        return contains(recipe.getTitle(), normalized)
                || contains(recipe.getSourceName(), normalized)
                || contains(recipe.getIngredients() == null ? null : recipe.getIngredients().toString(), normalized);
    }

    private boolean matchesDiet(RecipeResult recipe, String diet) {
        if (!StringUtils.hasText(diet)) {
            return true;
        }
        String normalizedDiet = normalize(diet);
        if (contains(recipe.getTitle(), normalizedDiet)) {
            return true;
        }
        for (String recipeDiet : safeList(recipe.getDiets())) {
            if (normalize(recipeDiet).contains(normalizedDiet)) {
                return true;
            }
        }
        return false;
    }

    private boolean matchesIngredients(RecipeResult recipe, List<String> requestedIngredients) {
        if (requestedIngredients.isEmpty()) {
            return true;
        }
        List<String> recipeIngredients = safeList(recipe.getIngredients());

        // if the API didn't populate ingredients, don't filter the recipe out
        if (recipeIngredients.isEmpty()) {
            return true;
        }

        for (String ingredient : requestedIngredients) {
            if (ingredientMatchesAnyRecipeIngredient(ingredient, recipeIngredients)) {
                return true;
            }
        }
        return false;
    }
    private List<String> computeMissingIngredients(RecipeResult recipe, Set<String> availableIngredientSet) {
        List<String> missing = new ArrayList<>();
        for (String ingredient : safeList(recipe.getIngredients())) {
            if (!ingredientIsCovered(ingredient, availableIngredientSet)) {
                missing.add(ingredient);
            }
        }
        return missing;
    }

    private boolean ingredientMatchesAnyRecipeIngredient(String requestedIngredient, List<String> recipeIngredients) {
        String normalizedRequested = normalize(requestedIngredient);
        if (!StringUtils.hasText(normalizedRequested)) {
            return false;
        }
        for (String recipeIngredient : safeList(recipeIngredients)) {
            String normalizedRecipeIngredient = normalize(recipeIngredient);
            if (normalizedRecipeIngredient.contains(normalizedRequested) || normalizedRequested.contains(normalizedRecipeIngredient)) {
                return true;
            }
        }
        return false;
    }

    private boolean ingredientIsCovered(String recipeIngredient, Set<String> availableIngredientSet) {
        String normalizedRecipeIngredient = normalize(recipeIngredient);
        if (!StringUtils.hasText(normalizedRecipeIngredient)) {
            return true;
        }
        for (String availableIngredient : availableIngredientSet) {
            if (availableIngredient.contains(normalizedRecipeIngredient) || normalizedRecipeIngredient.contains(availableIngredient)) {
                return true;
            }
        }
        return false;
    }

    private List<String> combine(List<String> first, List<String> second) {
        List<String> combined = new ArrayList<>();
        combined.addAll(safeList(first));
        combined.addAll(safeList(second));
        return combined;
    }

    private Set<String> toNormalizedSet(List<String> values) {
        Set<String> normalized = new LinkedHashSet<>();
        for (String value : safeList(values)) {
            normalized.add(normalize(value));
        }
        return normalized;
    }

    private List<String> safeList(List<String> values) {
        return values == null ? Collections.emptyList() : values;
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ENGLISH);
    }

    private boolean contains(String source, String needle) {
        return StringUtils.hasText(source) && source.toLowerCase(Locale.ENGLISH).contains(needle);
    }
}
