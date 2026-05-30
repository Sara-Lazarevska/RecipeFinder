package recipefinder.backend.controller;

import java.util.List;

import javax.validation.Valid;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import recipefinder.backend.dto.RecipeResult;
import recipefinder.backend.dto.RecipeSearchRequest;
import recipefinder.backend.service.RecipeSearchService;

@RestController
@RequestMapping("/api/recipes")
public class RecipeController {

    private final RecipeSearchService recipeSearchService;

    public RecipeController(RecipeSearchService recipeSearchService) {
        this.recipeSearchService = recipeSearchService;
    }

    @PostMapping("/search")
    public List<RecipeResult> search(@Valid @RequestBody RecipeSearchRequest request) {
        // The frontend planner can post filters here and get either API-backed or starter results.
        return recipeSearchService.search(request);
    }
}

