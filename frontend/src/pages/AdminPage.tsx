import { useEffect, useState } from 'react';
import { ShieldCheck, Plus, Trash2 } from 'lucide-react';
import { apiFetch } from '../api';
import { Difficulty, Language, ProblemListItem } from '../types';

export function AdminPage() {
  const [stats, setStats] = useState<Record<string, number>>({});
  const [problems, setProblems] = useState<ProblemListItem[]>([]);
  const [message, setMessage] = useState<string | null>(null);

  const [title, setTitle] = useState('');
  const [difficulty, setDifficulty] = useState<Difficulty>('EASY');
  const [tags, setTags] = useState('Arrays');
  const [description, setDescription] = useState('');
  const [sampleInput, setSampleInput] = useState('2 3');
  const [sampleOutput, setSampleOutput] = useState('5');
  const [hiddenInput, setHiddenInput] = useState('10 20');
  const [hiddenOutput, setHiddenOutput] = useState('30');
  const [javaTemplate, setJavaTemplate] = useState('import java.util.*;\npublic class Main {\n  public static void main(String[] args) {\n    Scanner sc = new Scanner(System.in);\n    // Write your solution here\n  }\n}');
  const [pythonTemplate, setPythonTemplate] = useState('import sys\n# Write your solution here');

  const loadAll = () => {
    apiFetch<Record<string, number>>('/admin/stats').then(setStats).catch(() => {});
    apiFetch<ProblemListItem[]>('/problems').then(setProblems).catch(() => {});
  };

  useEffect(() => {
    loadAll();
  }, []);

  const handleCreateProblem = async (e: React.FormEvent) => {
    e.preventDefault();
    setMessage(null);
    const templates: Partial<Record<Language, string>> = {
      JAVA: javaTemplate,
      PYTHON: pythonTemplate,
      NODEJS: "const fs = require('fs');\n// Write your solution here",
      CPP: '#include <iostream>\nusing namespace std;\nint main() {\n  // Write your solution here\n  return 0;\n}',
      CSHARP: 'using System;\npublic class Program {\n  public static void Main() {\n    // Write your solution here\n  }\n}',
      PHP: '<?php\n// Write your solution here',
    };

    try {
      await apiFetch('/admin/problems', {
        method: 'POST',
        body: JSON.stringify({
          title,
          difficulty,
          tags,
          description,
          timeLimitMs: 2000,
          memoryLimitMb: 256,
          templates,
          testCases: [
            { inputData: sampleInput, expectedOutput: sampleOutput, isSample: true },
            { inputData: hiddenInput, expectedOutput: hiddenOutput, isSample: false },
          ],
        }),
      });
      setMessage(`Problem "${title}" created successfully.`);
      setTitle('');
      setDescription('');
      loadAll();
    } catch (err) {
      setMessage(err instanceof Error ? err.message : 'Failed to create problem');
    }
  };

  const handleDeleteProblem = async (id: number) => {
    await apiFetch(`/admin/problems/${id}`, { method: 'DELETE' });
    loadAll();
  };

  return (
    <div className="max-w-7xl mx-auto px-4 py-8 space-y-8">
      <div className="pb-5 border-b border-[var(--border)]">
        <h1 className="text-3xl font-extrabold text-[var(--text)] flex items-center gap-2.5" style={{ fontFamily: 'var(--font-display)' }}>
          <ShieldCheck className="w-6 h-6 text-[var(--accent)]" /> Admin
        </h1>
        <p className="text-sm text-[var(--muted)] mt-1">Manage problems, test cases, and platform metrics.</p>
      </div>

      <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
        {[
          ['Total Users', stats.totalUsers ?? 0],
          ['Problems', stats.totalProblems ?? 0],
          ['Submissions', stats.totalSubmissions ?? 0],
          ['Contests', stats.totalContests ?? 0],
        ].map(([label, value]) => (
          <div key={String(label)} className="bg-[var(--surface)] border border-[var(--border)] rounded-[var(--radius)] p-4">
            <div className="text-xs text-[var(--muted)]">{label}</div>
            <div className="text-2xl font-bold text-[var(--text)] mt-1">{value}</div>
          </div>
        ))}
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <form onSubmit={handleCreateProblem} className="bg-[var(--surface)] border border-[var(--border)] rounded-[var(--radius)] p-6 space-y-4">
          <h2 className="text-lg font-bold text-[var(--text)] flex items-center gap-2" style={{ fontFamily: 'var(--font-display)' }}>
            <Plus className="w-5 h-5 text-[var(--accent)]" /> Create Problem
          </h2>
          {message && (
            <div className="p-3 rounded-[var(--radius)] bg-[var(--accent-soft)] border border-[var(--accent)]/40 text-[var(--accent)] text-xs font-medium">
              {message}
            </div>
          )}
          <div className="grid grid-cols-2 gap-3">
            <input
              required
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="Problem Title"
              className="px-3 py-2 rounded-[var(--radius)] bg-[var(--bg)] border border-[var(--border)] text-sm text-[var(--text)]"
            />
            <select
              value={difficulty}
              onChange={(e) => setDifficulty(e.target.value as Difficulty)}
              className="px-3 py-2 rounded-[var(--radius)] bg-[var(--bg)] border border-[var(--border)] text-sm text-[var(--text)]"
            >
              <option value="EASY">EASY</option>
              <option value="MEDIUM">MEDIUM</option>
              <option value="HARD">HARD</option>
            </select>
          </div>
          <input
            value={tags}
            onChange={(e) => setTags(e.target.value)}
            placeholder="Tags (comma-separated)"
            className="w-full px-3 py-2 rounded-[var(--radius)] bg-[var(--bg)] border border-[var(--border)] text-sm text-[var(--text)]"
          />
          <textarea
            required
            rows={3}
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            placeholder="Problem description..."
            className="w-full px-3 py-2 rounded-[var(--radius)] bg-[var(--bg)] border border-[var(--border)] text-sm text-[var(--text)]"
          />
          <div className="grid grid-cols-2 gap-3 text-xs">
            <div>
              <label className="text-[var(--muted)] block mb-1">Sample Input</label>
              <textarea rows={2} value={sampleInput} onChange={(e) => setSampleInput(e.target.value)} className="w-full p-2 rounded-[var(--radius)] bg-[var(--bg)] border border-[var(--border)] text-[var(--text)] font-mono" />
            </div>
            <div>
              <label className="text-[var(--muted)] block mb-1">Sample Expected Output</label>
              <textarea rows={2} value={sampleOutput} onChange={(e) => setSampleOutput(e.target.value)} className="w-full p-2 rounded-[var(--radius)] bg-[var(--bg)] border border-[var(--border)] text-[var(--text)] font-mono" />
            </div>
            <div>
              <label className="text-[var(--muted)] block mb-1">Hidden Input</label>
              <textarea rows={2} value={hiddenInput} onChange={(e) => setHiddenInput(e.target.value)} className="w-full p-2 rounded-[var(--radius)] bg-[var(--bg)] border border-[var(--border)] text-[var(--text)] font-mono" />
            </div>
            <div>
              <label className="text-[var(--muted)] block mb-1">Hidden Expected Output</label>
              <textarea rows={2} value={hiddenOutput} onChange={(e) => setHiddenOutput(e.target.value)} className="w-full p-2 rounded-[var(--radius)] bg-[var(--bg)] border border-[var(--border)] text-[var(--text)] font-mono" />
            </div>
          </div>
          <div className="grid grid-cols-2 gap-3 text-xs">
            <div>
              <label className="text-[var(--muted)] block mb-1">Java Boilerplate</label>
              <textarea rows={3} value={javaTemplate} onChange={(e) => setJavaTemplate(e.target.value)} className="w-full p-2 rounded-[var(--radius)] bg-[var(--bg)] border border-[var(--border)] text-[var(--text)] font-mono" />
            </div>
            <div>
              <label className="text-[var(--muted)] block mb-1">Python Boilerplate</label>
              <textarea rows={3} value={pythonTemplate} onChange={(e) => setPythonTemplate(e.target.value)} className="w-full p-2 rounded-[var(--radius)] bg-[var(--bg)] border border-[var(--border)] text-[var(--text)] font-mono" />
            </div>
          </div>
          <button type="submit" className="w-full py-2 rounded-[var(--radius)] bg-[var(--accent)] hover:bg-[var(--accent-hover)] text-sm font-semibold text-[var(--accent-text)] theme-glow">
            Create Problem
          </button>
        </form>

        <div className="bg-[var(--surface)] border border-[var(--border)] rounded-[var(--radius)] p-6 space-y-4">
          <h2 className="text-lg font-bold text-[var(--text)]" style={{ fontFamily: 'var(--font-display)' }}>
            Problems ({problems.length})
          </h2>
          <div className="divide-y divide-[var(--border)]">
            {problems.map((p) => (
              <div key={p.id} className="py-3 flex items-center justify-between text-sm">
                <div>
                  <div className="font-semibold text-[var(--text)]">{String(p.id).padStart(2, '0')}. {p.title}</div>
                  <div className="text-xs text-[var(--muted)]">{p.difficulty} · {p.tags}</div>
                </div>
                <button
                  onClick={() => handleDeleteProblem(p.id)}
                  className="p-1.5 rounded-[var(--radius)] text-[var(--muted)] hover:text-[var(--danger)] hover:bg-[var(--bg)]"
                  title="Delete problem"
                >
                  <Trash2 className="w-4 h-4" />
                </button>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
