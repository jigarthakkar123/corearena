import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { Trophy, Clock } from 'lucide-react';
import { apiFetch } from '../api';
import { ContestDetail, StandingRow } from '../types';

export function ContestDetailPage() {
  const { id } = useParams<{ id: string }>();
  const [contest, setContest] = useState<ContestDetail | null>(null);
  const [standings, setStandings] = useState<StandingRow[]>([]);

  useEffect(() => {
    if (!id) return;
    apiFetch<ContestDetail>(`/contests/${id}`).then(setContest);
    apiFetch<StandingRow[]>(`/contests/${id}/standings`).then(setStandings);
  }, [id]);

  if (!contest) {
    return <div className="max-w-7xl mx-auto px-4 py-12 text-[var(--muted)]">Loading contest...</div>;
  }

  return (
    <div className="max-w-7xl mx-auto px-4 py-8 space-y-8">
      <div className="bg-[var(--surface)] border border-[var(--border)] rounded-[var(--radius)] p-6 flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div>
          <span className="text-xs font-bold uppercase tracking-wider text-[var(--accent)]">{contest.status}</span>
          <h1 className="text-2xl font-bold text-[var(--text)] mt-1" style={{ fontFamily: 'var(--font-display)' }}>
            {contest.title}
          </h1>
          <p className="text-sm text-[var(--muted)] mt-1">{contest.description}</p>
        </div>
        <div className="text-xs text-[var(--muted)] space-y-1">
          <div className="flex items-center gap-1.5">
            <Clock className="w-3.5 h-3.5" /> Starts: {new Date(contest.startTime).toLocaleString()}
          </div>
          <div className="flex items-center gap-1.5">
            <Clock className="w-3.5 h-3.5" /> Ends: {new Date(contest.endTime).toLocaleString()}
          </div>
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="lg:col-span-2 space-y-3">
          <h2 className="text-lg font-bold text-[var(--text)]" style={{ fontFamily: 'var(--font-display)' }}>
            Contest Problems
          </h2>
          <div className="bg-[var(--surface)] border border-[var(--border)] rounded-[var(--radius)] divide-y divide-[var(--border)]">
            {contest.problems.map((p) => (
              <div key={p.problemId} className="p-4 flex items-center justify-between hover:bg-[var(--surface-alt)] transition">
                <div>
                  <Link
                    to={`/problems/${p.slug}?contestId=${contest.id}`}
                    className="font-semibold text-[var(--text)] hover:text-[var(--accent)] transition"
                  >
                    {String(p.orderIndex).padStart(2, '0')}. {p.title}
                  </Link>
                  <div className="text-xs text-[var(--muted)] mt-0.5">{p.difficulty}</div>
                </div>
                <div className="flex items-center gap-3">
                  <span className="px-2.5 py-1 rounded-[var(--radius)] bg-[var(--accent-soft)] text-[var(--accent)] text-xs font-bold">
                    {p.points} pts
                  </span>
                  <Link
                    to={`/problems/${p.slug}?contestId=${contest.id}`}
                    className="px-3 py-1.5 rounded-[var(--radius)] bg-[var(--accent)] hover:bg-[var(--accent-hover)] text-xs font-semibold text-[var(--accent-text)] theme-glow"
                  >
                    Solve
                  </Link>
                </div>
              </div>
            ))}
          </div>
        </div>

        <div className="space-y-3">
          <h2 className="text-lg font-bold text-[var(--text)] flex items-center gap-2" style={{ fontFamily: 'var(--font-display)' }}>
            <Trophy className="w-5 h-5 text-[var(--accent)]" /> Standings
          </h2>
          <div className="bg-[var(--surface)] border border-[var(--border)] rounded-[var(--radius)] overflow-hidden">
            <table className="w-full text-left text-xs">
              <thead>
                <tr className="border-b border-[var(--border)] bg-[var(--surface-alt)] text-[var(--muted)] uppercase">
                  <th className="py-2.5 px-3">#</th>
                  <th className="py-2.5 px-3">User</th>
                  <th className="py-2.5 px-3 text-right">Score</th>
                  <th className="py-2.5 px-3 text-right">Penalty</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[var(--border)]">
                {standings.length === 0 ? (
                  <tr>
                    <td colSpan={4} className="py-6 text-center text-[var(--muted)]">
                      No submissions yet.
                    </td>
                  </tr>
                ) : (
                  standings.map((row) => (
                    <tr key={row.username}>
                      <td className="py-2.5 px-3 font-bold text-[var(--muted)]">{row.rank}</td>
                      <td className="py-2.5 px-3 font-semibold text-[var(--text)]">{row.username}</td>
                      <td className="py-2.5 px-3 text-right text-[var(--success)] font-bold">{row.totalScore}</td>
                      <td className="py-2.5 px-3 text-right text-[var(--muted)]">{row.totalPenaltyMinutes}m</td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </div>
  );
}
