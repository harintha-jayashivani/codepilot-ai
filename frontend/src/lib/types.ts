export type Language = "JAVA" | "PYTHON" | "JAVASCRIPT" | "TYPESCRIPT" | "MIXED";
export type CodeLanguage = Exclude<Language, "MIXED">;
export type Severity = "CRITICAL" | "HIGH" | "MEDIUM" | "LOW" | "INFO";
export type FindingSource = "STATIC" | "AI";
export type AnalysisType = "REVIEW" | "BUG_DETECTION" | "EXPLANATION" | "TEST_GENERATION" | "REPOSITORY";
export type AnalysisStatus = "COMPLETED" | "PARTIAL" | "FAILED";
export type TestFramework = "JUNIT5" | "PYTEST" | "JEST" | "VITEST";

export interface User {
  id: number;
  email: string;
  displayName: string;
  role: string;
  createdAt: string;
}

export interface Settings {
  theme: "DARK" | "LIGHT" | "SYSTEM";
  defaultLanguage: CodeLanguage;
  storeSourceCode: boolean;
  testFrameworkJs: "JEST" | "VITEST";
}

export interface Capabilities {
  aiAvailable: boolean;
  aiProvider: string;
  aiModel?: string;
  githubOAuthConfigured: boolean;
  staticTools: string[];
  maxSourceChars: number;
}

export interface Finding {
  id: number;
  source: FindingSource;
  ruleId?: string;
  title: string;
  description: string;
  severity: Severity;
  category: string;
  fileName?: string;
  lineStart?: number;
  lineEnd?: number;
  explanation?: string;
  recommendation?: string;
  suggestedCode?: string;
}

export interface GeneratedTest {
  id: number;
  framework: string;
  name: string;
  type: "NORMAL" | "EDGE_CASE" | "BOUNDARY" | "INVALID_INPUT" | "EXCEPTION";
  description: string;
  code: string;
  explanation?: string;
}

export interface Message {
  id: number;
  role: "USER" | "ASSISTANT";
  content: string;
  createdAt: string;
}

export interface ExplanationResult {
  overview: string;
  lineByLine: { lineStart: number; lineEnd: number; explanation: string }[];
  functions: { name: string; signature: string; purpose: string; parameters: string; returns: string; lineStart: number }[];
  algorithm: { name: string; description: string; timeComplexity: string; spaceComplexity: string };
  executionFlow: string[];
  dependencies: { name: string; purpose: string }[];
}

export interface AnalysisDetail {
  id: number;
  type: AnalysisType;
  language: Language;
  title: string;
  fileName?: string;
  sourceCode?: string;
  lineCount: number;
  status: AnalysisStatus;
  summary?: string;
  qualityScore?: number;
  // Shape depends on `type`; see the result components.
  result?: Record<string, unknown>;
  findings: Finding[];
  tests: GeneratedTest[];
  messages: Message[];
  repositoryId?: number;
  aiProvider?: string;
  aiModel?: string;
  inputTokens?: number;
  outputTokens?: number;
  durationMs?: number;
  errorMessage?: string;
  followUpAvailable: boolean;
  createdAt: string;
}

export interface AnalysisSummary {
  id: number;
  type: AnalysisType;
  language: Language;
  title: string;
  fileName?: string;
  status: AnalysisStatus;
  qualityScore?: number;
  findingCount: number;
  severityCounts: Partial<Record<Severity, number>>;
  repositoryId?: number;
  createdAt: string;
}

export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface Activity {
  id: number;
  analysisId?: number;
  eventType: "CREATED" | "FOLLOW_UP" | "DELETED" | "REPO_ANALYZED";
  analysisType?: AnalysisType;
  description: string;
  createdAt: string;
}

export interface Analytics {
  totalAnalyses: number;
  totalFindings: number;
  averageQualityScore?: number;
  repositoriesTracked: number;
  repositoryAnalyses: number;
  findingsBySeverity: Record<Severity, number>;
  findingsByCategory: Record<string, number>;
  findingsBySource: Record<FindingSource, number>;
  analysesByLanguage: Record<Language, number>;
  analysesByType: Record<AnalysisType, number>;
  trend: { date: string; analyses: number; findings: number; averageScore?: number }[];
  topRepositories: { repositoryId: number; fullName: string; analyses: number; lastAnalyzedAt: string }[];
  recentActivity: Activity[];
}

export interface GitHubStatus {
  oauthConfigured: boolean;
  connected: boolean;
  login?: string;
  avatarUrl?: string;
  scopes?: string;
  privateAccess: boolean;
  connectedAt?: string;
}

export interface RemoteRepository {
  githubId: number;
  fullName: string;
  description?: string;
  defaultBranch: string;
  language?: string;
  isPrivate: boolean;
  htmlUrl: string;
  stars: number;
  updatedAt?: string;
  saved: boolean;
}

export interface SavedRepository {
  id: number;
  githubId: number;
  fullName: string;
  description?: string;
  defaultBranch: string;
  language?: string;
  isPrivate: boolean;
  htmlUrl: string;
  stars: number;
  lastAnalyzedAt?: string;
  analysisCount: number;
  createdAt: string;
}

export interface TreeNode {
  path: string;
  type: "file" | "dir";
  size: number;
  supported: boolean;
  language?: CodeLanguage;
}

export interface RepositoryTree {
  repositoryId: number;
  fullName: string;
  branch: string;
  entries: TreeNode[];
  hiddenSensitiveCount: number;
  truncated: boolean;
}
