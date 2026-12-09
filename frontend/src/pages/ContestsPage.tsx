import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Trophy, Calendar, ArrowRight } from 'lucide-react';
import { apiFetch } from '../api';
import { ContestSummary } from '../types';

export function ContestsPage() {
  const [contests, setContests] = useState<ContestSummary[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    apiFetch<ContestSummary[]>('/contests')
      .then(setContests)
      .finally(() => setLoading(false));
  }, []);

  const badgeStyle = (status: ContestSummary['status']) => {
    if (status === 'ACTIVE') return 'bg-[var(--success-soft)] text-[var(--success)] border-[var(--success)]/40';
    if (status === 'UPCOMING') return 'bg-[var(--accent-soft)] text-[var(--accent)] border-[var(--accent)]/40';
    return 'bg-[var(--surface-alt)] text-[var(--muted)] border-[var(--border)]';
  };

  return (
    <div className="max-w-7xl mx-auto px-4 py-8 space-y-6">
      <div className="pb-5 border-b border-[var(--border)]">
        <h1 className="text-3xl font-extrabold text-[var(--text)] flex items-center gap-2.5" style={{ fontFamily: 'var(--font-display)' }}>
          <Trophy className="w-6 h-6 text-[var(--accent)]" /> Contests
        </h1>
        <p className="text-sm text-[var(--muted)] mt-1">
          Timed algorithmic sprints with live standings and multi-language judging.
        </p>
      </div>

      {loading ? (
        <div className="text-[var(--muted)] text-sm">Loading contests...</div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {contests.map((c) => (
            <Link
              key={c.id}
              to={`/contests/${c.id}`}
              className="group bg-[var(--surface)] border border-[var(--border)] hover:border-[var(--accent)] rounded-[var(--radius)] p-6 transition flex flex-col justify-between gap-4"
            >
              <div className="space-y-2">
                <div className="flex items-center justify-between gap-2">
                  <span className={`px-2.5 py-0.5 rounded-[var(--radius)] text-xs font-semibold border ${badgeStyle(c.status)}`}>
                    {c.status}
                  </span>
                  <span className="text-xs text-[var(--muted)]">{c.problemCount} problems</span>
                </div>
                <h2 className="text-lg font-bold text-[var(--text)] group-hover:text-[var(--accent)] transition" style={{ fontFamily: 'var(--font-display)' }}>
                  {c.title}
                </h2>
                <p className="text-sm text-[var(--muted)]">{c.description}</p>
              </div>

              <div className="flex items-center justify-between pt-3 border-t border-[var(--border)] text-xs text-[var(--muted)]">
                <span className="inline-flex items-center gap-1.5">
                  <Calendar className="w-3.5 h-3.5" />
                  {new Date(c.startTime).toLocaleString()}
                </span>
                <span className="inline-flex items-center gap-1 text-[var(--accent)] font-semibold">
                  Enter <ArrowRight className="w-3.5 h-3.5" />
                </span>
              </div>
            </Link>
          ))}
        </div>
      )}
    </div>
  );
}
