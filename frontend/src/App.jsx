import { Navigate, Route, Routes } from 'react-router-dom';
import { useAuth } from './auth.jsx';
import NavBar from './components/NavBar.jsx';
import LoginPage from './pages/LoginPage.jsx';
import RegisterPage from './pages/RegisterPage.jsx';
import ProfilePage from './pages/ProfilePage.jsx';
import RecommendationsPage from './pages/RecommendationsPage.jsx';
import SessionsPage from './pages/SessionsPage.jsx';
import AdminPage from './pages/AdminPage.jsx';
import NotificationsPage from './pages/NotificationsPage.jsx';

// Route guard: redirects to /login while unauthenticated, or to / when an admin-only route
// is hit by a non-admin.
function RequireAuth({ children, admin = false }) {
  const { user, loading } = useAuth();
  if (loading) return <div className="page muted">Loading…</div>;
  if (!user) return <Navigate to="/login" replace />;
  if (admin && user.role !== 'ADMIN') return <Navigate to="/" replace />;
  return children;
}

// Default landing route: sends admins to the oversight page, everyone else to recommendations.
function Home() {
  const { user } = useAuth();
  return <Navigate to={user?.role === 'ADMIN' ? '/admin' : '/partners'} replace />;
}

export default function App() {
  const { user } = useAuth();
  return (
    <>
      {user && <NavBar />}
      <main>
        <Routes>
          <Route path="/login" element={user ? <Navigate to="/" replace /> : <LoginPage />} />
          <Route path="/register" element={user ? <Navigate to="/" replace /> : <RegisterPage />} />
          <Route path="/profile" element={<RequireAuth><ProfilePage /></RequireAuth>} />
          <Route path="/partners" element={<RequireAuth><RecommendationsPage /></RequireAuth>} />
          <Route path="/sessions" element={<RequireAuth><SessionsPage /></RequireAuth>} />
          <Route path="/notifications" element={<RequireAuth><NotificationsPage /></RequireAuth>} />
          <Route path="/admin" element={<RequireAuth admin><AdminPage /></RequireAuth>} />
          <Route path="*" element={<RequireAuth><Home /></RequireAuth>} />
        </Routes>
      </main>
    </>
  );
}
