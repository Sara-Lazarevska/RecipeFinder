package recipefinder.backend.service;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import recipefinder.backend.client.StarterRecipeCatalog;
import recipefinder.backend.dto.RecipeResult;
import recipefinder.backend.dto.RecipeSearchRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class RecipeSearchServiceTests {

    @Test
    void searchFallsBackToStarterCatalogAndAttachesMissingIngredients() {
        RecipeSearchService service = new RecipeSearchService(Collections.emptyList(), new StarterRecipeCatalog());

        RecipeSearchRequest request = RecipeSearchRequest.builder()
                .query("chickpea")
                .ingredients(Collections.singletonList("chickpeas"))
                .availableIngredients(Arrays.asList("chickpeas", "cucumber", "tomato", "olive oil", "lemon"))
                .maxResults(10)
                .build();

        List<RecipeResult> results = service.search(request);

        assertFalse(results.isEmpty());
        assertEquals("Mediterranean Chickpea Bowl", results.get(0).getTitle());
        assertNotNull(results.get(0).getMissingIngredients());
        assertEquals(0, results.get(0).getMissingIngredients().size());
    }
}
