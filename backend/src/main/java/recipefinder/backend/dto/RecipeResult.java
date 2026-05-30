package recipefinder.backend.dto;

import java.util.ArrayList;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class RecipeResult {

    private String externalId;
    private String title;
    private String sourceName;
    private String sourceUrl;
    private String imageUrl;
    private Integer readyInMinutes;
    private List<String> diets;
    private List<String> ingredients;
    private List<String> missingIngredients;

    // This keeps the search result immutable-ish while still letting us enrich it with planner data.
    public RecipeResult withMissingIngredients(List<String> missingIngredients) {
        return toBuilder().missingIngredients(missingIngredients == null ? new ArrayList<String>() : missingIngredients).build();
    }
}
