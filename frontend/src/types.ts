export type ProviderId = "OPENAI" | "ANTHROPIC" | "GOOGLE" | "MISTRAL" | "DEEPSEEK" | "TOGETHER";

export type QualityTier = "FLAGSHIP" | "MID_TIER" | "SMALL";

export type TaskType =
  | "CHAT"
  | "CLASSIFICATION_EXTRACTION"
  | "SUMMARISATION"
  | "CODE_GENERATION"
  | "RAG_QA"
  | "AGENTIC_MULTI_STEP";

export type QualityRequirement = "MUST_STAY_FRONTIER" | "GOOD_ENOUGH" | "CHEAPEST_THAT_WORKS";

export type SavingsTier = "HIGH_SAVINGS" | "STANDARD" | "ALREADY_EFFICIENT";

export interface EnumOption {
  value: string;
  label: string;
}

export interface ModelSpec {
  id: string;
  provider: ProviderId;
  displayName: string;
  tier: QualityTier;
  inputPer1M: number;
  outputPer1M: number;
  cacheReadPer1M: number;
  cacheWritePer1M: number;
  minCacheableTokens: number;
  supportsCaching: boolean;
  supportsBatch: boolean;
  batchDiscountRate: number;
  batchMechanismNote: string;
  contextWindowTokens: number;
  intelligenceIndexScore: number;
  benchmarkNotes: string;
  pricingUrl: string;
  benchmarkUrl: string;
}

export interface CatalogResponse {
  pricingCheckedDate: string;
  providers: EnumOption[];
  taskTypes: EnumOption[];
  qualityRequirements: EnumOption[];
  models: ModelSpec[];
}

export interface WorkloadLineDraft {
  id: string;
  label: string;
  provider: ProviderId;
  modelId: string;
  requestsPerMonth: number;
  avgInputTokens: number;
  avgOutputTokens: number;
  taskType: TaskType;
  qualityRequirement: QualityRequirement;
  repeatedPrefixSharePct: number;
  batchableSharePct: number;
  inferredFields: string[];
  reasoningNote?: string;
}

export interface LeverBreakdown {
  modelDowngradeSavingsUsd: number;
  routingSavingsUsd: number;
  promptCachingSavingsUsd: number;
  batchPricingSavingsUsd: number;
  meterlineCommittedSavingsUsd: number;
}

export interface ModelOptionComparison {
  modelId: string;
  provider: ProviderId;
  providerDisplayName: string;
  displayName: string;
  qualityTier: QualityTier;
  qualityTierLabel: string;
  monthlyBaselineCostUsd: number;
  monthlySavingsVsCurrentUsd: number;
  taskBenchmarkScore: number;
  tradeoffNote: string;
  recommended: boolean;
}

export interface LineAuditResult {
  label: string;
  currentModelId: string;
  currentModelDisplayName: string;
  currentProvider: ProviderId;
  taskType: TaskType;
  qualityRequirement: QualityRequirement;
  requestsPerMonth: number;
  avgInputTokens: number;
  avgOutputTokens: number;
  currentMonthlyCostUsd: number;
  optimizedMonthlyCostUsd: number;
  meterlineMonthlyCostUsd: number;
  directMonthlySavingsUsd: number;
  directAnnualSavingsUsd: number;
  meterlineIncrementalMonthlySavingsUsd: number;
  totalWithMeterlineMonthlySavingsUsd: number;
  totalWithMeterlineAnnualSavingsUsd: number;
  recommendedModelId: string;
  recommendedModelDisplayName: string;
  recommendedProvider: ProviderId;
  routedSmallModelId: string | null;
  routedSmallModelDisplayName: string | null;
  routingEasySharePct: number;
  recommendationReason: string;
  routingAssumptionNote: string;
  levers: LeverBreakdown;
  topThreeOptions: ModelOptionComparison[];
  optimizationNotes: string[];
}

export interface AuditSummaryResult {
  totalCurrentMonthlyCostUsd: number;
  totalOptimizedMonthlyCostUsd: number;
  totalMeterlineMonthlyCostUsd: number;
  totalDirectMonthlySavingsUsd: number;
  totalDirectAnnualSavingsUsd: number;
  totalMeterlineIncrementalMonthlySavingsUsd: number;
  totalWithMeterlineMonthlySavingsUsd: number;
  totalWithMeterlineAnnualSavingsUsd: number;
  directSavingsPct: number;
  savingsTier: SavingsTier;
  headlineStatusMessage: string;
  leverOrderExplanation: string;
  committedCapacityNote: string;
  aggregatedLevers: LeverBreakdown;
  lineResults: LineAuditResult[];
}

export interface IntakeLineSuggestion {
  label: string;
  provider: ProviderId;
  modelId: string;
  requestsPerMonth: number;
  avgInputTokens: number;
  avgOutputTokens: number;
  taskType: TaskType;
  qualityRequirement: QualityRequirement;
  repeatedPrefixSharePct: number;
  batchableSharePct: number;
  inferredFields: string[];
  reasoningNote: string;
}

export interface IntakeParseResponse {
  aiUsed: boolean;
  fallbackUsed: boolean;
  statusMessage: string;
  lines: IntakeLineSuggestion[];
  remainingDailyBudgetUsd: number;
}

export interface IntakeStatusResponse {
  aiAvailable: boolean;
  remainingDailyBudgetUsd: number;
  dailySpendCapUsd: number;
}

export interface PublicReportResponse {
  slug: string;
  shareUrl: string;
  ogImageUrl: string;
  createdAt: string;
  workload: {
    lines: Array<{
      label: string;
      modelId: string;
      requestsPerMonth: number;
      avgInputTokens: number;
      avgOutputTokens: number;
      taskType: TaskType;
      qualityRequirement: QualityRequirement;
      repeatedPrefixSharePct: number;
      batchableSharePct: number;
    }>;
  };
  summary: AuditSummaryResult;
}

export interface LeadCaptureRequest {
  reportSlug: string;
  email: string;
  companyName?: string;
  roleTitle?: string;
  spendBand?: string;
  alertOnly: boolean;
}

export interface LeadCaptureResponse {
  leadId: string;
  reportSlug: string;
  shareUrl: string;
  emailSent: boolean;
  meterlineCallOffered: boolean;
  message: string;
}
