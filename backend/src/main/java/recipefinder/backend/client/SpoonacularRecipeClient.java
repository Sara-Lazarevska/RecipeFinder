package recipefinder.backend.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import recipefinder.backend.dto.RecipeResult;
import recipefinder.backend.dto.RecipeSearchRequest;

@Component
public class SpoonacularRecipeClient implements RecipeProviderClient {

    private final RestTemplate restTemplate;
    private final String apiKey;

    public SpoonacularRecipeClient(RestTemplate restTemplate,
                                   @Value("${recipefinder.providers.spoonacular.api-key:}") String apiKey) {
        this.restTemplate = restTemplate;
        this.apiKey = apiKey;
    }

    @Override
    public boolean isConfigured() {
        return StringUtils.hasText(apiKey);
    }

    @Override
    public String getProviderName() {
        return "spoonacular";
    }

    @Override
    public List<RecipeResult> search(RecipeSearchRequest request) {
        if (!isConfigured()) {
            return Collections.emptyList();
        }

        try {
            String url = buildUrl(request);
            @SuppressWarnings("unchecked")
            Map<String, Object> response = restTemplate.getForObject(url, Map.class);
            return mapResponse(response);
        } catch (Exception ex) {
            // Provider failures should not break the search page; the catalog fallback still works.
            return Collections.emptyList();
        }
    }

    private String buildUrl(RecipeSearchRequest request) {
        UriComponentsBuilder builder = UriComponentsBuilder
                .fromUriString("https://api.spoonacular.com/recipes/complexSearch")
                .queryParam("apiKey", apiKey)
                .queryParam("addRecipeInformation", true)
                .queryParam("fillIngredients", true)
                .queryParam("number", request.getMaxResults() == null ? 10 : request.getMaxResults());

        if (StringUtils.hasText(request.getQuery())) {
            builder.queryParam("query", request.getQuery());
        }
        if (StringUtils.hasText(request.getDiet())) {
            builder.queryParam("diet", request.getDiet());
        }
        if (request.getIngredients() != null && !request.getIngredients().isEmpty()) {
            builder.queryParam("includeIngredients", String.join(",", request.getIngredients()));
        }
        return builder.toUriString();
    }

    private List<RecipeResult> mapResponse(Map<String, Object> response) {
        if (response == null || !response.containsKey("results")) {
            return Collections.emptyList();
        }

        Object resultsObject = response.get("results");
        if (!(resultsObject instanceof List)) {
            return Collections.emptyList();
        }

        List<RecipeResult> mapped = new ArrayList<>();
        for (Object resultObject : (List<?>) resultsObject) {
            if (!(resultObject instanceof Map)) {
                continue;
            }
            Map<?, ?> result = (Map<?, ?>) resultObject;
            mapped.add(RecipeResult.builder()
                    .externalId(asString(result.get("id")))
                    .title(asString(result.get("title")))
                    .sourceName(getProviderName())
                    .sourceUrl(asString(result.get("sourceUrl")))
                    .imageUrl(asString(result.get("image")))
                    .readyInMinutes(asInteger(result.get("readyInMinutes")))
                    .diets(asStringList(result.get("diets")))
                    .ingredients(asIngredientList(result.get("extendedIngredients")))
                    .build());
        }
        return mapped;
    }

    private String asString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private Integer asInteger(Object value) {
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        try {
            return value == null ? null : Integer.valueOf(String.valueOf(value));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private List<String> asStringList(Object value) {
        if (!(value instanceof List)) {
            return Collections.emptyList();
        }
        List<?> items = (List<?>) value;
        List<String> values = new ArrayList<>();
        for (Object item : items) {
            values.add(asString(item));
        }
        return values;
    }

    private List<String> asIngredientList(Object value) {
        if (!(value instanceof List)) {
            return Collections.emptyList();
        }
        List<?> items = (List<?>) value;
        List<String> ingredients = new ArrayList<>();
        for (Object item : items) {
            if (item instanceof Map) {
                Object name = ((Map<?, ?>) item).get("name");
                if (name != null) {
                    ingredients.add(String.valueOf(name));
                }
            }
        }
        return ingredients;
    }
}
