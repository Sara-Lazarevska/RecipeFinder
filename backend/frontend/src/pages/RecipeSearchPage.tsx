import { FormEvent, useEffect, useMemo, useState } from 'react';
import ErrorBanner from '../components/ErrorBanner';
import LoadingState from '../components/LoadingState';
import { searchRecipes } from '../api/client';
import { RecipeResult, ShoppingList } from '../types';

const SERVER_BATCH_SIZE = 50; // how many results to request from backend per fetch
const PAGE_SIZE = 10; // client-side page size
const SHOPPING_LISTS_KEY = 'rf_generated_shopping_lists';

type StoredShoppingList = ShoppingList & { recipeTitle: string };

export default function RecipeSearchPage() {
  const [ingredients, setIngredients] = useState('tomato, rice, chicken');
  const [results, setResults] = useState<RecipeResult[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [info, setInfo] = useState('');
  const [saved, setSaved] = useState<RecipeResult[]>([]);
  const [page, setPage] = useState(1);

  useEffect(() => {
    try {
      const raw = localStorage.getItem('rf_saved_recipes');
      if (raw) setSaved(JSON.parse(raw));
    } catch {
      setSaved([]);
    }
  }, []);

  const totalPages = useMemo(() => Math.max(1, Math.ceil(results.length / PAGE_SIZE)), [results]);
  const pageResults = useMemo(() => {
    const start = (page - 1) * PAGE_SIZE;
    return results.slice(start, start + PAGE_SIZE);
  }, [results, page]);

  async function handleSubmit(e?: FormEvent) {
    if (e) e.preventDefault();
    const ingredientList = splitList(ingredients);
    if (ingredientList.length === 0) {
      setError('Please enter at least one ingredient.');
      setResults([]);
      return;
    }

    setLoading(true);
    setError('');
    setInfo('');
    setPage(1);
    try {
      // ask backend for a reasonable batch; we paginate client-side
      const recipes = await searchRecipes({
        availableIngredients: ingredientList,
        maxResults: SERVER_BATCH_SIZE,
      });
      setResults(recipes || []);
      setInfo(recipes && recipes.length ? `Found ${recipes.length} recipe${recipes.length === 1 ? '' : 's'}.` : 'No recipes found for those ingredients.');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Recipe search failed');
    } finally {
      setLoading(false);
    }
  }

  function saveRecipe(recipe: RecipeResult) {
    const existing = saved || [];
    if (existing.find((r) => r.title === recipe.title && r.sourceUrl === recipe.sourceUrl)) {
      setInfo('Recipe already saved');
      return;
    }
    const next = [recipe, ...existing];
    setSaved(next);
    try {
      localStorage.setItem('rf_saved_recipes', JSON.stringify(next));
      setInfo('Saved recipe');
    } catch {
      setError('Could not save recipe to local storage');
    }
  }

  function isRecipeSaved(recipe: RecipeResult) {
    return saved.some((r) => r.title === recipe.title && r.sourceUrl === recipe.sourceUrl);
  }

  function generateShoppingListForRecipe(recipe: RecipeResult) {
    const base = recipe.missingIngredients?.length ? recipe.missingIngredients : (recipe.ingredients ?? []);
    const normalized = new Map<string, string>();
    for (const ingredient of base) {
      const trimmed = ingredient.trim();
      if (!trimmed) continue;
      const key = trimmed.toLowerCase();
      if (!normalized.has(key)) normalized.set(key, trimmed);
    }

    if (normalized.size === 0) {
      setError('This recipe has no ingredient data to generate a shopping list.');
      return;
    }

    const items = Array.from(normalized.values()).map((ingredientText, index) => ({
      id: index + 1,
      ingredientText,
      sourceMeal: recipe.title,
      checked: false,
    }));

    const list: StoredShoppingList = {
      id: Date.now(),
      recipeTitle: recipe.title,
      generatedAt: new Date().toISOString(),
      items,
    };

    try {
      const raw = localStorage.getItem(SHOPPING_LISTS_KEY);
      const existing: StoredShoppingList[] = raw ? JSON.parse(raw) : [];
      localStorage.setItem(SHOPPING_LISTS_KEY, JSON.stringify([list, ...existing]));
      setInfo(`Generated shopping list for "${recipe.title}"`);
      setError('');
    } catch {
      setError('Could not save shopping list to local storage');
    }
  }

  function goToPage(p: number) {
    if (p < 1) p = 1;
    if (p > totalPages) p = totalPages;
    setPage(p);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  return (
    <section className="page-grid">
      <form className="panel" onSubmit={handleSubmit}>
        <h2>Find meals by ingredients</h2>
        <p className="muted">Enter ingredients you have (comma-separated). Recipes returned may include additional ingredients.</p>
        <label>
          Ingredients you have
          <textarea value={ingredients} onChange={(e) => setIngredients(e.target.value)} placeholder="tomato, rice, chicken" />
        </label>
        <div className="footer-actions">
          <button className="primary-button" type="submit">Search meals</button>
        </div>
      </form>

      <div className="panel">
        <h2>Results</h2>
        {error ? <ErrorBanner message={error} /> : null}
        {info ? <div className="info-banner">{info}</div> : null}
        {loading ? <LoadingState label="Searching recipes..." /> : null}

        <div className="results-list">
          {pageResults.map((recipe) => (
            <article className="recipe-card" key={recipe.externalId ?? recipe.title}>
              <div className="recipe-header">
                <h3>{recipe.title}</h3>
                <div>
                  {recipe.readyInMinutes ? <span>{recipe.readyInMinutes} min</span> : null}
                  <button
                    className={isRecipeSaved(recipe) ? 'primary-button' : 'secondary-button'}
                    type="button"
                    onClick={() => saveRecipe(recipe)}
                    disabled={isRecipeSaved(recipe)}
                  >
                    {isRecipeSaved(recipe) ? '✓ Saved' : 'Save'}
                  </button>
                  <button
                    className="secondary-button"
                    type="button"
                    onClick={() => generateShoppingListForRecipe(recipe)}
                  >
                    Generate shopping list
                  </button>
                </div>
              </div>
              <div style={{ display: 'flex', gap: '1rem', alignItems: 'flex-start' }}>
                {recipe.imageUrl ? (
                  <img src={recipe.imageUrl} alt={recipe.title} style={{ width: 160, height: 'auto', borderRadius: 6 }} />
                ) : null}
                <div>
                  <p className="muted">{recipe.sourceName}</p>
                  {recipe.diets?.length ? <p><strong>Diets:</strong> {recipe.diets.join(', ')}</p> : null}
                  {recipe.ingredients?.length ? <p><strong>Ingredients:</strong> {recipe.ingredients.join(', ')}</p> : null}
                  {recipe.missingIngredients?.length ? <p><strong>Missing:</strong> {recipe.missingIngredients.join(', ')}</p> : null}
                  {recipe.sourceUrl ? <p><a href={recipe.sourceUrl} target="_blank" rel="noreferrer">View full recipe</a></p> : null}
                </div>
              </div>
            </article>
          ))}
          {!loading && results.length === 0 ? <p className="muted">Search results will appear here.</p> : null}
        </div>

        {results.length > 0 ? (
          <div className="pagination">
            <button className="link-button" type="button" onClick={() => goToPage(page - 1)} disabled={page === 1}>Prev</button>
            <span> Page {page} of {totalPages} </span>
            <button className="link-button" type="button" onClick={() => goToPage(page + 1)} disabled={page === totalPages}>Next</button>
          </div>
        ) : null}
      </div>
    </section>
  );
}

function splitList(value: string) {
  return value
    .split(',')
    .map((entry) => entry.trim())
    .filter(Boolean);
}
