import type { RecommendationResult } from '../types/api'
import { formatInr, toRating } from './RecommendationCard'

type Pair = [RecommendationResult, RecommendationResult]

/** Spend level from the spend points. Same thresholds as the backend reason text. */
function spendLevel(points: number): string {
  if (points >= 21) return 'Strong'
  if (points >= 12) return 'Moderate'
  return 'Limited'
}

const CRITERIA: Array<{ key: keyof RecommendationResult['breakdown']; label: string }> = [
  { key: 'annualFee', label: 'annual fee' },
  { key: 'spendCategory', label: 'spend fit' },
  { key: 'preferredBenefit', label: 'your preferred benefit' },
  { key: 'lounge', label: 'airport lounge access' },
  { key: 'waiver', label: 'fee waiver' },
]

function joinNames(items: string[]): string {
  if (items.length <= 1) return items.join('')
  return `${items.slice(0, -1).join(', ')} and ${items[items.length - 1]}`
}

/** One plain sentence: which card to pick and why, based on the criteria points. */
export function oneLineRecommendation([a, b]: Pair): string {
  const winner = a.score >= b.score ? a : b
  const other = winner === a ? b : a
  if (a.score === b.score) {
    return `${a.card.displayName} and ${b.card.displayName} score the same; choose by the criteria below.`
  }
  const wins = CRITERIA.filter((c) => winner.breakdown[c.key] > other.breakdown[c.key]).map((c) => c.label)
  const losses = CRITERIA.filter((c) => other.breakdown[c.key] > winner.breakdown[c.key]).map((c) => c.label)
  let sentence = `Choose ${winner.card.displayName} (${winner.score} vs ${other.score})`
  if (wins.length > 0) sentence += ` for ${joinNames(wins)}`
  if (losses.length > 0) sentence += `, while ${other.card.displayName} is stronger on ${joinNames(losses)}`
  return sentence + '.'
}

/** Side-by-side view of the top 2 results, built only from existing results. */
export function CompareCards({ top }: { top: Pair }) {
  const rows: Array<{ label: string; value: (r: RecommendationResult) => string }> = [
    { label: 'Rating', value: (r) => `${toRating(r.score).toFixed(1)} / 5` },
    { label: 'Annual fee', value: (r) => `${formatInr(r.card.annualFee)} (${r.breakdown.annualFee > 0 ? 'within your limit' : 'above your limit'})` },
    { label: 'Fit with your spend focus', value: (r) => spendLevel(r.breakdown.spendCategory) },
    { label: 'Preferred benefit', value: (r) => (r.breakdown.preferredBenefit > 0 ? 'Yes' : 'No') },
    { label: 'Airport lounge access', value: (r) => (r.card.domesticLoungeVisits + r.card.internationalLoungeVisits > 0
      ? `${r.card.domesticLoungeVisits} domestic, ${r.card.internationalLoungeVisits} international a year`
      : 'None') },
    { label: 'Reward points', value: (r) => `${r.card.rewardPointsPerHundred} per ₹100 spent` },
    { label: 'Fee waiver at your spend', value: (r) => (r.breakdown.waiver > 0 ? 'Met' : 'Not met') },
  ]
  return (
    <section aria-label="Compare top 2" className="compare">
      <h2>Compare top 2</h2>
      <p className="recommendation">{oneLineRecommendation(top)}</p>
      <div className="table-wrap">
      <table>
        <thead>
          <tr>
            <th scope="col">Criterion</th>
            {top.map((r) => <th scope="col" key={r.cardId}>{r.card.displayName}</th>)}
          </tr>
        </thead>
        <tbody>
          {rows.map((row) => (
            <tr key={row.label}>
              <th scope="row">{row.label}</th>
              {top.map((r) => <td key={r.cardId}>{row.value(r)}</td>)}
            </tr>
          ))}
        </tbody>
      </table>
      </div>
    </section>
  )
}
