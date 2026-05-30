package recipefinder.backend.client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Component;

import recipefinder.backend.dto.RecipeResult;

@Component
public class StarterRecipeCatalog {

    private final List<RecipeResult> recipes = Arrays.asList(
            RecipeResult.builder()
                    .externalId("starter-1")
                    .title("Mediterranean Chickpea Bowl")
                    .sourceName("Recipe Finder Starter Catalog")
                    .sourceUrl("https://example.com/mediterranean-chickpea-bowl")
                    .readyInMinutes(20)
                    .diets(Arrays.asList("vegetarian", "vegan", "mediterranean"))
                    .ingredients(Arrays.asList("chickpeas", "cucumber", "tomato", "olive oil", "lemon"))
                    .build(),
            RecipeResult.builder()
                    .externalId("starter-2")
                    .title("Garlic Lemon Salmon")
                    .sourceName("Recipe Finder Starter Catalog")
                    .sourceUrl("https://example.com/garlic-lemon-salmon")
                    .readyInMinutes(25)
                    .diets(Arrays.asList("pescatarian", "high-protein"))
                    .ingredients(Arrays.asList("salmon", "garlic", "lemon", "butter", "parsley"))
                    .build(),
            RecipeResult.builder()
                    .externalId("starter-3")
                    .title("Overnight Oats")
                    .sourceName("Recipe Finder Starter Catalog")
                    .sourceUrl("https://example.com/overnight-oats")
                    .readyInMinutes(5)
                    .diets(Arrays.asList("vegetarian", "breakfast"))
                    .ingredients(Arrays.asList("oats", "milk", "chia seeds", "berries", "honey"))
                    .build());

    public List<RecipeResult> allRecipes() {
        return Collections.unmodifiableList(new ArrayList<>(recipes));
    }
}

