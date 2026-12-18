import { useState, type FormEvent } from 'react'
import { SPEND_CATEGORIES, type RecommendRequest, type SpendCategory } from '../types/api'

interface RequirementFormProps {
  onSubmit: (request: RecommendRequest) => void
  busy: boolean
}

const DEMO_VALUES = {
  income: '70000',
  monthlySpend: '25000',
  spendFocus: 'travel' as SpendCategory,
  feeLimit: '1000',
  wantsLounge: true,
  preferredBenefit: 'cashback',
}

/** Empty by default. Placeholders show examples; "Load demo values" fills the sample profile. */
export function RequirementForm({ onSubmit, busy }: RequirementFormProps) {
  const [income, setIncome] = useState('')
  const [monthlySpend, setMonthlySpend] = useState('')
  const [spendFocus, setSpendFocus] = useState<SpendCategory | ''>('')
  const [feeLimit, setFeeLimit] = useState('')
  const [wantsLounge, setWantsLounge] = useState(false)
  const [preferredBenefit, setPreferredBenefit] = useState('')
  const [problem, setProblem] = useState<string | null>(null)

  function loadDemo() {
    setIncome(DEMO_VALUES.income)
    setMonthlySpend(DEMO_VALUES.monthlySpend)
    setSpendFocus(DEMO_VALUES.spendFocus)
    setFeeLimit(DEMO_VALUES.feeLimit)
    setWantsLounge(DEMO_VALUES.wantsLounge)
    setPreferredBenefit(DEMO_VALUES.preferredBenefit)
    setProblem(null)
  }

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const numbers = [income, monthlySpend, feeLimit].map((v) => (v.trim() === '' ? NaN : Number(v)))
    if (numbers.some((n) => !Number.isFinite(n) || n < 0) || spendFocus === '' || preferredBenefit.trim() === '') {
      setProblem('Fill in every field with valid values, or use "Load demo values".')
      return
    }
    setProblem(null)
    onSubmit({
      income: numbers[0],
      monthlySpend: numbers[1],
      spendFocus,
      feeLimit: numbers[2],
      wantsLounge,
      preferredBenefit: preferredBenefit.trim(),
    })
  }

  return (
    <form className="panel" onSubmit={handleSubmit}>
      <div className="panel-head">
        <h2>Your profile</h2>
        <button type="button" className="secondary" onClick={loadDemo}>Load demo values</button>
      </div>
      <div className="form-grid">
        <label>Income (₹ per year)
          <input type="number" min="0" inputMode="numeric" placeholder="e.g. 70000"
            value={income} onChange={(e) => setIncome(e.target.value)} />
        </label>
        <label>Monthly spend (₹)
          <input type="number" min="0" inputMode="numeric" placeholder="e.g. 25000"
            value={monthlySpend} onChange={(e) => setMonthlySpend(e.target.value)} />
        </label>
        <label>Spend focus
          <select value={spendFocus} onChange={(e) => setSpendFocus(e.target.value as SpendCategory | '')}>
            <option value="" disabled>Choose a category</option>
            {SPEND_CATEGORIES.map((c) => <option key={c} value={c}>{c}</option>)}
          </select>
        </label>
        <label>Annual fee limit (₹)
          <input type="number" min="0" inputMode="numeric" placeholder="e.g. 1000"
            value={feeLimit} onChange={(e) => setFeeLimit(e.target.value)} />
        </label>
      </div>
      <label className="checkbox">
        <input type="checkbox" checked={wantsLounge} onChange={(e) => setWantsLounge(e.target.checked)} />
        Airport lounge required?
      </label>
      <label>Preferred benefit
        <input placeholder="e.g. cashback" value={preferredBenefit}
          onChange={(e) => setPreferredBenefit(e.target.value)} />
      </label>
      <button type="submit" disabled={busy}>Get recommendations</button>
      {problem && <p role="alert" className="error">{problem}</p>}
    </form>
  )
}
