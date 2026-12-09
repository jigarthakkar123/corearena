import { useEffect, useState } from 'react';
import { useParams, useSearchParams, Link } from 'react-router-dom';
import Editor from '@monaco-editor/react';
import { Play, Send, RotateCcw, CheckCircle2, Clock, Cpu, AlertTriangle } from 'lucide-react';
import { apiFetch } from '../api';
import { useAuth } from '../context/AuthContext';
import { useTheme } from '../context/ThemeContext';
import { JudgeOutcome, Language, LanguageInfo, ProblemDetail, QualityReport, Submission } from '../types';
import { VerdictBadge } from '../components/VerdictBadge';

function parseQualityReport(raw: string | null): QualityReport | null {
  if (!raw) return null;
  try {
    return JSON.parse(raw) as QualityReport;
  } catch {
    return null;
  }
}

export function ProblemDetailPage() {
  const { slug } = useParams<{ slug: string }>();
  const [searchParams] = useSearchParams();
  const contestIdParam = searchParams.get('contestId');
  const contestId = contestIdParam ? Number(contestIdParam) : null;

  const { user, refreshUser } = useAuth();
  const { monacoTheme } = useTheme();
  const [problem, setProblem] = useState<ProblemDetail | null>(null);
  const [languages, setLanguages] = useState<LanguageInfo[]>([]);
  const [language, setLanguage] = useState<Language>('JAVA');
  const [code, setCode] = useState('');
  const [leftTab, setLeftTab] = useState<'statement' | 'submissions'>('statement');
  const [mySubs, setMySubs] = useState<Submission[]>([]);

  const [running, setRunning] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [sampleOutcome, setSampleOutcome] = useState<JudgeOutcome | null>(null);
  const [activeSubmission, setActiveSubmission] = useState<Submission | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  useEffect(() => {
    apiFetch<LanguageInfo[]>('/languages').then(setLanguages).catch(() => {});
  }, []);

  useEffect(() => {
    if (!slug) return;
    apiFetch<ProblemDetail>(`/problems/${slug}`)
      .then((p) => {
        setProblem(p);
        setCode(p.templates['JAVA'] || '');
      })
      .catch((e) => setErrorMsg(e.message));
  }, [slug]);

  const loadMySubmissions = async (problemId: number) => {
    if (!user) return;
    try {
      const subs = await apiFetch<Submission[]>(`/submissions/my?problemId=${problemId}`);
      setMySubs(subs);
    } catch {
      // ignore
    }
  };

  useEffect(() => {
    if (problem && user) {
      loadMySubmissions(problem.id);
    }
  }, [problem?.id, user?.id]);

  const handleLanguageChange = (newLang: Language) => {
    setLanguage(newLang);
    if (problem) {
      setCode(problem.templates[newLang] || '');
    }
  };

  const handleReset = () => {
    if (problem) {
      setCode(problem.templates[language] || '');
    }
  };

  const handleRunSample = async () => {
    if (!problem) return;
    setRunning(true);
    setErrorMsg(null);
    setSampleOutcome(null);
    setActiveSubmission(null);
    try {
      const outcome = await apiFetch<JudgeOutcome>('/submissions/run', {
        method: 'POST',
        body: JSON.stringify({ problemId: problem.id, language, sourceCode: code }),
      });
      setSampleOutcome(outcome);
    } catch (e) {
      setErrorMsg(e instanceof Error ? e.message : 'Run failed');
    } finally {
      setRunning(false);
    }
  };

  const handleSubmit = async () => {
    if (!problem) return;
    if (!user) {
      setErrorMsg('Please sign in to submit your solution.');
      return;
    }
    setSubmitting(true);
    setErrorMsg(null);
    setSampleOutcome(null);
    try {
      let sub = await apiFetch<Submission>('/submissions', {
        method: 'POST',
        body: JSON.stringify({
          problemId: problem.id,
          contestId,
          language,
          sourceCode: code,
        }),
      });
      setActiveSubmission(sub);

      for (let attempt = 0; attempt < 30; attempt++) {
        if (sub.status === 'COMPLETED' || sub.status === 'FAILED') break;
        await new Promise((r) => setTimeout(r, 600));
        sub = await apiFetch<Submission>(`/submissions/${sub.id}`);
        setActiveSubmission(sub);
      }
      await loadMySubmissions(problem.id);
      await refreshUser();
    } catch (e) {
      setErrorMsg(e instanceof Error ? e.message : 'Submission failed');
    } finally {
      setSubmitting(false);
    }
  };

  if (!problem) {
    return (
      <div className="max-w-7xl mx-auto px-4 py-12 text-center text-[var(--muted)]">
        {errorMsg ? <span className="text-[var(--danger)]">{errorMsg}</span> : 'Loading problem...'}
      </div>
    );
  }

  const currentLangInfo = languages.find((l) => l.id === language);

  return (
    <div className="min-h-[calc(100vh-3.5rem)] lg:h-[calc(100vh-3.5rem)] flex flex-col lg:flex-row lg:overflow-hidden overflow-x-hidden">
      {/* Left Pane */}
      <div className="w-full lg:w-[44%] min-w-0 border-b lg:border-b-0 lg:border-r border-[var(--border)] flex flex-col bg-[var(--bg)] lg:overflow-hidden">
        <div className="flex items-center justify-between px-4 py-2 border-b border-[var(--border)] bg-[var(--surface)]">
          <div className="flex gap-1.5">
            <button
              onClick={() => setLeftTab('statement')}
              className={`px-3 py-1 rounded-[var(--radius)] text-xs font-semibold transition border ${
                leftTab === 'statement'
                  ? 'bg-[var(--accent-soft)] text-[var(--accent)] border-[var(--accent)]'
                  : 'text-[var(--muted)] border-transparent hover:text-[var(--text)]'
              }`}
            >
              Description
            </button>
            <button
              onClick={() => setLeftTab('submissions')}
              className={`px-3 py-1 rounded-[var(--radius)] text-xs font-semibold transition border ${
                leftTab === 'submissions'
                  ? 'bg-[var(--accent-soft)] text-[var(--accent)] border-[var(--accent)]'
                  : 'text-[var(--muted)] border-transparent hover:text-[var(--text)]'
              }`}
            >
              My Submissions ({mySubs.length})
            </button>
          </div>
          {contestId && (
            <Link
              to={`/contests/${contestId}`}
              className="text-xs text-[var(--accent)] hover:underline font-semibold"
            >
              Contest #{contestId}
            </Link>
          )}
        </div>

        <div className="flex-1 overflow-y-auto p-6 space-y-5">
          {leftTab === 'statement' ? (
            <>
              <div>
                <div className="flex items-center gap-2.5">
                  <span className="text-xl font-extrabold text-[var(--muted)]">
                    {String(problem.id).padStart(2, '0')}
                  </span>
                  <h1 className="text-xl font-bold text-[var(--text)]" style={{ fontFamily: 'var(--font-display)' }}>
                    {problem.title}
                  </h1>
                  {problem.solvedByMe && <CheckCircle2 className="w-5 h-5 text-[var(--success)]" />}
                </div>
                <div className="flex flex-wrap items-center gap-3 mt-2 text-xs text-[var(--muted)]">
                  <span className="px-2 py-0.5 rounded-[var(--radius)] bg-[var(--surface)] border border-[var(--border)] text-[var(--text)] font-semibold">
                    {problem.difficulty}
                  </span>
                  <span className="inline-flex items-center gap-1">
                    <Clock className="w-3.5 h-3.5" /> {problem.timeLimitMs} ms
                  </span>
                  <span className="inline-flex items-center gap-1">
                    <Cpu className="w-3.5 h-3.5" /> {problem.memoryLimitMb} MB
                  </span>
                </div>
              </div>

              <div className="text-sm text-[var(--text)] leading-relaxed whitespace-pre-line">
                {problem.description}
              </div>

              {problem.inputFormat && (
                <div>
                  <h3 className="text-[11px] font-bold uppercase tracking-wider text-[var(--muted)] mb-1">
                    Input Format
                  </h3>
                  <p className="text-sm text-[var(--text)] whitespace-pre-line">{problem.inputFormat}</p>
                </div>
              )}

              {problem.outputFormat && (
                <div>
                  <h3 className="text-[11px] font-bold uppercase tracking-wider text-[var(--muted)] mb-1">
                    Output Format
                  </h3>
                  <p className="text-sm text-[var(--text)] whitespace-pre-line">{problem.outputFormat}</p>
                </div>
              )}

              {problem.constraints && (
                <div>
                  <h3 className="text-[11px] font-bold uppercase tracking-wider text-[var(--muted)] mb-1">
                    Constraints
                  </h3>
                  <pre className="p-3 rounded-[var(--radius)] bg-[var(--surface)] border border-[var(--border)] text-xs text-[var(--text)] whitespace-pre-wrap">
                    {problem.constraints}
                  </pre>
                </div>
              )}

              <div className="space-y-3">
                <h3 className="text-[11px] font-bold uppercase tracking-wider text-[var(--muted)]">
                  Sample Test Cases
                </h3>
                {problem.sampleCases.map((tc, idx) => (
                  <div key={tc.id} className="rounded-[var(--radius)] bg-[var(--surface)] border border-[var(--border)] p-3 space-y-2">
                    <div className="text-xs font-bold text-[var(--muted)]">Example {idx + 1}</div>
                    <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs">
                      <div>
                        <div className="text-[var(--muted)] mb-1">Input</div>
                        <pre className="p-2 rounded-[var(--radius)] bg-[var(--bg)] border border-[var(--border)] text-[var(--text)] overflow-x-auto">
                          {tc.inputData}
                        </pre>
                      </div>
                      <div>
                        <div className="text-[var(--muted)] mb-1">Expected Output</div>
                        <pre className="p-2 rounded-[var(--radius)] bg-[var(--bg)] border border-[var(--border)] text-[var(--success)] overflow-x-auto">
                          {tc.expectedOutput}
                        </pre>
                      </div>
                    </div>
                  </div>
                ))}
              </div>
            </>
          ) : (
            <div className="space-y-3">
              {!user ? (
                <p className="text-sm text-[var(--muted)]">Sign in to view your submissions.</p>
              ) : mySubs.length === 0 ? (
                <p className="text-sm text-[var(--muted)]">No submissions for this problem yet.</p>
              ) : (
                mySubs.map((s) => (
                  <div
                    key={s.id}
                    className="p-3 rounded-[var(--radius)] bg-[var(--surface)] border border-[var(--border)] flex items-center justify-between text-xs"
                  >
                    <div className="space-y-1">
                      <div className="flex items-center gap-2">
                        <VerdictBadge verdict={s.verdict} status={s.status} />
                        <span className="text-[var(--muted)] font-mono">{s.language}</span>
                        {s.qualityScore != null && (
                          <span className="font-semibold text-[var(--accent)]">Quality {s.qualityScore}/100</span>
                        )}
                      </div>
                      <div className="text-[var(--muted)]">
                        {s.passedCases}/{s.totalCases} cases · {s.executionTimeMs ?? 0} ms
                      </div>
                    </div>
                    <button
                      onClick={() => {
                        setLanguage(s.language);
                        setCode(s.sourceCode);
                      }}
                      className="px-2.5 py-1 rounded-[var(--radius)] bg-[var(--bg)] border border-[var(--border)] hover:border-[var(--accent)] text-[var(--text)] font-medium"
                    >
                      Load Code
                    </button>
                  </div>
                ))
              )}
            </div>
          )}
        </div>
      </div>

      {/* Right Pane: Code Editor + Output Console */}
      <div className="flex-1 min-w-0 flex flex-col bg-[var(--bg)] overflow-hidden">
        <div className="flex items-center justify-between px-4 py-2 border-b border-[var(--border)] bg-[var(--surface)]">
          <div className="flex items-center gap-3">
            <select
              value={language}
              onChange={(e) => handleLanguageChange(e.target.value as Language)}
              className="px-3 py-1.5 rounded-[var(--radius)] bg-[var(--bg)] border border-[var(--border)] text-xs font-semibold text-[var(--text)] focus:outline-none focus:border-[var(--accent)]"
            >
              {languages.length > 0 ? (
                languages.map((l) => (
                  <option key={l.id} value={l.id}>
                    {l.displayName} {l.runtimeAvailable ? '(ready)' : '(docker/toolchain)'}
                  </option>
                ))
              ) : (
                <option value="JAVA">Java</option>
              )}
            </select>
            {currentLangInfo && !currentLangInfo.runtimeAvailable && (
              <span className="hidden sm:inline-flex items-center gap-1 text-xs text-[var(--warn)]">
                <AlertTriangle className="w-3.5 h-3.5" />
                {currentLangInfo.versionHint} not on local PATH
              </span>
            )}
          </div>

          <div className="flex items-center gap-2">
            <button
              onClick={handleReset}
              title="Reset to starter boilerplate"
              className="p-1.5 rounded-[var(--radius)] text-[var(--muted)] hover:text-[var(--text)] border border-transparent hover:border-[var(--border)] transition"
            >
              <RotateCcw className="w-4 h-4" />
            </button>
            <button
              onClick={handleRunSample}
              disabled={running || submitting}
              className="flex items-center gap-1.5 px-3 py-1.5 rounded-[var(--radius)] bg-[var(--bg)] border border-[var(--border)] hover:border-[var(--accent)] disabled:opacity-50 text-xs font-semibold text-[var(--text)] transition"
            >
              <Play className="w-3.5 h-3.5 text-[var(--accent)]" />
              {running ? 'Running...' : 'Run Sample'}
            </button>
            <button
              onClick={handleSubmit}
              disabled={running || submitting}
              className="flex items-center gap-1.5 px-4 py-1.5 rounded-[var(--radius)] bg-[var(--accent)] hover:bg-[var(--accent-hover)] disabled:opacity-50 text-xs font-semibold text-[var(--accent-text)] transition theme-glow"
            >
              <Send className="w-3.5 h-3.5" />
              {submitting ? 'Judging...' : 'Submit'}
            </button>
          </div>
        </div>

        <div className="flex-1 min-h-[260px] lg:min-h-0">
          <Editor
            height="100%"
            theme={monacoTheme}
            language={currentLangInfo?.monacoId || 'java'}
            value={code}
            onChange={(val) => setCode(val ?? '')}
            options={{
              fontSize: 13,
              fontFamily: "'JetBrains Mono', monospace",
              wordWrap: 'on',
              minimap: { enabled: false },
              scrollBeyondLastLine: false,
              automaticLayout: true,
              padding: { top: 12 },
            }}
          />
        </div>

        {(errorMsg || sampleOutcome || activeSubmission) && (
          <div className="max-h-[45%] lg:max-h-[44%] border-t border-[var(--border)] bg-[var(--surface)] overflow-y-auto overflow-x-hidden p-3.5 space-y-2.5">
            {errorMsg && (
              <div className="p-3 rounded-[var(--radius)] bg-[var(--danger-soft)] border border-[var(--danger)]/40 text-[var(--danger)] text-xs font-medium">
                {errorMsg}
              </div>
            )}

            {activeSubmission && (() => {
              const report = parseQualityReport(activeSubmission.qualityReport);
              return (
                <div className="space-y-3">
                  <div className="flex items-center justify-between flex-wrap gap-2">
                    <div className="flex items-center gap-2.5">
                      <span className="text-xs font-bold text-[var(--muted)]">Submission #{activeSubmission.id}</span>
                      <VerdictBadge verdict={activeSubmission.verdict} status={activeSubmission.status} />
                      {activeSubmission.qualityScore != null && (
                        <span className="px-2.5 py-0.5 rounded-[var(--radius)] text-xs font-bold bg-[var(--accent-soft)] text-[var(--accent)] border border-[var(--accent)]/40">
                          Quality Score: {activeSubmission.qualityScore}/100
                        </span>
                      )}
                    </div>
                    <div className="text-xs text-[var(--muted)]">
                      Passed: <span className="text-[var(--text)] font-bold">{activeSubmission.passedCases}/{activeSubmission.totalCases}</span>
                      {activeSubmission.executionTimeMs != null && ` · ${activeSubmission.executionTimeMs} ms`}
                    </div>
                  </div>
                  {activeSubmission.compilerOutput && (
                    <pre className="p-3 rounded-[var(--radius)] bg-[var(--bg)] border border-[var(--danger)]/40 text-xs text-[var(--danger)] whitespace-pre-wrap">
                      {activeSubmission.compilerOutput}
                    </pre>
                  )}
                  {report && report.categories && (
                    <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                      {report.categories.map((cat) => (
                        <div key={cat.name} className="min-w-0 p-2.5 rounded-[var(--radius)] bg-[var(--bg)] border border-[var(--border)] text-xs space-y-1">
                          <div className="flex items-center justify-between gap-2 font-bold">
                            <span className="text-[var(--text)] truncate">{cat.name}</span>
                            <span className="text-[var(--accent)] shrink-0">{cat.score}/{cat.max}</span>
                          </div>
                          <div className="w-full h-1.5 bg-[var(--surface-alt)] overflow-hidden">
                            <div
                              className="h-full bg-[var(--accent)]"
                              style={{ width: `${Math.round((cat.score / cat.max) * 100)}%` }}
                            />
                          </div>
                          <p className="text-[var(--muted)] leading-snug break-words">{cat.feedback}</p>
                        </div>
                      ))}
                    </div>
                  )}
                </div>
              );
            })()}

            {sampleOutcome && (
              <div className="space-y-3">
                <div className="flex items-center justify-between">
                  <div className="flex items-center gap-2">
                    <span className="text-xs font-bold text-[var(--muted)]">Sample Run</span>
                    <VerdictBadge verdict={sampleOutcome.verdict} />
                  </div>
                  <span className="text-xs text-[var(--muted)]">
                    {sampleOutcome.passedCases}/{sampleOutcome.totalCases} passed · {sampleOutcome.maxExecutionTimeMs} ms
                  </span>
                </div>

                {sampleOutcome.compilerOutput && (
                  <pre className="p-3 rounded-[var(--radius)] bg-[var(--bg)] border border-[var(--danger)]/40 text-xs text-[var(--danger)] whitespace-pre-wrap">
                    {sampleOutcome.compilerOutput}
                  </pre>
                )}

                <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
                  {sampleOutcome.sampleResults.map((r) => (
                    <div key={r.index} className="p-3 rounded-[var(--radius)] bg-[var(--bg)] border border-[var(--border)] text-xs space-y-1.5">
                      <div className="flex items-center justify-between">
                        <span className="font-bold text-[var(--text)]">Case {r.index}</span>
                        <VerdictBadge verdict={r.verdict} />
                      </div>
                      <div className="text-[var(--muted)]">
                        Expected: <code className="text-[var(--success)]">{r.expectedOutput}</code>
                      </div>
                      <div className="text-[var(--muted)]">
                        Actual: <code className={r.verdict === 'ACCEPTED' ? 'text-[var(--success)]' : 'text-[var(--danger)]'}>{r.actualOutput || '(empty)'}</code>
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            )}
          </div>
        )}
      </div>
    </div>
  );
}
