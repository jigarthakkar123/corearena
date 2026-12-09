import { Link, useLocation } from 'react-router-dom';
import { Code2, Trophy, BarChart3, History, ShieldCheck, LogOut, User } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { ThemeId, useTheme } from '../context/ThemeContext';
import { CodeArenaLogo } from './CodeArenaLogo';

const THEMES: { id: ThemeId; label: string; swatch: string }[] = [
  { id: 'swiss', label: 'Swiss', swatch: '#E4002B' },
  { id: 'industrial', label: 'Industrial', swatch: '#C6FF4A' },
  { id: 'retro', label: 'Retro', swatch: '#FF006E' },
];

export function Navbar() {
  const { user, logout } = useAuth();
  const { theme, setTheme } = useTheme();
  const { pathname } = useLocation();

  const navLink = (to: string, label: string, Icon: React.ComponentType<{ className?: string }>) => {
    const active = pathname === to || (to !== '/' && pathname.startsWith(to));
    return (
      <Link
        to={to}
        className={`flex items-center gap-1.5 px-3 py-1.5 text-xs font-semibold transition rounded-[var(--radius)] border ${
          active
            ? 'bg-[var(--accent-soft)] text-[var(--accent)] border-[var(--accent)]'
            : 'text-[var(--muted)] border-transparent hover:text-[var(--text)] hover:bg-[var(--surface-alt)]'
        }`}
      >
        <Icon className="w-3.5 h-3.5" />
        {label}
      </Link>
    );
  };

  return (
    <header className="sticky top-0 z-40 border-b border-[var(--border)] bg-[var(--bg)]">
      <div className="max-w-7xl mx-auto px-4 h-14 flex items-center justify-between gap-4">
        <div className="flex items-center gap-6">
          <Link to="/" className="flex items-center">
            <CodeArenaLogo size="md" />
          </Link>

          <nav className="hidden md:flex items-center gap-1">
            {navLink('/', 'Problems', Code2)}
            {navLink('/contests', 'Contests', Trophy)}
            {navLink('/leaderboard', 'Leaderboard', BarChart3)}
            {user && navLink('/submissions', 'Submissions', History)}
            {user?.role === 'ADMIN' && navLink('/admin', 'Admin', ShieldCheck)}
          </nav>
        </div>

        <div className="flex items-center gap-3">
          {/* 3-Theme Switcher */}
          <div
            className="flex items-center p-0.5 bg-[var(--surface)] border border-[var(--border)] rounded-[var(--radius)]"
            role="group"
            aria-label="Theme selector"
          >
            {THEMES.map((t) => {
              const selected = theme === t.id;
              return (
                <button
                  key={t.id}
                  type="button"
                  onClick={() => setTheme(t.id)}
                  className={`flex items-center gap-1.5 px-2.5 py-1 text-[11px] font-semibold rounded-[var(--radius)] transition ${
                    selected
                      ? 'bg-[var(--accent)] text-[var(--accent-text)]'
                      : 'text-[var(--muted)] hover:text-[var(--text)]'
                  }`}
                >
                  <span
                    className="w-2 h-2 rounded-full border border-black/20"
                    style={{ backgroundColor: t.swatch }}
                  />
                  <span className="hidden sm:inline">{t.label}</span>
                </button>
              );
            })}
          </div>

          {user ? (
            <>
              <div className="hidden lg:flex items-center gap-2 px-3 py-1 rounded-[var(--radius)] bg-[var(--surface)] border border-[var(--border)] text-xs">
                <User className="w-3.5 h-3.5 text-[var(--accent)]" />
                <span className="font-semibold text-[var(--text)]">{user.username}</span>
                <span className="text-[var(--border)]">|</span>
                <span className="text-[var(--success)] font-semibold">{user.solvedCount} solved</span>
              </div>
              <button
                onClick={logout}
                className="flex items-center gap-1.5 px-3 py-1.5 rounded-[var(--radius)] text-xs font-semibold text-[var(--muted)] hover:text-[var(--text)] bg-[var(--surface)] border border-[var(--border)] transition"
              >
                <LogOut className="w-3.5 h-3.5" />
                <span className="hidden sm:inline">Sign Out</span>
              </button>
            </>
          ) : (
            <Link
              to="/auth"
              className="px-4 py-1.5 rounded-[var(--radius)] text-xs font-semibold bg-[var(--accent)] hover:bg-[var(--accent-hover)] text-[var(--accent-text)] transition theme-glow"
            >
              Sign In
            </Link>
          )}
        </div>
      </div>
    </header>
  );
}
