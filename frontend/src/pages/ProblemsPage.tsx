import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { CheckCircle2, Search, Cpu, Clock } from 'lucide-react';
import { apiFetch } from '../api';
import { Difficulty, LanguageInfo, ProblemListItem } from '../types';

export function ProblemsPage() {
  const [problems, setProblems] = useState<ProblemListItem[]>([]);
  const [languages, setLanguages] = useState<LanguageInfo[]>([]);
  const [search, setSearch] = useState('');
  const [difficulty, setDifficulty] = useState<Difficulty | ''>('');
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    apiFetch<LanguageInfo[]>('/languages').then(setLanguages).catch(() => {});
  }, []);

  useEffect(() => {
    setLoading(true);
    const params = new URLSearchParams();
    if (difficulty) params.set('difficulty', difficulty);
    if (search.trim()) params.set('search', search.trim());
    const qs = params.toString() ? `?${params.toString()}` : '';
    apiFetch<ProblemListItem[]>(`/problems${qs}`)
      .then(setProblems)
      .finally(() => setLoading(false));
  }, [difficulty, search]);

  const diffStyle: Record<Difficulty, string> = {
    EASY: 'text-[var(--success)] bg-[var(--success-soft)] border-[var(--success)]/30',
    MEDIUM: 'text-[var(--warn)] bg-[var(--warn-soft)] border-[var(--warn)]/30',
    HARD: 'text-[var(--danger)] bg-[var(--danger-soft)] border-[var(--danger)]/30',
  };

  return (
    <div className="max-w-7xl mx-auto px-4 py-8 space-y-6">
      <div className="flex flex-col lg:flex-row lg:items-end justify-between gap-4 pb-5 border-b border-[var(--border)]">
        <div>
          <h1
            className="text-3xl font-extrabold tracking-tight text-[var(--text)]"
            style={{ fontFamily: 'var(--font-display)' }}
          >
            Problems
          </h1>
          <p className="text-sm text-[var(--muted)] mt-1">
            {problems.length} algorithmic challenges evaluated for correctness, performance, structure, and standards.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-1.5">
          {languages.map((lang) => (
            <span
              key={lang.id}
              title={lang.runtimeAvailable ? `${lang.displayName} ready` : `${lang.displayName} (${lang.versionHint} not on local PATH)`}
              className={`inline-flex items-center gap-1.5 px-2.5 py-1 rounded-[var(--radius)] text-xs font-medium border ${
                lang.runtimeAvailable
                  ? 'bg-[var(--surface)] border-[var(--border)] text-[var(--text)]'
                  : 'bg-[var(--bg)] border-[var(--border)] text-[var(--muted)] opacity-60'
              }`}
            >
              <span
                className="w-1.5 h-1.5 rounded-full"
                style={{ backgroundColor: lang.runtimeAvailable ? 'var(--success)' : 'var(--muted)' }}
              />
              {lang.displayName}
            </span>
          ))}
        </div>
      </div>

      <div className="flex flex-col sm:flex-row gap-3">
        <div className="relative flex-1">
          <Search className="w-4 h-4 text-[var(--muted)] absolute left-3 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search by title or tag..."
            className="w-full pl-9 pr-4 py-2 rounded-[var(--radius)] bg-[var(--surface)] border border-[var(--border)] text-sm text-[var(--text)] placeholder:text-[var(--muted)] focus:outline-none focus:border-[var(--accent)]"
          />
        </div>
        <select
          value={difficulty}
          onChange={(e) => setDifficulty(e.target.value as Difficulty | '')}
          className="px-3 py-2 rounded-[var(--radius)] bg-[var(--surface)] border border-[var(--border)] text-sm text-[var(--text)] focus:outline-none focus:border-[var(--accent)]"
        >
          <option value="">All Difficulties</option>
          <option value="EASY">Easy</option>
          <option value="MEDIUM">Medium</option>
          <option value="HARD">Hard</option>
        </select>
      </div>

      <div className="bg-[var(--surface)] border border-[var(--border)] rounded-[var(--radius)] overflow-hidden">
        <table className="w-full text-left border-collapse">
          <thead>
            <tr className="border-b border-[var(--border)] text-[11px] uppercase tracking-wider text-[var(--muted)] bg-[var(--surface-alt)]">
              <th className="py-3 px-4 w-14">#</th>
              <th className="py-3 px-4">Title</th>
              <th className="py-3 px-4">Topics</th>
              <th className="py-3 px-4">Difficulty</th>
              <th className="py-3 px-4 text-right">Limits</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-[var(--border)] text-sm">
            {loading ? (
              <tr>
                <td colSpan={5} className="py-10 text-center text-[var(--muted)]">
                  Loading problems...
                </td>
              </tr>
            ) : problems.length === 0 ? (
              <tr>
                <td colSpan={5} className="py-10 text-center text-[var(--muted)]">
                  No matching problems found.
                </td>
              </tr>
            ) : (
              problems.map((p) => (
                <tr key={p.id} className="hover:bg-[var(--surface-alt)] transition">
                  <td className="py-3.5 px-4 font-bold text-[var(--muted)]">
                    <div className="flex items-center gap-2">
                      <span>{String(p.id).padStart(2, '0')}</span>
                      {p.solvedByMe && <CheckCircle2 className="w-4 h-4 text-[var(--success)]" />}
                    </div>
                  </td>
                  <td className="py-3.5 px-4 font-semibold">
                    <Link to={`/problems/${p.slug}`} className="text-[var(--text)] hover:text-[var(--accent)] transition">
                      {p.title}
                    </Link>
                  </td>
                  <td className="py-3.5 px-4">
                    <div className="flex flex-wrap gap-1.5">
                      {(p.tags || '').split(',').filter(Boolean).map((tag) => (
                        <span
                          key={tag}
                          className="px-2 py-0.5 rounded-[var(--radius)] bg-[var(--bg)] border border-[var(--border)] text-[var(--muted)] text-xs"
                        >
                          {tag.trim()}
                        </span>
                      ))}
                    </div>
                  </td>
                  <td className="py-3.5 px-4">
                    <span className={`px-2.5 py-0.5 rounded-[var(--radius)] text-xs font-semibold border ${diffStyle[p.difficulty]}`}>
                      {p.difficulty}
                    </span>
                  </td>
                  <td className="py-3.5 px-4 text-right text-xs text-[var(--muted)]">
                    <span className="inline-flex items-center gap-1 mr-3">
                      <Clock className="w-3.5 h-3.5" /> {p.timeLimitMs}ms
                    </span>
                    <span className="inline-flex items-center gap-1">
                      <Cpu className="w-3.5 h-3.5" /> {p.memoryLimitMb}MB
                    </span>
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}
