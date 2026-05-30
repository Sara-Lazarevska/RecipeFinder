import { Navigate, Route, Routes } from 'react-router-dom';
import Layout from './components/Layout';
import ProtectedRoute from './components/ProtectedRoute';
import LoginPage from './pages/LoginPage';
import SavedMealsPage from './pages/SavedMealsPage';
import RecipeSearchPage from './pages/RecipeSearchPage';
import ShoppingListPage from './pages/ShoppingListPage';

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route
        path="/"
        element={
          <ProtectedRoute>
            <Layout />
          </ProtectedRoute>
        }
      >
        <Route index element={<Navigate to="/recipes" replace />} />
        <Route path="recipes" element={<RecipeSearchPage />} />
        <Route path="saved-meals" element={<SavedMealsPage />} />
        <Route path="shopping-lists" element={<ShoppingListPage />} />
      </Route>
      <Route path="*" element={<Navigate to="/recipes" replace />} />
    </Routes>
  );
}
