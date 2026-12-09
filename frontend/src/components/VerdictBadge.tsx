import { SubmissionStatus, Verdict } from '../types';

export function VerdictBadge({ verdict, status }: { verdict: Verdict | null; status?: SubmissionStatus }) {
  if (status === 'PENDING' || status === 'RUNNING') {
    return (
      <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-[var(--radius)] text-xs font-semibold bg-[var(--warn-soft)] text-[var(--warn)] border border-[var(--warn)]/40">
        <span className="w-1.5 h-1.5 rounded-full bg-[var(--warn)] animate-pulse" />
        {status}
      </span>
    );
  }

  const labels: Record<Verdict, string> = {
    ACCEPTED: 'Accepted',
    WRONG_ANSWER: 'Wrong Answer',
    TIME_LIMIT_EXCEEDED: 'Time Limit Exceeded',
    COMPILATION_ERROR: 'Compilation Error',
    RUNTIME_ERROR: 'Runtime Error',
    SYSTEM_ERROR: 'System Error',
  };

  const v = verdict ?? 'SYSTEM_ERROR';
  const tone =
    v === 'ACCEPTED'
      ? 'bg-[var(--success-soft)] text-[var(--success)] border-[var(--success)]/40'
      : v === 'TIME_LIMIT_EXCEEDED'
        ? 'bg-[var(--warn-soft)] text-[var(--warn)] border-[var(--warn)]/40'
        : 'bg-[var(--danger-soft)] text-[var(--danger)] border-[var(--danger)]/40';

  return (
    <span className={`inline-flex items-center px-2.5 py-0.5 rounded-[var(--radius)] text-xs font-semibold border ${tone}`}>
      {labels[v]}
    </span>
  );
}
