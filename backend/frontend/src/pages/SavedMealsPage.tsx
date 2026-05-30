import { useEffect, useState } from 'react';
import ErrorBanner from '../components/ErrorBanner';
import { RecipeResult, ShoppingList } from '../types';

const SHOPPING_LISTS_KEY = 'rf_generated_shopping_lists';

type StoredShoppingList = ShoppingList & { recipeTitle: string };

export default function SavedMealsPage() {
  const [saved, setSaved] = useState<RecipeResult[]>([]);
  const [info, setInfo] = useState('');
  const [error, setError] = useState('');

  useEffect(() => {
    try {
      const raw = localStorage.getItem('rf_saved_recipes');
      if (raw) {
        setSaved(JSON.parse(raw));
      }
    } catch {
      setSaved([]);
    }
  }, []);

  function removeSaved(index: number) {
    const next = saved.filter((_, i) => i !== index);
    setSaved(next);
    try {
      localStorage.setItem('rf_saved_recipes', JSON.stringify(next));
      setInfo('Removed saved recipe');
      setError('');
    } catch {
      setError('Could not update saved recipes');
    }
  }

  function generateShoppingListForRecipe(recipe: RecipeResult) {
    const base = recipe.missingIngredients?.length ? recipe.missingIngredients : (recipe.ingredients ?? []);
    const unique = new Map<string, string>();

    for (const ingredient of base) {
      const trimmed = ingredient.trim();
      if (!trimmed) continue;
      const key = trimmed.toLowerCase();
      if (!unique.has(key)) unique.set(key, trimmed);
    }

    if (unique.size === 0) {
      setError('This recipe has no ingredient data to generate a shopping list.');
      return;
    }

    const items = Array.from(unique.values()).map((ingredientText, index) => ({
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

  return (
    <section className="panel">
      <div className="section-header">
        <div>
          <h2>Saved meals</h2>
          <p className="muted">Recipes you've saved from the search results.</p>
        </div>
      </div>

      {error ? <ErrorBanner message={error} /> : null}
      {info ? <div className="info-banner">{info}</div> : null}

      {saved.length === 0 ? (
        <p className="muted">No saved meals yet. Search for recipes and save them to add to this list.</p>
      ) : null}

      <div className="results-list">
        {saved.map((s, i) => (
          <article className="recipe-card" key={`${s.title}-${i}`}>
            <div className="recipe-header">
              <h3>{s.title}</h3>
              <div>
                <button className="secondary-button" type="button" onClick={() => generateShoppingListForRecipe(s)}>
                  Generate shopping list
                </button>
                <button className="link-button" type="button" onClick={() => removeSaved(i)}>Remove</button>
              </div>
            </div>
            <div style={{ display: 'flex', gap: '1rem', alignItems: 'flex-start' }}>
              {s.imageUrl ? (
                <img src={s.imageUrl} alt={s.title} style={{ width: 160, height: 'auto', borderRadius: 6 }} />
              ) : null}
              <div>
                <p className="muted">{s.sourceName}{s.readyInMinutes ? ` • ${s.readyInMinutes} min` : ''}</p>
                {s.diets?.length ? <p><strong>Diets:</strong> {s.diets.join(', ')}</p> : null}
                {s.ingredients?.length ? <p><strong>Ingredients:</strong> {s.ingredients.join(', ')}</p> : null}
                {s.missingIngredients?.length ? <p><strong>Missing ingredients:</strong> {s.missingIngredients.join(', ')}</p> : null}
                {s.sourceUrl ? <p><a href={s.sourceUrl} target="_blank" rel="noreferrer">View full recipe</a></p> : null}
              </div>
            </div>
          </article>
        ))}
      </div>
    </section>
  );
}
