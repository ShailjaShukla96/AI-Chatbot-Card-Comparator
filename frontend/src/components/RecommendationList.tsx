import type { RecommendationResult } from '../types/api'
import { CompareCards } from './CompareCards'
import { RecommendationCard } from './RecommendationCard'

export function RecommendationList({ results }: { results: RecommendationResult[] }) {
  if (results.length === 0) {
    return <p className="panel">No eligible cards for this profile.</p>
  }
  return (
    <section>
      <h2>Top recommendations</h2>
      {results.map((r) => <RecommendationCard key={r.cardId} result={r} />)}
      {results.length >= 2 && <CompareCards top={[results[0], results[1]]} />}
    </section>
  )
}
