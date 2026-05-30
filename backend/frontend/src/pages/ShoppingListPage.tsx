import { useEffect, useMemo, useState } from 'react';
import { ShoppingList } from '../types';

const SHOPPING_LISTS_KEY = 'rf_generated_shopping_lists';

type StoredShoppingList = ShoppingList & { recipeTitle: string };

export default function ShoppingListPage() {
  const [lists, setLists] = useState<StoredShoppingList[]>([]);
  const [selectedKeys, setSelectedKeys] = useState<string[]>([]);

  useEffect(() => {
    try {
      const raw = localStorage.getItem(SHOPPING_LISTS_KEY);
      setLists(raw ? JSON.parse(raw) : []);
    } catch {
      setLists([]);
    }
  }, []);

  const selectedCount = useMemo(() => selectedKeys.length, [selectedKeys]);

  function listKey(list: StoredShoppingList, index: number) {
    return `${list.id ?? index}-${list.generatedAt}`;
  }

  function persist(next: StoredShoppingList[]) {
    setLists(next);
    localStorage.setItem(SHOPPING_LISTS_KEY, JSON.stringify(next));
  }

  function removeList(id: number | undefined, generatedAt: string) {
    const next = lists.filter((list) => !(list.id === id && list.generatedAt === generatedAt));
    persist(next);
    setSelectedKeys((current) => current.filter((key) => !key.endsWith(`-${generatedAt}`)));
  }

  function clearAll() {
    persist([]);
    setSelectedKeys([]);
  }

  function toggleItemChecked(listIndex: number, itemIndex: number) {
    const next = lists.map((list, i) => {
      if (i !== listIndex) return list;
      return {
        ...list,
        items: list.items.map((item, j) => (j === itemIndex ? { ...item, checked: !item.checked } : item)),
      };
    });
    persist(next);
  }

  function toggleListSelection(key: string) {
    setSelectedKeys((current) =>
      current.includes(key) ? current.filter((k) => k !== key) : [...current, key],
    );
  }

  function mergeSelectedLists() {
    if (selectedKeys.length < 2) return;

    const selected = lists.filter((list, index) => selectedKeys.includes(listKey(list, index)));
    const merged = new Map<string, { ingredientText: string; sourceMeal: string; checked: boolean }>();

    for (const list of selected) {
      for (const item of list.items) {
        const key = item.ingredientText.trim().toLowerCase();
        if (!key) continue;
        const existing = merged.get(key);
        if (!existing) {
          merged.set(key, {
            ingredientText: item.ingredientText,
            sourceMeal: item.sourceMeal ?? list.recipeTitle,
            checked: item.checked,
          });
        } else {
          existing.checked = existing.checked || item.checked;
        }
      }
    }

    const items = Array.from(merged.values()).map((entry, index) => ({
      id: index + 1,
      ingredientText: entry.ingredientText,
      sourceMeal: entry.sourceMeal,
      checked: entry.checked,
    }));

    const combined: StoredShoppingList = {
      id: Date.now(),
      recipeTitle: `Combined list (${selected.length} recipes)`,
      generatedAt: new Date().toISOString(),
      items,
    };

    persist([combined, ...lists]);
    setSelectedKeys([]);
  }

  function toText(list: StoredShoppingList) {
    const lines = [
      `Shopping List - ${list.recipeTitle}`,
      `Generated at: ${list.generatedAt}`,
      '',
      ...list.items.map((item) => `${item.checked ? '[x]' : '[ ]'} ${item.ingredientText}${item.sourceMeal ? ` (${item.sourceMeal})` : ''}`),
    ];
    return lines.join('\n');
  }

  async function copyToClipboard(list: StoredShoppingList) {
    const text = toText(list);
    if (navigator.clipboard?.writeText) {
      await navigator.clipboard.writeText(text);
      return;
    }
    const area = document.createElement('textarea');
    area.value = text;
    document.body.appendChild(area);
    area.select();
    document.execCommand('copy');
    document.body.removeChild(area);
  }

  function downloadText(list: StoredShoppingList) {
    const blob = new Blob([toText(list)], { type: 'text/plain;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `${list.recipeTitle.replace(/[^a-z0-9]+/gi, '-').toLowerCase()}-shopping-list.txt`;
    a.click();
    URL.revokeObjectURL(url);
  }

  return (
    <section className="panel shopping-page">
      <div className="section-header">
        <div>
          <h2>Shopping lists</h2>
          <p className="muted">Generated from the "Generate shopping list" button on recipe cards.</p>
        </div>
        <div className="inline-actions">
          <button className="secondary-button" type="button" onClick={mergeSelectedLists} disabled={selectedCount < 2}>
            Merge selected ({selectedCount})
          </button>
          <button className="secondary-button" type="button" onClick={clearAll} disabled={lists.length === 0}>
            Clear all
          </button>
        </div>
      </div>

      {lists.length === 0 ? <p className="muted">No shopping lists yet. Generate one from a recipe in the Recipes tab.</p> : null}

      <div className="shopping-list-stack">
        {lists.map((shoppingList, index) => {
          const key = listKey(shoppingList, index);
          return (
            <article className="shopping-list-card" key={key}>
              <div className="shopping-list-header">
                <label className="shopping-list-select">
                  <input
                    type="checkbox"
                    checked={selectedKeys.includes(key)}
                    onChange={() => toggleListSelection(key)}
                    aria-label="Select list for merge"
                  />
                  <h3>{shoppingList.recipeTitle}</h3>
                </label>

                <div className="shopping-list-actions">
                  <button className="secondary-button" type="button" onClick={() => copyToClipboard(shoppingList)}>Copy text</button>
                  <button className="secondary-button" type="button" onClick={() => downloadText(shoppingList)}>Export .txt</button>
                  <button
                    className="link-button"
                    type="button"
                    onClick={() => removeList(shoppingList.id, shoppingList.generatedAt)}
                  >
                    Remove
                  </button>
                </div>
              </div>

              <p className="shopping-list-meta"><strong>Generated at:</strong> {shoppingList.generatedAt}</p>

              <ul className="shopping-list-items">
                {shoppingList.items.map((item, itemIndex) => (
                  <li className={`shopping-item ${item.checked ? 'is-checked' : ''}`} key={item.id ?? `${item.ingredientText}-${itemIndex}`}>
                    <label className="shopping-item-row">
                      <input
                        type="checkbox"
                        checked={item.checked}
                        onChange={() => toggleItemChecked(index, itemIndex)}
                        aria-label={`Toggle ${item.ingredientText}`}
                      />
                      <div className="shopping-item-text">
                        <strong>{item.ingredientText}</strong>
                        {item.sourceMeal ? <p className="muted">{item.sourceMeal}</p> : null}
                      </div>
                    </label>
                  </li>
                ))}
              </ul>
            </article>
          );
        })}
      </div>
    </section>
  );
}
