import { useEffect, useState } from 'react';
import { BarChart3 } from 'lucide-react';
import { apiFetch } from '../api';
import { LeaderboardEntry } from '../types';

export function LeaderboardPage() {
  const [entries, setEntries] = useState<LeaderboardEntry[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    apiFetch<LeaderboardEntry[]>('/leaderboard')
      .then(setEntries)
      .finally(() => setLoading(false));
  }, []);

  return (
    <div className="max-w-5xl mx-auto px-4 py-8 space-y-6">
      <div className="pb-5 border-b border-[var(--border)]">
        <h1 className="text-3xl font-extrabold text-[var(--text)] flex items-center gap-2.5" style={{ fontFamily: 'var(--font-display)' }}>
          <BarChart3 className="w-6 h-6 text-[var(--accent)]" /> Leaderboard
        </h1>
        <p className="text-sm text-[var(--muted)] mt-1">
          Ranked by distinct problems solved and submission acceptance rate.
        </p>
      </div>

      <div className="bg-[var(--surface)] border border-[var(--border)] rounded-[var(--radius)] overflow-hidden">
        <table className="w-full text-left text-sm">
          <thead>
            <tr className="border-b border-[var(--border)] bg-[var(--surface-alt)] text-[11px] uppercase tracking-wider text-[var(--muted)]">
              <th className="py-3 px-4">Rank</th>
              <th className="py-3 px-4">User</th>
              <th className="py-3 px-4 text-right">Solved</th>
              <th className="py-3 px-4 text-right">Accepted / Total</th>
              <th className="py-3 px-4 text-right">Rate</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-[var(--border)]">
            {loading ? (
              <tr>
                <td colSpan={5} className="py-10 text-center text-[var(--muted)]">
                  Loading leaderboard...
                </td>
              </tr>
            ) : (
              entries.map((e) => (
                <tr key={e.username} className="hover:bg-[var(--surface-alt)] transition">
                  <td className="py-3.5 px-4 font-bold text-[var(--accent)]">#{e.rank}</td>
                  <td className="py-3.5 px-4">
                    <div className="font-semibold text-[var(--text)]">{e.username}</div>
                    <div className="text-xs text-[var(--muted)]">{e.fullName}</div>
                  </td>
                  <td className="py-3.5 px-4 text-right font-bold text-[var(--success)]">{e.solvedCount}</td>
                  <td className="py-3.5 px-4 text-right text-[var(--text)]">
                    {e.acceptedSubmissions} / {e.totalSubmissions}
                  </td>
                  <td className="py-3.5 px-4 text-right text-[var(--muted)]">{e.acceptanceRate}%</td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}
