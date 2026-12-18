export const SPEND_CATEGORIES = ['travel', 'shopping', 'dining', 'fuel', 'groceries', 'online'] as const

export type SpendCategory = (typeof SPEND_CATEGORIES)[number]

export interface RecommendRequest {
  income: number
  monthlySpend: number
  spendFocus: SpendCategory
  feeLimit: number
  wantsLounge: boolean
  preferredBenefit: string
}

export interface Breakdown {
  annualFee: number
  spendCategory: number
  preferredBenefit: number
  lounge: number
  waiver: number
}

export interface CardSummary {
  displayName: string
  bank: string
  tier: string
  annualFee: number
  domesticLoungeVisits: number
  internationalLoungeVisits: number
  rewardPointsPerHundred: number
  benefits: string[]
}

export interface RecommendationResult {
  cardId: string
  rank: number
  score: number
  eligibility: string
  breakdown: Breakdown
  reasons: string[]
  explanation: string
  explanationStatus: 'OK' | 'FALLBACK'
  card: CardSummary
}

export interface RecommendResponse {
  results: RecommendationResult[]
}

export interface LoginResponse {
  token: string
  username: string
}

/** Error body shape from the backend (ErrorResponse). Only `detail` is shown to the user. */
export interface ErrorBody {
  title?: string
  status?: number
  detail?: string
}
