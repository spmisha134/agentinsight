import { getJson, postJson } from '../../../lib/api';

export type TargetAgent = 'GEMINI' | 'CODEX' | 'CLAUDE' | 'GENERIC';
export type PromptSizeMode = 'MINIMAL' | 'BALANCED' | 'DETAILED';
export type RecommendationMode = 'STATIC' | 'HISTORICAL' | 'HYBRID' | 'UNAVAILABLE';
export type PromptWasteLevel = 'LOW' | 'MEDIUM' | 'HIGH';

export type PromptOptimizationRequest = {
  task: string;
  specPath?: string;
  repositoryId?: string;
  targetAgent: TargetAgent;
  sizeMode: PromptSizeMode;
};

export type PromptOptimizationResponse = {
  targetAgent: TargetAgent;
  sizeMode: PromptSizeMode;
  usedContextRecommendations: boolean;
  contextRecommendationMode: RecommendationMode | null;
  estimatedTokenReduction: number;
  prompt: string;
  contextToRead: string[];
  contextToAvoid: string[];
  warnings: string[];
};

export type PromptIssue = {
  type: string;
  message: string;
  recommendation: string;
};

export type PromptReviewResponse = {
  overallScore: number;
  estimatedWasteLevel: PromptWasteLevel;
  issues: PromptIssue[];
  suggestedPrompt: string;
};

export type PromptComparisonResponse = {
  winner: string;
  promptAScore: number;
  promptBScore: number;
  reasons: string[];
};

export type PromptHistoryItem = {
  id: string;
  repositoryId: string | null;
  task: string;
  specPath: string | null;
  targetAgent: TargetAgent;
  sizeMode: PromptSizeMode;
  promptText: string;
  usedContextRecommendations: boolean;
  contextRecommendationMode: RecommendationMode | null;
  estimatedTokenReduction: number;
  createdAtMs: number;
};

export async function generatePrompt(request: PromptOptimizationRequest): Promise<PromptOptimizationResponse> {
  return postJson('/prompt-optimization/generate', request, 'Failed to generate optimized prompt');
}

export async function reviewPrompt(prompt: string, targetAgent: TargetAgent): Promise<PromptReviewResponse> {
  return postJson('/prompt-optimization/review', { prompt, targetAgent }, 'Failed to review prompt');
}

export async function comparePrompts(promptA: string, promptB: string, targetAgent: TargetAgent): Promise<PromptComparisonResponse> {
  return postJson('/prompt-optimization/compare', { promptA, promptB, targetAgent }, 'Failed to compare prompts');
}

export async function getPromptHistory(): Promise<PromptHistoryItem[]> {
  return getJson('/prompt-optimization/history', 'Failed to load prompt history');
}

