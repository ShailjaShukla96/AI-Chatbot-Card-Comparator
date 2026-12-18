import type { RecommendationResult } from '../types/api'
import { AiExplanation } from './AiExplanation'

/** Indian rupee format, e.g. ₹695 or ₹2,500. */
export function formatInr(amount: number): string {
  return new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(amount)
}

export function RecommendationCard({ result }: { result: RecommendationResult }) {
  const card = result.card
  const lounge = card.domesticLoungeVisits + card.internationalLoungeVisits > 0
    ? `${card.domesticLoungeVisits} domestic and ${card.internationalLoungeVisits} international visits a year`
    : 'None'
  return (
    <article className="card">
      <header>
        <div>
          <h3>#{result.rank} {card.displayName}</h3>
          <p className="muted">{card.bank} · {card.tier} tier · {result.cardId}</p>
        </div>
        <span className="score">{result.score} / 100</span>
      </header>

      <dl className="facts">
        <dt>Annual fee</dt><dd>{formatInr(card.annualFee)}</dd>
        <dt>Airport lounge</dt><dd>{lounge}</dd>
        <dt>Reward points</dt><dd>{card.rewardPointsPerHundred} per ₹100 spent</dd>
        <dt>Benefits</dt><dd>{card.benefits.join(', ')}</dd>
      </dl>

      <h4>Why this card</h4>
      <ul className="reasons">
        {result.reasons.map((reason) => <li key={reason}>{reason}</li>)}
      </ul>

      <AiExplanation explanation={result.explanation} status={result.explanationStatus} />
    </article>
  )
}
