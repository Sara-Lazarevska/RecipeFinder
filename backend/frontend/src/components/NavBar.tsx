import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export default function NavBar() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const itemClass = (path: string) =>
    location.pathname === path ? 'nav-link active' : 'nav-link';

  return (
    <header className="topbar">
      <div>
        <h1>Recipe Finder</h1>
        <p className="muted">JWT auth + multi-provider recipe search</p>
      </div>

      <nav className="nav-links">
        <Link className={itemClass('/recipes')} to="/recipes">Recipes</Link>
        <Link className={itemClass('/saved-meals')} to="/saved-meals">Saved Meals</Link>
        <Link className={itemClass('/shopping-lists')} to="/shopping-lists">Shopping Lists</Link>
      </nav>

      <div className="user-chip">
        <span>{user?.username ?? 'Guest'}</span>
        <button
          className="secondary-button"
          onClick={() => {
            logout();
            navigate('/login');
          }}
        >
          Logout
        </button>
      </div>
    </header>
  );
}
