import type { RecommendationResult } from '../types/api'

interface AiExplanationProps {
  explanation: RecommendationResult['explanation']
  status: RecommendationResult['explanationStatus']
}

/** Shows the LLM text when it worked, or the deterministic fallback. Never blank. */
export function AiExplanation({ explanation, status }: AiExplanationProps) {
  const text = explanation.trim() !== '' ? explanation : 'Explanation not available for this card.'
  return (
    <div className="explanation">
      <p className="source">
        {status === 'OK' ? 'AI explanation' : 'Standard explanation (AI unavailable). The ranking is unchanged.'}
      </p>
      <p>{text}</p>
    </div>
  )
}
