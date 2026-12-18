import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import App from './App'
import type { RecommendResponse } from './types/api'

// One frontend integration flow: sign in, load demo values, submit, and see the results.
const card = (displayName: string, bank: string, tier: string, annualFee: number, dom: number, intl: number, pts: number) => ({
  displayName, bank, tier, annualFee, domesticLoungeVisits: dom, internationalLoungeVisits: intl,
  rewardPointsPerHundred: pts, benefits: ['cashback'],
})

const RECOMMEND_BODY: RecommendResponse = {
  results: [
    { cardId: 'CARD-005', rank: 1, score: 94, eligibility: 'ELIGIBLE',
      breakdown: { annualFee: 20, spendCategory: 24, preferredBenefit: 25, lounge: 15, waiver: 10 },
      reasons: ['Annual fee of ₹450 is within your ₹1,000 limit.', 'Includes your preferred benefit: cashback.'],
      explanation: 'Strong fit for travel.\nDemo recommendation only, not financial advice.',
      explanationStatus: 'OK',
      card: card('Harbor Journey', 'Harbor Credit', 'Premium', 450, 4, 4, 2) },
    { cardId: 'CARD-001', rank: 2, score: 72, eligibility: 'ELIGIBLE',
      breakdown: { annualFee: 20, spendCategory: 27, preferredBenefit: 0, lounge: 15, waiver: 10 },
      reasons: ['Spend fit for travel is strong.'],
      explanation: 'Ranked #2 with 72 of 100 points. Demo recommendation only, not financial advice.',
      explanationStatus: 'FALLBACK',
      card: card('Alder Voyager', 'Alder Bank', 'Premium', 695, 6, 2, 2) },
    { cardId: 'CARD-006', rank: 3, score: 67, eligibility: 'ELIGIBLE',
      breakdown: { annualFee: 20, spendCategory: 12, preferredBenefit: 25, lounge: 0, waiver: 10 },
      reasons: ['Includes your preferred benefit: cashback.'],
      explanation: 'Ranked #3 with 67 of 100 points. Demo recommendation only, not financial advice.',
      explanationStatus: 'FALLBACK',
      card: card('Harbor Dine', 'Harbor Credit', 'Standard', 250, 0, 0, 2) },
  ],
}

function jsonResponse(status: number, body: unknown): Response {
  return new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } })
}

afterEach(() => {
  cleanup()
  vi.unstubAllGlobals()
})

describe('recommendation flow (integration)', () => {
  it('signs in, loads demo values, and shows named cards, explanations, comparison, and disclaimer', async () => {
    const fetchMock = vi.fn(async (url: string, _init?: RequestInit) => {
      if (url === '/api/login') return jsonResponse(200, { token: 'token-123', username: 'demo' })
      if (url === '/api/recommend') return jsonResponse(200, RECOMMEND_BODY)
      return jsonResponse(404, { detail: 'not found' })
    })
    vi.stubGlobal('fetch', fetchMock)

    render(<App />)

    fireEvent.change(screen.getByLabelText('Username'), { target: { value: 'demo' } })
    fireEvent.change(screen.getByLabelText('Password'), { target: { value: 'pass' } })
    fireEvent.click(screen.getByRole('button', { name: 'Sign in' }))

    fireEvent.click(await screen.findByRole('button', { name: 'Load demo values' }))
    fireEvent.click(screen.getByRole('button', { name: 'Get recommendations' }))

    expect((await screen.findAllByText(/Harbor Journey/)).length).toBeGreaterThan(0)
    expect(screen.getByText(/Ranked #2 with 72 of 100 points/)).toBeTruthy()
    expect(screen.getAllByText(/Standard explanation \(AI unavailable\)/).length).toBeGreaterThan(0)
    expect(screen.getByText(/Strong fit for travel\./)).toBeTruthy()
    expect(screen.getByRole('region', { name: 'Compare top 2' })).toBeTruthy()
    expect(screen.getByText(/Choose Harbor Journey \(94 vs 72\)/)).toBeTruthy()
    expect(screen.getByText('Not intended to influence any financial decision. The final choice is up to the customer.')).toBeTruthy()

    const recommendCall = fetchMock.mock.calls.find((call) => call[0] === '/api/recommend')
    expect(recommendCall).toBeDefined()
    expect((recommendCall?.[1] as RequestInit).headers).toMatchObject({ Authorization: 'Bearer token-123' })
  })
})
