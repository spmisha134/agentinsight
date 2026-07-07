import { API_BASE, getJson } from '../../../lib/api';

export type RecommendationMode = 'STATIC' | 'HISTORICAL' | 'HYBRID' | 'UNAVAILABLE';
export type RecommendationSource = 'REPOSITORY' | 'SPECIFICATION' | 'HISTORICAL' | 'HYBRID' | 'ARCHITECTURE_CONVENTION';
export type ContextItemType = 'SPEC' | 'BACKEND_SOURCE' | 'FRONTEND_SOURCE' | 'TEST' | 'CONFIG' | 'DOC' | 'UNKNOWN';

export type ContextRecommendationOverview = {
  mode: RecommendationMode;
  repositoryAnalysisAvailable: boolean;
  historicalDataAvailable: boolean;
  recommendationsGenerated: boolean;
  recommendedFileCount: number;
  ignoredFileCount: number;
  estimatedTokenReduction: number;
  lastAnalyzedAt: string;
  warnings: string[];
};

export type ContextRecommendationItem = {
  path: string;
  type: ContextItemType;
  source: RecommendationSource;
  confidence: number;
  reason: string;
};

export type ContextRecommendationResponse = {
  mode: RecommendationMode;
  confidence: number;
  estimatedTokenReduction: number;
  recommendedItems: ContextRecommendationItem[];
  ignoredItems: ContextRecommendationItem[];
  warnings: string[];
};

export type SimilarTaskResponse = {
  mode: RecommendationMode;
  historicalDataAvailable: boolean;
  similarTasks: Array<{
    sessionId: string;
    taskTitle: string;
    promptSummary: string;
    filesRead: string[];
    filesModified: string[];
    tokensUsed: number;
    estimatedCost: number;
    createdAt: string;
  }>;
  message: string;
};

export type DependencyInsightsResponse = {
  mode: RecommendationMode;
  nodes: Array<{ path: string; type: ContextItemType }>;
  edges: Array<{ from: string; to: string; relationship: string }>;
  warnings: string[];
};

export type SpecPathOption = {
  path: string;
  label: string;
};

export type ContextRecommendationQuery = {
  task?: string;
  specPath?: string;
  limit?: number;
};

function queryString(query: ContextRecommendationQuery) {
  const params = new URLSearchParams();
  if (query.task?.trim()) params.set('task', query.task.trim());
  if (query.specPath?.trim()) params.set('specPath', query.specPath.trim());
  if (query.limit) params.set('limit', String(query.limit));
  const value = params.toString();
  return value ? `?${value}` : '';
}

export async function getContextRecommendationOverview(query: ContextRecommendationQuery): Promise<ContextRecommendationOverview> {
  return getJson(`/context-recommendations/overview${queryString(query)}`, 'Failed to load context recommendation overview');
}

export async function getContextRecommendations(query: ContextRecommendationQuery): Promise<ContextRecommendationResponse> {
  return getJson(`/context-recommendations${queryString(query)}`, 'Failed to load context recommendations');
}

export async function getSimilarTasks(query: ContextRecommendationQuery): Promise<SimilarTaskResponse> {
  return getJson(`/context-recommendations/similar-tasks${queryString(query)}`, 'Failed to load similar tasks');
}

export async function getDependencyInsights(query: ContextRecommendationQuery): Promise<DependencyInsightsResponse> {
  return getJson(`/context-recommendations/dependencies${queryString(query)}`, 'Failed to load dependency insights');
}

export async function getSpecPathOptions(): Promise<SpecPathOption[]> {
  return getJson('/context-recommendations/spec-paths', 'Failed to load requirement paths');
}

export async function getContextRecommendationsFromSpecFile(task: string | undefined, file: File, limit = 25): Promise<ContextRecommendationResponse> {
  const params = new URLSearchParams();
  if (task?.trim()) params.set('task', task.trim());
  params.set('limit', String(limit));
  const body = new FormData();
  body.set('file', file);
  const response = await fetch(`${API_BASE}/context-recommendations/from-spec-file?${params.toString()}`, {
    method: 'POST',
    body,
  });
  if (!response.ok) {
    throw new Error('Failed to generate recommendations from selected spec file');
  }
  return response.json() as Promise<ContextRecommendationResponse>;
}
