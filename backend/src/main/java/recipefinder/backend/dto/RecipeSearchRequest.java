package recipefinder.backend.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecipeSearchRequest {

    // Free-text query from the React planner, e.g. "chicken bowl".
    private String query;

    // Diet filter kept provider-agnostic so Spoonacular and Edamam can both use it.
    private String diet;

    // Ingredients the user already has at home.
    private List<String> ingredients;

    // Ingredients that must be preferred or included in the recipe search.
    private List<String> availableIngredients;

    // Small default keeps the first UI iteration fast and simple.
    private Integer maxResults;
}

