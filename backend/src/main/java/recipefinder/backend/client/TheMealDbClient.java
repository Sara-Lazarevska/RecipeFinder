package recipefinder.backend.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import recipefinder.backend.dto.RecipeResult;
import recipefinder.backend.dto.RecipeSearchRequest;

@Component
public class TheMealDbClient implements RecipeProviderClient {

    private final RestTemplate restTemplate = new RestTemplate();

    @Override
    public boolean isConfigured() {
        // TheMealDB public endpoints do not require an API key for v1; treat as always available for development.
        return true;
    }

    @Override
    public String getProviderName() {
        return "themealdb";
    }

    @Override
    public List<RecipeResult> search(RecipeSearchRequest request) {
        try {
            List<String> terms = new ArrayList<>();
            if (request != null) {
                if (request.getAvailableIngredients() != null) terms.addAll(request.getAvailableIngredients());
                if (request.getIngredients() != null) terms.addAll(request.getIngredients());
            }
            List<RecipeResult> results = new ArrayList<>();
            for (String term : terms) {
                if (!StringUtils.hasText(term)) continue;
                String filterUrl = UriComponentsBuilder.newInstance()
                        .scheme("https")
                        .host("www.themealdb.com")
                        .path("/api/json/v1/1/filter.php")
                        .queryParam("i", term.trim())
                        .toUriString();

                @SuppressWarnings("unchecked")
                Map<String, Object> filterResp = restTemplate.getForObject(filterUrl, Map.class);
                if (filterResp == null || !filterResp.containsKey("meals") || filterResp.get("meals") == null) {
                    continue;
                }
                Object mealsObj = filterResp.get("meals");
                if (!(mealsObj instanceof List)) continue;
                for (Object mealObj : (List<?>) mealsObj) {
                    if (!(mealObj instanceof Map)) continue;
                    Map<?, ?> meal = (Map<?, ?>) mealObj;
                    Object idObj = meal.get("idMeal");
                    String id = idObj == null ? null : String.valueOf(idObj);
                    if (!StringUtils.hasText(id)) continue;
                    // lookup details
                    RecipeResult detailed = lookupById(id);
                    if (detailed != null) results.add(detailed);
                }
            }
            return dedupe(results);
        } catch (Exception ex) {
            return Collections.emptyList();
        }
    }

    private RecipeResult lookupById(String id) {
        try {
            String lookupUrl = UriComponentsBuilder.newInstance()
                    .scheme("https")
                    .host("www.themealdb.com")
                    .path("/api/json/v1/1/lookup.php")
                    .queryParam("i", id)
                    .toUriString();
            @SuppressWarnings("unchecked")
            Map<String, Object> resp = restTemplate.getForObject(lookupUrl, Map.class);
            if (resp == null || !resp.containsKey("meals") || resp.get("meals") == null) return null;
            Object mealsObj = resp.get("meals");
            if (!(mealsObj instanceof List)) return null;
            Object first = ((List<?>) mealsObj).get(0);
            if (!(first instanceof Map)) return null;
            Map<?, ?> data = (Map<?, ?>) first;

            String title = asString(data.get("strMeal"));
            String source = asString(data.get("strSource"));
            String thumb = asString(data.get("strMealThumb"));
            String youtube = asString(data.get("strYoutube"));

            List<String> ingredients = new ArrayList<>();
            for (int i = 1; i <= 20; i++) {
                String key = "strIngredient" + i;
                Object ingr = data.get(key);
                String ing = asString(ingr);
                if (StringUtils.hasText(ing)) ingredients.add(ing.trim());
            }

            String sourceUrl = StringUtils.hasText(source) ? source : (StringUtils.hasText(youtube) ? youtube : null);

            return RecipeResult.builder()
                    .externalId(id)
                    .title(title == null ? "" : title)
                    .sourceName(getProviderName())
                    .sourceUrl(sourceUrl)
                    .imageUrl(thumb)
                    .ingredients(ingredients)
                    .build();
        } catch (Exception ex) {
            return null;
        }
    }

    private List<RecipeResult> dedupe(List<RecipeResult> list) {
        List<RecipeResult> out = new ArrayList<>();
        List<String> seen = new ArrayList<>();
        for (RecipeResult r : list) {
            String key = (r.getExternalId() == null ? "" : r.getExternalId()) + "::" + (r.getTitle() == null ? "" : r.getTitle()).toLowerCase();
            if (!seen.contains(key)) {
                seen.add(key);
                out.add(r);
            }
        }
        return out;
    }

    private String asString(Object o) {
        return o == null ? null : String.valueOf(o);
    }
}
