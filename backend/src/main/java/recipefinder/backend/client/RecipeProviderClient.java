package recipefinder.backend.client;

import java.util.List;

import recipefinder.backend.dto.RecipeResult;
import recipefinder.backend.dto.RecipeSearchRequest;

public interface RecipeProviderClient {

    boolean isConfigured();

    String getProviderName();

    List<RecipeResult> search(RecipeSearchRequest request);
}

