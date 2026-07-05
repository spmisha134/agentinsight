import { getJson, postJson, API_BASE } from '../../../lib/api';

export type WasteCategory =
  | 'WHOLE_REPOSITORY_LOADING'
  | 'UNRELATED_CONTEXT'
  | 'PROMPT_BLOAT'
  | 'REPEATED_INSTRUCTIONS'
  | 'MISSING_SPEC_REFERENCE'
  | 'MISSING_CONTEXT_BOUNDARY'
  | 'CONTEXT_DRIFT'
  | 'CACHE_INEFFICIENCY'
  | 'REDUNDANT_FILE_LOADING'
  | 'OVERLY_BROAD_TASK'
  | 'OUTPUT_OVEREXPLANATION'
  | 'TOOL_CALL_OVERUSE';

export type EvidenceQuality = 'HIGH' | 'MEDIUM' | 'LOW';
export type Severity = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
export type Effort = 'LOW' | 'MEDIUM' | 'HIGH';
export type Risk = 'LOW' | 'MEDIUM' | 'HIGH';

export type EvidenceItem = {
  id: string;
  source: string;
  category: WasteCategory;
  observedValue: string;
  baselineValue: string;
  delta: string;
  unit: string;
  confidence: EvidenceQuality;
  explanation: string;
  relatedPath: string | null;
  relatedStepId: string | null;
};

export type ImpactEstimate = {
  estimatedTokenSaving: number;
  estimatedCostSaving: number;
  estimatedReductionPercent: number;
  confidence: EvidenceQuality;
  calculationExplanation: string;
};

export type WasteCause = {
  type: WasteCategory;
  severity: Severity;
  estimatedWasteTokens: number;
  estimatedCostImpact: number;
  explanation: string;
  evidenceItems: EvidenceItem[];
  confidence: EvidenceQuality;
};

export type RecommendedAction = {
  id: string;
  title: string;
  description: string;
  category: WasteCategory;
  evidenceItems: EvidenceItem[];
  impactEstimate: ImpactEstimate;
  effort: Effort;
  risk: Risk;
  confidence: EvidenceQuality;
  beforeExample: string;
  afterExample: string;
  verification: string;
};

export type TokenWasteReport = {
  sessionId: string;
  totalTokens: number;
  inputTokens: number;
  outputTokens: number;
  cachedTokens: number;
  estimatedUsefulTokens: number;
  estimatedWasteTokens: number;
  wasteRatio: number;
  evidenceQuality: EvidenceQuality;
  topCauses: WasteCause[];
  recommendations: RecommendedAction[];
  warnings: string[];
  generatedAt: string;
};

export type TopWasteCause = {
  type: WasteCategory;
  estimatedWasteTokens: number;
  estimatedCostImpact: number;
  sessionCount: number;
  recommendedFix: string;
};

export type TokenWasteOverview = {
  totalSessionsAnalyzed: number;
  estimatedWasteTokens: number;
  estimatedPotentialSavings: number;
  averageWasteRatio: number;
  highWasteSessions: number;
  cacheEfficiencyWarnings: number;
  topCauses: TopWasteCause[];
};

export type InstructionAnalysisResponse = {
  evidenceQuality: EvidenceQuality;
  issues: WasteCause[];
  recommendations: RecommendedAction[];
  warnings: string[];
};

export type WasteTimelineEvent = {
  id: string;
  sequence: number;
  eventType: string;
  title: string;
  relatedPath: string | null;
  totalTokens: number | null;
  categories: WasteCategory[];
  explanation: string;
};

export async function getTokenWasteOverview(): Promise<TokenWasteOverview> {
  return getJson('/token-waste/overview', 'Failed to load token waste overview');
}

export async function getSessionWasteReport(sessionId: string): Promise<TokenWasteReport | null> {
  return getJson(`/token-waste/sessions/${encodeURIComponent(sessionId)}`, 'Failed to load token waste report');
}

export async function analyzeInstruction(instruction: string, specPath: string, targetAgent: string): Promise<InstructionAnalysisResponse> {
  return postJson('/token-waste/instruction/analyze', { instruction, specPath, targetAgent }, 'Failed to analyze instruction');
}

export async function getTopWasteCauses(): Promise<TopWasteCause[]> {
  return getJson('/token-waste/top-causes', 'Failed to load top waste causes');
}

export async function getWasteRecommendations(): Promise<RecommendedAction[]> {
  return getJson('/token-waste/recommendations', 'Failed to load token waste recommendations');
}

export async function getWasteTimeline(sessionId: string): Promise<WasteTimelineEvent[]> {
  return getJson(`/token-waste/sessions/${encodeURIComponent(sessionId)}/timeline`, 'Failed to load waste timeline');
}

export async function exportWasteReport(sessionId: string): Promise<string> {
  const response = await fetch(`${API_BASE}/token-waste/sessions/${encodeURIComponent(sessionId)}/export`);
  if (!response.ok) {
    throw new Error('Failed to export token waste report');
  }
  return response.text();
}
