import { getJson, postJson } from '../../../lib/api';

export type DomainCandidate = {
  name: string;
  confidence: number;
  matchedKeywords: string[];
  matchedPaths: string[];
};

export type TaskContextRecommendation = {
  recommendationId: string;
  classification: {
    taskType: string;
    confidence: number;
    domainCandidates: DomainCandidate[];
    extractedKeywords: string[];
  };
  recommendedFiles: Array<{
    path: string;
    role: string;
    reason: string;
    confidence: number;
    estimatedTokens: number;
    historicalSupportCount: number;
    required: boolean;
  }>;
  avoidedPaths: Array<{
    path: string;
    reason: string;
    confidence: number;
  }>;
  tokenEstimate: {
    recommendedContextTokens: number;
    historicalAverageTokens?: number;
    potentialReductionPercent?: number;
    estimatedCost?: number;
    estimatedSavings?: number;
  };
  optimizedPrompt: {
    title: string;
    body: string;
    sections: {
      task: string;
      contextToRead: string[];
      contextToAvoid: string[];
      requirements: string[];
      constraints: string[];
      deliverables: string[];
      validation: string[];
    };
  };
};

export type RepositoryOption = {
  repository: string;
  sessions: number;
  tokens: number;
  cost: number;
};

export type AnalyzeTaskContextRequest = {
  repositoryId?: string;
  task: string;
  options: {
    maxFiles: number;
    maxEstimatedTokens: number;
    includeTests: boolean;
    includeDocs: boolean;
    includePrompt: boolean;
  };
};

export async function getRepositoryOptions(): Promise<RepositoryOption[]> {
  return getJson('/repositories', 'Failed to load repositories');
}

export async function analyzeTaskContext(request: AnalyzeTaskContextRequest): Promise<TaskContextRecommendation> {
  return postJson('/task-context-analyzer/analyze', request, 'Failed to analyze task context');
}

export async function submitTaskContextFeedback(
  recommendationId: string,
  feedback: { filePath?: string; feedbackType: string; comment?: string },
): Promise<{ status: string }> {
  return postJson(`/task-context-analyzer/recommendations/${encodeURIComponent(recommendationId)}/feedback`, feedback, 'Failed to submit feedback');
}
