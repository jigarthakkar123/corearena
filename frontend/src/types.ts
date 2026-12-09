export type Role = 'PARTICIPANT' | 'ADMIN';
export type Difficulty = 'EASY' | 'MEDIUM' | 'HARD';
export type Language = 'JAVA' | 'PYTHON' | 'NODEJS' | 'CPP' | 'CSHARP' | 'PHP';
export type SubmissionStatus = 'PENDING' | 'RUNNING' | 'COMPLETED' | 'FAILED';
export type Verdict =
  | 'ACCEPTED'
  | 'WRONG_ANSWER'
  | 'TIME_LIMIT_EXCEEDED'
  | 'COMPILATION_ERROR'
  | 'RUNTIME_ERROR'
  | 'SYSTEM_ERROR';

export interface UserSummary {
  id: number;
  username: string;
  email: string;
  fullName: string;
  role: Role;
  solvedCount: number;
  totalSubmissions: number;
  acceptedSubmissions: number;
}

export interface LanguageInfo {
  id: Language;
  displayName: string;
  monacoId: string;
  fileName: string;
  versionHint: string;
  runtimeAvailable: boolean;
}

export interface ProblemListItem {
  id: number;
  title: string;
  slug: string;
  difficulty: Difficulty;
  tags: string;
  timeLimitMs: number;
  memoryLimitMb: number;
  solvedByMe: boolean;
}

export interface SampleCase {
  id: number;
  inputData: string;
  expectedOutput: string;
  orderIndex: number;
}

export interface ProblemDetail {
  id: number;
  title: string;
  slug: string;
  difficulty: Difficulty;
  description: string;
  constraints: string;
  inputFormat: string;
  outputFormat: string;
  tags: string;
  timeLimitMs: number;
  memoryLimitMb: number;
  sampleCases: SampleCase[];
  templates: Record<Language, string>;
  solvedByMe: boolean;
}

export interface SampleCaseResult {
  index: number;
  input: string;
  expectedOutput: string;
  actualOutput: string;
  verdict: Verdict;
  executionTimeMs: number;
}

export interface JudgeOutcome {
  verdict: Verdict;
  passedCases: number;
  totalCases: number;
  maxExecutionTimeMs: number;
  compilerOutput: string | null;
  sampleResults: SampleCaseResult[];
}

export interface Submission {
  id: number;
  problemId: number;
  problemTitle: string;
  problemSlug: string;
  contestId: number | null;
  username: string;
  language: Language;
  sourceCode: string;
  status: SubmissionStatus;
  verdict: Verdict | null;
  passedCases: number;
  totalCases: number;
  executionTimeMs: number | null;
  compilerOutput: string | null;
  qualityScore: number | null;
  qualityReport: string | null;
  createdAt: string;
}

export interface QualityCategory {
  name: string;
  score: number;
  max: number;
  feedback: string;
}

export interface QualityReport {
  totalScore: number;
  categories: QualityCategory[];
}

export interface ContestSummary {
  id: number;
  title: string;
  description: string;
  startTime: string;
  endTime: string;
  status: 'UPCOMING' | 'ACTIVE' | 'ENDED';
  problemCount: number;
}

export interface ContestDetail extends ContestSummary {
  problems: {
    problemId: number;
    title: string;
    slug: string;
    difficulty: Difficulty;
    points: number;
    orderIndex: number;
  }[];
}

export interface StandingRow {
  rank: number;
  username: string;
  totalScore: number;
  solvedCount: number;
  totalPenaltyMinutes: number;
}

export interface LeaderboardEntry {
  rank: number;
  username: string;
  fullName: string;
  solvedCount: number;
  acceptedSubmissions: number;
  totalSubmissions: number;
  acceptanceRate: number;
}
