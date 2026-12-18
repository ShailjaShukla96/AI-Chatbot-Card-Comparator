import { useState } from 'react'
import type { RecommendationResult } from '../types/api'
import { AiExplanation } from './AiExplanation'

/** Indian rupee format, e.g. ₹695 or ₹2,500. */
export function formatInr(amount: number): string {
  return new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(amount)
}

/** UI-only display rating out of 5, one decimal. The internal score (out of 100) is unchanged. e.g. 94 -> 4.7 */
export function toRating(score: number): number {
  return Math.round(score / 2) / 10
}

export function RecommendationCard({ result }: { result: RecommendationResult }) {
  const card = result.card
  const [interested, setInterested] = useState(false)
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
        <div className="rating">
          <span className="rating-label">Rating</span>
          <span className="score">{toRating(result.score).toFixed(1)} / 5</span>
        </div>
      </header>

      <dl className="facts">
        <dt>Annual fee</dt><dd>{formatInr(card.annualFee)}</dd>
        <dt>Airport lounge</dt><dd>{lounge}</dd>
        <dt>Reward points</dt><dd>{card.rewardPointsPerHundred} per ₹100 spent</dd>
        <dt>Benefits</dt>
        <dd>
          <span className="chips">
            {card.benefits.map((benefit) => <span key={benefit} className="chip">{benefit}</span>)}
          </span>
        </dd>
      </dl>

      <h4>Why this card</h4>
      <ul className="reasons">
        {result.reasons.map((reason) => <li key={reason}>{reason}</li>)}
      </ul>

      <AiExplanation explanation={result.explanation} status={result.explanationStatus} />

      <div className="interest">
        <button
          type="button"
          className="interest-btn"
          aria-pressed={interested}
          onClick={() => setInterested((value) => !value)}
        >
          Interested
        </button>
        {interested && <span className="interest-note" role="status">Marked as interested</span>}
      </div>
    </article>
  )
}
