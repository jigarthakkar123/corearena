import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { History, Code } from 'lucide-react';
import { API_BASE, apiFetch, getAuthToken } from '../api';
import { Submission } from '../types';
import { VerdictBadge } from '../components/VerdictBadge';

export function SubmissionsPage() {
  const [submissions, setSubmissions] = useState<Submission[]>([]);
  const [selected, setSelected] = useState<Submission | null>(null);
  const [loading, setLoading] = useState(true);
  const [liveConnected, setLiveConnected] = useState(false);

  useEffect(() => {
    apiFetch<Submission[]>('/submissions/my')
      .then(setSubmissions)
      .finally(() => setLoading(false));

    const token = getAuthToken();
    if (!token) return;
    const es = new EventSource(`${API_BASE}/submissions/stream?token=${encodeURIComponent(token)}`);
    es.addEventListener('connected', () => setLiveConnected(true));
    es.addEventListener('submission', (evt) => {
      try {
        const updated = JSON.parse((evt as MessageEvent).data) as Submission;
        setSubmissions((prev) => {
          const idx = prev.findIndex((s) => s.id === updated.id);
          if (idx >= 0) {
            const copy = [...prev];
            copy[idx] = updated;
            return copy;
          }
          return [updated, ...prev];
        });
      } catch {
        // ignore malformed event
      }
    });
    es.onerror = () => setLiveConnected(false);
    return () => es.close();
  }, []);

  return (
    <div className="max-w-7xl mx-auto px-4 py-8 space-y-6">
      <div className="pb-5 border-b border-[var(--border)] flex items-end justify-between gap-4">
        <div>
          <h1 className="text-3xl font-extrabold text-[var(--text)] flex items-center gap-2.5" style={{ fontFamily: 'var(--font-display)' }}>
            <History className="w-6 h-6 text-[var(--accent)]" /> My Submissions
          </h1>
          <p className="text-sm text-[var(--muted)] mt-1">Verdicts, quality scores, execution times, and submitted code.</p>
        </div>
        {liveConnected && (
          <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-[var(--radius)] bg-[var(--success-soft)] text-[var(--success)] border border-[var(--success)]/30 text-xs font-semibold">
            <span className="w-1.5 h-1.5 rounded-full bg-[var(--success)] animate-pulse" />
            Live Sync
          </span>
        )}
      </div>

      <div className="bg-[var(--surface)] border border-[var(--border)] rounded-[var(--radius)] overflow-hidden">
        <table className="w-full text-left text-sm">
          <thead>
            <tr className="border-b border-[var(--border)] bg-[var(--surface-alt)] text-[11px] uppercase tracking-wider text-[var(--muted)]">
              <th className="py-3 px-4">Time</th>
              <th className="py-3 px-4">Problem</th>
              <th className="py-3 px-4">Language</th>
              <th className="py-3 px-4">Verdict</th>
              <th className="py-3 px-4">Quality</th>
              <th className="py-3 px-4">Cases</th>
              <th className="py-3 px-4 text-right">Code</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-[var(--border)]">
            {loading ? (
              <tr>
                <td colSpan={7} className="py-10 text-center text-[var(--muted)]">Loading submissions...</td>
              </tr>
            ) : submissions.length === 0 ? (
              <tr>
                <td colSpan={7} className="py-10 text-center text-[var(--muted)]">No submissions yet.</td>
              </tr>
            ) : (
              submissions.map((s) => (
                <tr key={s.id} className="hover:bg-[var(--surface-alt)] transition">
                  <td className="py-3 px-4 text-xs text-[var(--muted)]">{new Date(s.createdAt).toLocaleString()}</td>
                  <td className="py-3 px-4 font-semibold">
                    <Link to={`/problems/${s.problemSlug}`} className="text-[var(--text)] hover:text-[var(--accent)]">
                      {s.problemTitle}
                    </Link>
                  </td>
                  <td className="py-3 px-4 font-mono text-xs text-[var(--text)]">{s.language}</td>
                  <td className="py-3 px-4">
                    <VerdictBadge verdict={s.verdict} status={s.status} />
                  </td>
                  <td className="py-3 px-4 text-xs font-bold text-[var(--accent)]">
                    {s.qualityScore != null ? `${s.qualityScore}/100` : '—'}
                  </td>
                  <td className="py-3 px-4 text-xs text-[var(--muted)]">
                    {s.passedCases}/{s.totalCases} {s.executionTimeMs != null ? `(${s.executionTimeMs} ms)` : ''}
                  </td>
                  <td className="py-3 px-4 text-right">
                    <button
                      onClick={() => setSelected(s)}
                      className="inline-flex items-center gap-1 px-2.5 py-1 rounded-[var(--radius)] bg-[var(--bg)] border border-[var(--border)] hover:border-[var(--accent)] text-xs font-medium text-[var(--text)]"
                    >
                      <Code className="w-3.5 h-3.5" /> View
                    </button>
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>

      {selected && (
        <div className="fixed inset-0 z-50 bg-black/70 flex items-center justify-center p-4" onClick={() => setSelected(null)}>
          <div className="w-full max-w-3xl bg-[var(--surface)] border border-[var(--border)] rounded-[var(--radius)] p-6 space-y-4" onClick={(e) => e.stopPropagation()}>
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-3">
                <h2 className="font-bold text-[var(--text)]">{selected.problemTitle} ({selected.language})</h2>
                <VerdictBadge verdict={selected.verdict} status={selected.status} />
              </div>
              <button onClick={() => setSelected(null)} className="text-xs font-semibold text-[var(--muted)] hover:text-[var(--text)]">
                Close
              </button>
            </div>
            <pre className="p-4 rounded-[var(--radius)] bg-[var(--bg)] border border-[var(--border)] text-xs text-[var(--text)] overflow-auto max-h-96">
              {selected.sourceCode}
            </pre>
            {selected.compilerOutput && (
              <pre className="p-3 rounded-[var(--radius)] bg-[var(--danger-soft)] border border-[var(--danger)]/40 text-xs text-[var(--danger)] overflow-auto max-h-40">
                {selected.compilerOutput}
              </pre>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
