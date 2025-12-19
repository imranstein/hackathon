import { useEffect, useMemo, useRef, useState } from 'react'
import './App.css'

const API_BASE = import.meta.env.VITE_DECISIONING_URL || 'http://localhost:8080'

const demoProfiles = [
  {
    id: 'stable-salaried',
    title: 'Tier 1: Stable Salaried',
    subtitle: 'Consistent income, strong liquidity buffers',
    customerRef: 'cust_demo_001',
    productType: 'MICRO_LOAN',
    data: {
      wallet_age_days: 1200,
      inflow_90d: 90000,
      outflow_90d: 65000,
      inflow_volatility: 0.12,
      avg_balance_90d: 32000,
      savings_buffer_ratio: 0.25,
      debt_payment_ratio: 0.18,
      repayment_on_time_ratio: 0.96,
      employment_tenure_months: 60,
      income_sources_count: 2,
      bank_account_age_days: 1200,
      avg_monthly_savings: 10000,
      overdraft_events_90d: 0,
      cash_withdrawal_ratio: 0.2,
      salary_inflow_ratio: 0.75,
      mobile_money_active_days_90d: 80
    }
  },
  {
    id: 'gig-worker',
    title: 'Tier 3: Gig Worker',
    subtitle: 'Irregular cash flow, moderate volatility',
    customerRef: 'cust_demo_002',
    productType: 'SME_LOAN',
    data: {
      wallet_age_days: 420,
      inflow_90d: 35000,
      outflow_90d: 33000,
      inflow_volatility: 0.45,
      avg_balance_90d: 8000,
      savings_buffer_ratio: 0.08,
      debt_payment_ratio: 0.33,
      repayment_on_time_ratio: 0.72,
      employment_tenure_months: 18,
      income_sources_count: 3,
      bank_account_age_days: 260,
      avg_monthly_savings: 2500,
      overdraft_events_90d: 2,
      cash_withdrawal_ratio: 0.45,
      salary_inflow_ratio: 0.35,
      mobile_money_active_days_90d: 55
    }
  },
  {
    id: 'high-risk',
    title: 'Tier 5: High Risk',
    subtitle: 'Thin history, elevated obligations',
    customerRef: 'cust_demo_003',
    productType: 'BNPL',
    data: {
      wallet_age_days: 120,
      inflow_90d: 12000,
      outflow_90d: 14000,
      inflow_volatility: 0.75,
      avg_balance_90d: 1500,
      savings_buffer_ratio: 0.02,
      debt_payment_ratio: 0.6,
      repayment_on_time_ratio: 0.45,
      employment_tenure_months: 6,
      income_sources_count: 1,
      bank_account_age_days: 60,
      avg_monthly_savings: 400,
      overdraft_events_90d: 5,
      cash_withdrawal_ratio: 0.75,
      salary_inflow_ratio: 0.2,
      mobile_money_active_days_90d: 20
    }
  }
]

const productTypes = [
  { value: 'MICRO_LOAN', label: 'Micro Loan' },
  { value: 'BNPL', label: 'BNPL' },
  { value: 'BUY_NOW_PAY_LATER', label: 'Buy Now Pay Later' },
  { value: 'SME_LOAN', label: 'SME Loan' },
  { value: 'SME_WORKING_CAPITAL', label: 'SME Working Capital' },
  { value: 'SALARY_ADVANCE', label: 'Salary Advance' }
]

const reasonCodeOptions = [
  { value: 'DQ_MISSING_BANK_STATEMENT', label: 'Missing bank statement' },
  { value: 'VER_KYC_VERIFIED', label: 'KYC verified' },
  { value: 'VER_INCOME_VERIFIED', label: 'Income verified' },
  { value: 'BNK_SAVINGS_BUFFER_CONFIRMED', label: 'Savings buffer confirmed' }
]

const tabs = [
  { id: 'metrics', label: 'Metrics' },
  { id: 'ai', label: 'AI Insights' },
  { id: 'outcomes', label: 'Outcomes' },
  { id: 'decisions', label: 'History' },
  { id: 'review', label: 'Review Queue' }
]

function App() {
  const [formData, setFormData] = useState({
    wallet_age_days: 365,
    inflow_90d: 50000,
    outflow_90d: 40000,
    inflow_volatility: 0.3,
    avg_balance_90d: 15000,
    savings_buffer_ratio: 0.15,
    debt_payment_ratio: 0.25,
    repayment_on_time_ratio: 0.85,
    employment_tenure_months: 24,
    income_sources_count: 2,
    bank_account_age_days: 720,
    avg_monthly_savings: 4500,
    overdraft_events_90d: 0,
    cash_withdrawal_ratio: 0.25,
    salary_inflow_ratio: 0.6,
    mobile_money_active_days_90d: 75
  })
  const [productType, setProductType] = useState('MICRO_LOAN')
  const [customerRef, setCustomerRef] = useState('cust_demo_001')
  const [result, setResult] = useState(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState(null)
  const [serviceStatus, setServiceStatus] = useState('checking')
  const [activeProfile, setActiveProfile] = useState(null)
  const [activeTab, setActiveTab] = useState('metrics')
  const [lastScoredAt, setLastScoredAt] = useState(null)

  const [outcomeStatus, setOutcomeStatus] = useState('PAID')
  const [outcomeDaysLate, setOutcomeDaysLate] = useState('')
  const [outcomeNotice, setOutcomeNotice] = useState(null)
  const [outcomeLoading, setOutcomeLoading] = useState(false)

  const [decisions, setDecisions] = useState([])
  const [decisionLoading, setDecisionLoading] = useState(false)
  const [decisionDetail, setDecisionDetail] = useState(null)
  const [reviewQueue, setReviewQueue] = useState([])
  const [reviewLoading, setReviewLoading] = useState(false)
  const [actionNotice, setActionNotice] = useState(null)
  const [actionType, setActionType] = useState('REQUEST_DOCS')
  const [overrideTier, setOverrideTier] = useState('')
  const [reasonCode, setReasonCode] = useState(reasonCodeOptions[0].value)

  const controllerRef = useRef(null)

  useEffect(() => {
    checkHealth()
    const interval = setInterval(checkHealth, 10000)
    return () => clearInterval(interval)
  }, [])

  useEffect(() => {
    if (activeTab === 'decisions') {
      fetchDecisions()
    }
    if (activeTab === 'review') {
      fetchQueue()
    }
  }, [activeTab])

  const checkHealth = async () => {
    try {
      const res = await fetch(`${API_BASE}/meta`, { cache: 'no-store' })
      setServiceStatus(res.ok ? 'online' : 'offline')
    } catch {
      setServiceStatus('offline')
    }
  }

  const handleChange = (e) => {
    const { name, value } = e.target
    setFormData((prev) => ({
      ...prev,
      [name]: parseFloat(value) || 0
    }))
  }

  const applyProfile = (profile) => {
    setFormData(profile.data)
    setProductType(profile.productType)
    setCustomerRef(profile.customerRef)
    setActiveProfile(profile.id)
    setResult(null)
    setError(null)
    setOutcomeNotice(null)
  }

  const handleSubmit = async (e) => {
    e.preventDefault()
    setLoading(true)
    setError(null)

    if (controllerRef.current) {
      controllerRef.current.abort()
    }
    controllerRef.current = new AbortController()

    try {
      const payload = {
        request_id: `demo-${Date.now()}`,
        customer_ref: customerRef || `cust_demo_${Date.now()}`,
        product_type: productType,
        as_of: new Date().toISOString(),
        features: formData
      }

      const response = await fetch(`${API_BASE}/score`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload),
        signal: controllerRef.current.signal
      })

      if (!response.ok) {
        const errData = await response.json()
        throw new Error(errData.message || 'Scoring failed')
      }

      const data = await response.json()
      setResult(data)
      setLastScoredAt(new Date())
      setOutcomeNotice(null)
    } catch (err) {
      if (err.name !== 'AbortError') {
        setError(err.message)
      }
    } finally {
      setLoading(false)
    }
  }

  const handleOutcomeSubmit = async (e) => {
    e.preventDefault()
    if (!result?.decision_id) return

    setOutcomeLoading(true)
    setOutcomeNotice(null)

    try {
      const payload = {
        decision_id: result.decision_id,
        status: outcomeStatus,
        observed_at: new Date().toISOString(),
        days_late: outcomeStatus === 'LATE' ? Number(outcomeDaysLate || 0) : null
      }

      const response = await fetch(`${API_BASE}/outcomes`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload)
      })

      if (!response.ok) {
        const errData = await response.json()
        throw new Error(errData.message || 'Outcome recording failed')
      }

      setOutcomeNotice('Outcome recorded. Feedback loop updated.')
    } catch (err) {
      setOutcomeNotice(err.message)
    } finally {
      setOutcomeLoading(false)
    }
  }

  const fetchDecisions = async () => {
    setDecisionLoading(true)
    try {
      const response = await fetch(`${API_BASE}/decisions?page=0&size=12`)
      const data = await response.json()
      setDecisions(data.items || [])
    } catch {
      setDecisions([])
    } finally {
      setDecisionLoading(false)
    }
  }

  const fetchDecisionDetail = async (id) => {
    try {
      const response = await fetch(`${API_BASE}/decisions/${id}`)
      const data = await response.json()
      setDecisionDetail(data)
    } catch {
      setDecisionDetail(null)
    }
  }

  const fetchQueue = async () => {
    setReviewLoading(true)
    try {
      const response = await fetch(`${API_BASE}/review/queue?limit=10`)
      const data = await response.json()
      setReviewQueue(data.items || [])
    } catch {
      setReviewQueue([])
    } finally {
      setReviewLoading(false)
    }
  }

  const submitAction = async (decisionId) => {
    setActionNotice(null)
    if (actionType === 'OVERRIDE_TIER' && !overrideTier) {
      setActionNotice('Override tier is required for this action.')
      return
    }
    const payload = {
      decision_id: decisionId,
      agent_id: 'agent_demo_001',
      action_type: actionType,
      override_to_tier: actionType === 'OVERRIDE_TIER' ? Number(overrideTier) : null,
      reason_codes: [reasonCode],
      evidence: buildEvidence(reasonCode),
      notes: 'Demo action logged'
    }

    try {
      const response = await fetch(`${API_BASE}/agent/actions`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload)
      })
      if (!response.ok) {
        const errData = await response.json()
        throw new Error(errData.message || 'Action failed')
      }
      setActionNotice('Action recorded and decision updated.')
      fetchQueue()
    } catch (err) {
      setActionNotice(err.message)
    }
  }

  const formatRatio = (value) => Number(value || 0).toFixed(2)

  const signalBars = [
    {
      label: 'Cashflow balance',
      value: formData.inflow_90d - formData.outflow_90d,
      display: `${(formData.inflow_90d - formData.outflow_90d).toLocaleString()}`
    },
    {
      label: 'Inflow volatility',
      value: formData.inflow_volatility,
      display: formatRatio(formData.inflow_volatility)
    },
    {
      label: 'Avg balance',
      value: formData.avg_balance_90d,
      display: `${formData.avg_balance_90d.toLocaleString()}`
    },
    {
      label: 'Debt ratio',
      value: formData.debt_payment_ratio,
      display: formatRatio(formData.debt_payment_ratio)
    }
  ]

  const agentAssist = useMemo(() => {
    if (!result) return null
    if (result.agent_suggestions && result.agent_suggestions.length > 0) {
      const suggestion = result.agent_suggestions[0]
      return {
        headline: suggestion.title,
        body: suggestion.description,
        action: suggestion.action.replace(/_/g, ' ')
      }
    }
    if (result.decision === 'APPROVE') {
      return {
        headline: 'Fast-track approval',
        body: 'Proceed with automated approval and monitor early repayment signals.',
        action: 'Issue terms'
      }
    }
    if (result.decision === 'REJECT') {
      return {
        headline: 'Offer alternative product',
        body: 'Recommend a smaller limit or savings-based product with guidance.',
        action: 'Suggest alternative'
      }
    }
    return {
      headline: 'Manual review required',
      body: 'Gather missing evidence and confirm affordability before approval.',
      action: 'Route to review'
    }
  }, [result])

  return (
    <div className="app">
      <header className="header">
        <div className="logo">
          <img
            className="logo-image"
            src="/kifiya-logo.png"
            alt="Kifiya Financial Technology logo"
          />
          <div>
            <div className="logo-title">Kifiya Financial Technology</div>
            <div className="logo-subtitle">Credit Tier AI Platform</div>
          </div>
        </div>
        <div className={`status-pill status-${serviceStatus}`}>
          <span className="status-dot"></span>
          {serviceStatus === 'online' ? 'Decisioning service online' : 'Decisioning service offline'}
        </div>
      </header>

      <div className="summary-strip">
        <div className="summary-card">
          <div className="summary-label">Service status</div>
          <div className="summary-value">{serviceStatus === 'online' ? 'Online' : 'Offline'}</div>
        </div>
        <div className="summary-card">
          <div className="summary-label">Policy version</div>
          <div className="summary-value">{result?.policy_version || 'v2'}</div>
        </div>
        <div className="summary-card">
          <div className="summary-label">Model version</div>
          <div className="summary-value">{result?.model_version || 'v1.0'}</div>
        </div>
        <div className="summary-card">
          <div className="summary-label">Last scored</div>
          <div className="summary-value">
            {lastScoredAt ? lastScoredAt.toLocaleTimeString() : 'Not yet'}
          </div>
        </div>
      </div>

      <main className="main-grid">
        <section className="panel panel-left">
          <div className="card hero-card" style={{ '--delay': '0.05s' }}>
            <div className="hero-eyebrow">Executive decisioning workspace</div>
            <h1>Run a decision and inspect the AI rationale.</h1>
            <p className="hero-subtitle">
              One place to score, validate, and record outcomes with policy guardrails.
            </p>
          </div>

          <div className="card" style={{ '--delay': '0.1s' }}>
            <div className="card-header">
              <div>
                <h2 className="card-title">Demo Profiles</h2>
                <p className="card-subtitle">Curated scenarios for live demos</p>
              </div>
              <div className="card-chip">Ready</div>
            </div>
            <div className="profile-grid">
              {demoProfiles.map((profile) => (
                <button
                  key={profile.id}
                  type="button"
                  className={`profile-card ${activeProfile === profile.id ? 'active' : ''}`}
                  onClick={() => applyProfile(profile)}
                >
                  <div className="profile-title">{profile.title}</div>
                  <div className="profile-subtitle">{profile.subtitle}</div>
                  <div className="profile-meta">
                    <span>{profile.productType.replace(/_/g, ' ')}</span>
                    <span>{profile.customerRef}</span>
                  </div>
                </button>
              ))}
            </div>
          </div>

          <div className="card" style={{ '--delay': '0.15s' }}>
            <div className="card-header">
              <div>
                <h2 className="card-title">Credit Assessment</h2>
                <p className="card-subtitle">Adjust wallet signals and behavior inputs</p>
              </div>
              <div className="card-chip">Inputs</div>
            </div>

            <form onSubmit={handleSubmit}>
              <div className="form-row">
                <div className="form-group">
                  <label className="form-label">Customer Reference</label>
                  <input
                    type="text"
                    name="customer_ref"
                    className="form-input"
                    value={customerRef}
                    onChange={(e) => setCustomerRef(e.target.value)}
                  />
                </div>
                <div className="form-group">
                  <label className="form-label">Product Type</label>
                  <select
                    className="form-input"
                    value={productType}
                    onChange={(e) => setProductType(e.target.value)}
                  >
                    {productTypes.map((type) => (
                      <option key={type.value} value={type.value}>
                        {type.label}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <div className="form-row">
                <div className="form-group">
                  <label className="form-label">Wallet Age (days)</label>
                  <input
                    type="number"
                    name="wallet_age_days"
                    className="form-input"
                    value={formData.wallet_age_days}
                    onChange={handleChange}
                  />
                </div>
                <div className="form-group">
                  <label className="form-label">Employment Tenure (months)</label>
                  <input
                    type="number"
                    name="employment_tenure_months"
                    className="form-input"
                    value={formData.employment_tenure_months}
                    onChange={handleChange}
                  />
                </div>
              </div>

              <div className="form-row">
                <div className="form-group">
                  <label className="form-label">Inflow (90 days)</label>
                  <input
                    type="number"
                    name="inflow_90d"
                    className="form-input"
                    value={formData.inflow_90d}
                    onChange={handleChange}
                  />
                </div>
                <div className="form-group">
                  <label className="form-label">Outflow (90 days)</label>
                  <input
                    type="number"
                    name="outflow_90d"
                    className="form-input"
                    value={formData.outflow_90d}
                    onChange={handleChange}
                  />
                </div>
              </div>

              <div className="form-row">
                <div className="form-group">
                  <label className="form-label">Average Balance (90d)</label>
                  <input
                    type="number"
                    name="avg_balance_90d"
                    className="form-input"
                    value={formData.avg_balance_90d}
                    onChange={handleChange}
                  />
                </div>
                <div className="form-group">
                  <label className="form-label">Inflow Volatility</label>
                  <input
                    type="number"
                    step="0.01"
                    name="inflow_volatility"
                    className="form-input"
                    value={formData.inflow_volatility}
                    onChange={handleChange}
                  />
                </div>
              </div>

              <div className="form-row">
                <div className="form-group">
                  <label className="form-label">Savings Buffer Ratio</label>
                  <input
                    type="number"
                    step="0.01"
                    name="savings_buffer_ratio"
                    className="form-input"
                    value={formData.savings_buffer_ratio}
                    onChange={handleChange}
                  />
                </div>
                <div className="form-group">
                  <label className="form-label">Debt Payment Ratio</label>
                  <input
                    type="number"
                    step="0.01"
                    name="debt_payment_ratio"
                    className="form-input"
                    value={formData.debt_payment_ratio}
                    onChange={handleChange}
                  />
                </div>
              </div>

              <div className="form-row">
                <div className="form-group">
                  <label className="form-label">Repayment On-Time Ratio</label>
                  <input
                    type="number"
                    step="0.01"
                    name="repayment_on_time_ratio"
                    className="form-input"
                    value={formData.repayment_on_time_ratio}
                    onChange={handleChange}
                  />
                </div>
                <div className="form-group">
                  <label className="form-label">Income Sources Count</label>
                  <input
                    type="number"
                    name="income_sources_count"
                    className="form-input"
                    value={formData.income_sources_count}
                    onChange={handleChange}
                  />
                </div>
              </div>

              <div className="form-section-label">Banking signals (optional)</div>

              <div className="form-row">
                <div className="form-group">
                  <label className="form-label">Bank Account Age (days)</label>
                  <input
                    type="number"
                    name="bank_account_age_days"
                    className="form-input"
                    value={formData.bank_account_age_days}
                    onChange={handleChange}
                  />
                </div>
                <div className="form-group">
                  <label className="form-label">Avg Monthly Savings</label>
                  <input
                    type="number"
                    name="avg_monthly_savings"
                    className="form-input"
                    value={formData.avg_monthly_savings}
                    onChange={handleChange}
                  />
                </div>
              </div>

              <div className="form-row">
                <div className="form-group">
                  <label className="form-label">Overdraft Events (90d)</label>
                  <input
                    type="number"
                    name="overdraft_events_90d"
                    className="form-input"
                    value={formData.overdraft_events_90d}
                    onChange={handleChange}
                  />
                </div>
                <div className="form-group">
                  <label className="form-label">Cash Withdrawal Ratio</label>
                  <input
                    type="number"
                    step="0.01"
                    name="cash_withdrawal_ratio"
                    className="form-input"
                    value={formData.cash_withdrawal_ratio}
                    onChange={handleChange}
                  />
                </div>
              </div>

              <div className="form-row">
                <div className="form-group">
                  <label className="form-label">Salary Inflow Ratio</label>
                  <input
                    type="number"
                    step="0.01"
                    name="salary_inflow_ratio"
                    className="form-input"
                    value={formData.salary_inflow_ratio}
                    onChange={handleChange}
                  />
                </div>
                <div className="form-group">
                  <label className="form-label">Mobile Money Active Days (90d)</label>
                  <input
                    type="number"
                    name="mobile_money_active_days_90d"
                    className="form-input"
                    value={formData.mobile_money_active_days_90d}
                    onChange={handleChange}
                  />
                </div>
              </div>

              {error && (
                <div className="alert alert-error">
                  <div className="alert-title">Request failed</div>
                  <div className="alert-text">{error}</div>
                </div>
              )}

              <button
                type="submit"
                className="btn btn-primary btn-full"
                disabled={loading || serviceStatus !== 'online'}
              >
                {loading ? (
                  <>
                    <div className="spinner"></div>
                    Processing...
                  </>
                ) : (
                  <>Run credit assessment</>
                )}
              </button>
            </form>
          </div>
        </section>

        <section className="panel panel-right">
          <div className="card" style={{ '--delay': '0.1s' }}>
            <div className="card-header">
              <div>
                <h2 className="card-title">Decision Result</h2>
                <p className="card-subtitle">Policy-aligned outcome and limit</p>
              </div>
              <div className="card-chip">Output</div>
            </div>

            {!result && !loading && (
              <div className="empty-state">
                <p>Select a profile and run the assessment to generate a decision.</p>
              </div>
            )}

            {loading && (
              <div className="loading">
                <div className="spinner spinner-lg"></div>
                <p className="loading-text">Scoring with the risk model...</p>
              </div>
            )}

            {result && !loading && (
              <div className="result-panel">
                <div className="result-head">
                  <div className={`tier-badge tier-${result.tier}`}>Tier {result.tier}</div>
                  <div className={`decision-label decision-${result.decision.toLowerCase()}`}>
                    {result.decision}
                  </div>
                </div>

                <div className="limit-display">
                  {result.limit_amount.toLocaleString()}
                  <span className="limit-currency"> {result.currency}</span>
                </div>

                <div className="score-meter">
                  <div className="meter-track">
                    <div
                      className="meter-fill"
                      style={{
                        width: `${result.score * 100}%`
                      }}
                    ></div>
                  </div>
                  <div className="meter-labels">
                    <span>Risk score: {(result.score * 100).toFixed(1)}%</span>
                    <span>Confidence: {(result.confidence * 100).toFixed(1)}%</span>
                  </div>
                </div>

                <div className="stats-grid">
                  <div className="stat-card">
                    <div className="stat-value">{(result.score * 100).toFixed(0)}%</div>
                    <div className="stat-label">Risk score</div>
                  </div>
                  <div className="stat-card">
                    <div className="stat-value">{(result.confidence * 100).toFixed(0)}%</div>
                    <div className="stat-label">Confidence</div>
                  </div>
                  <div className="stat-card">
                    <div className="stat-value">v{result.model_version}</div>
                    <div className="stat-label">Model</div>
                  </div>
                </div>
              </div>
            )}
          </div>

          <div className="card" style={{ '--delay': '0.15s' }}>
            <div className="tab-bar">
              {tabs.map((tab) => (
                <button
                  key={tab.id}
                  type="button"
                  className={`tab-button ${activeTab === tab.id ? 'active' : ''}`}
                  onClick={() => setActiveTab(tab.id)}
                >
                  {tab.label}
                </button>
              ))}
            </div>

            {activeTab === 'metrics' && (
              <div className="tab-panel">
                <div className="signal-list">
                  {signalBars.map((item, idx) => (
                    <div key={idx} className="signal-row">
                      <div>
                        <div className="signal-label">{item.label}</div>
                        <div className="signal-value">{item.display}</div>
                      </div>
                      <div className="signal-bar">
                        <span style={{ width: `${Math.min(Math.abs(item.value) / 1000, 1) * 100}%` }} />
                      </div>
                    </div>
                  ))}
                </div>
                <div className="signal-meta">
                  <span>Inflow/Outflow ratio: {formatRatio(formData.inflow_90d / Math.max(formData.outflow_90d, 1))}</span>
                  <span>Savings buffer: {formatRatio(formData.savings_buffer_ratio)}</span>
                </div>
                {result?.reasons?.length ? (
                  <div className="tag-section">
                    <h4>Risk signals & policy reasons</h4>
                    <div className="tag-list">
                      {result.reasons.map((reason, idx) => (
                        <span key={idx} className="tag">
                          {reason.replace(/_/g, ' ')}
                        </span>
                      ))}
                    </div>
                  </div>
                ) : (
                  <p className="empty-hint">No policy reasons yet.</p>
                )}
              </div>
            )}

            {activeTab === 'ai' && (
              <div className="tab-panel">
                <div className="alert alert-info">
                  <div className="alert-title">Narrative</div>
                  <div className="alert-text">
                    {result?.explanation || 'Run a decision to generate the explanation.'}
                  </div>
                </div>
                <div className="insight-grid">
                  <div className="insight-card">
                    <h4>Missing evidence</h4>
                    {result?.missing_evidence_checklist?.length ? (
                      <ul>
                        {result.missing_evidence_checklist.map((item, idx) => (
                          <li key={idx}>{item}</li>
                        ))}
                      </ul>
                    ) : (
                      <p className="empty-hint">No missing evidence flagged.</p>
                    )}
                  </div>
                  <div className="insight-card">
                    <h4>Safe improvement tips</h4>
                    {result?.safe_improvement_tips?.length ? (
                      <ul>
                        {result.safe_improvement_tips.map((item, idx) => (
                          <li key={idx}>{item}</li>
                        ))}
                      </ul>
                    ) : (
                      <p className="empty-hint">No improvement tips available.</p>
                    )}
                  </div>
                </div>
                {agentAssist && (
                  <div className="assist-card">
                    <div className="assist-title">{agentAssist.headline}</div>
                    <p className="assist-text">{agentAssist.body}</p>
                    <button type="button" className="btn btn-ghost">
                      {agentAssist.action}
                    </button>
                  </div>
                )}
                {result?.similar_cases?.length ? (
                  <div className="similar-list">
                    {result.similar_cases.map((item, idx) => (
                      <div key={idx} className="similar-item">
                        <div>
                          <div className="similar-id">{item.decision_id}</div>
                          <div className="similar-meta">Tier {item.tier} • {item.decision}</div>
                        </div>
                        <div className="similar-score">{(item.similarity * 100).toFixed(1)}%</div>
                      </div>
                    ))}
                  </div>
                ) : (
                  <p className="empty-hint">No similar cases yet. Score a few decisions to build the library.</p>
                )}
              </div>
            )}

            {activeTab === 'outcomes' && (
              <div className="tab-panel">
                <form className="outcome-form" onSubmit={handleOutcomeSubmit}>
                  <div className="form-row">
                    <div className="form-group">
                      <label className="form-label">Status</label>
                      <select
                        className="form-input"
                        value={outcomeStatus}
                        onChange={(e) => setOutcomeStatus(e.target.value)}
                        disabled={!result}
                      >
                        <option value="PAID">Paid</option>
                        <option value="LATE">Late</option>
                        <option value="DEFAULT">Default</option>
                      </select>
                    </div>
                    <div className="form-group">
                      <label className="form-label">Days Late</label>
                      <input
                        type="number"
                        className="form-input"
                        value={outcomeDaysLate}
                        onChange={(e) => setOutcomeDaysLate(e.target.value)}
                        disabled={!result || outcomeStatus !== 'LATE'}
                      />
                    </div>
                  </div>

                  {outcomeNotice && <div className="alert">{outcomeNotice}</div>}

                  <button
                    type="submit"
                    className="btn btn-primary btn-full"
                    disabled={!result || outcomeLoading}
                  >
                    {outcomeLoading ? 'Recording...' : 'Record outcome'}
                  </button>
                </form>
              </div>
            )}

            {activeTab === 'decisions' && (
              <div className="tab-panel">
                <div className="card-header">
                  <div>
                    <h3 className="card-title">Decision history</h3>
                    <p className="card-subtitle">Recent decisions and limits</p>
                  </div>
                  <button type="button" className="btn btn-ghost" onClick={fetchDecisions}>
                    Refresh
                  </button>
                </div>
                {decisionLoading ? (
                  <p className="empty-hint">Loading decisions...</p>
                ) : (
                  <div className="decision-table">
                    {decisions.map((item) => (
                      <button
                        key={item.decision_id}
                        type="button"
                        className="decision-row"
                        onClick={() => fetchDecisionDetail(item.decision_id)}
                      >
                        <div>
                          <div className="decision-id">{item.decision_id}</div>
                          <div className="decision-meta">{item.customer_ref}</div>
                        </div>
                        <div className="decision-badge">Tier {item.tier}</div>
                        <div className="decision-status">{item.decision}</div>
                        <div className="decision-amount">{item.limit_amount?.toLocaleString?.() || 0} ETB</div>
                      </button>
                    ))}
                  </div>
                )}
                {decisionDetail && (
                  <div className="detail-grid">
                    <div>
                      <div className="detail-label">Customer</div>
                      <div className="detail-value">{decisionDetail.customer_ref}</div>
                    </div>
                    <div>
                      <div className="detail-label">Decision</div>
                      <div className="detail-value">{decisionDetail.decision}</div>
                    </div>
                    <div>
                      <div className="detail-label">Tier</div>
                      <div className="detail-value">{decisionDetail.tier}</div>
                    </div>
                    <div>
                      <div className="detail-label">Limit</div>
                      <div className="detail-value">
                        {decisionDetail.limit_amount} {decisionDetail.currency}
                      </div>
                    </div>
                  </div>
                )}
              </div>
            )}

            {activeTab === 'review' && (
              <div className="tab-panel">
                <div className="card-header">
                  <div>
                    <h3 className="card-title">Review queue</h3>
                    <p className="card-subtitle">Cases awaiting manual verification</p>
                  </div>
                  <button type="button" className="btn btn-ghost" onClick={fetchQueue}>
                    Refresh
                  </button>
                </div>
                {reviewLoading ? (
                  <p className="empty-hint">Loading queue...</p>
                ) : (
                  <div className="decision-table">
                    {reviewQueue.map((item) => (
                      <div key={item.decision_id} className="review-row">
                        <div>
                          <div className="decision-id">{item.decision_id}</div>
                          <div className="decision-meta">{item.customer_ref}</div>
                        </div>
                        <div className="decision-badge">Tier {item.tier}</div>
                        <div className="decision-status">{item.decision}</div>
                        <div className="action-group">
                          <button
                            type="button"
                            className="btn btn-ghost action-pill"
                            onClick={() => {
                              setActionType('REQUEST_DOCS')
                              submitAction(item.decision_id)
                            }}
                          >
                            Request docs
                          </button>
                          <button
                            type="button"
                            className="btn btn-ghost action-pill"
                            onClick={() => {
                              setActionType('ADD_EVIDENCE')
                              submitAction(item.decision_id)
                            }}
                          >
                            Add evidence
                          </button>
                          <button
                            type="button"
                            className="btn btn-primary action-pill"
                            onClick={() => {
                              setActionType('OVERRIDE_TIER')
                              submitAction(item.decision_id)
                            }}
                          >
                            Override tier
                          </button>
                        </div>
                      </div>
                    ))}
                  </div>
                )}

                <div className="form-row">
                  <div className="form-group">
                    <label className="form-label">Action type</label>
                    <select
                      className="form-input"
                      value={actionType}
                      onChange={(e) => setActionType(e.target.value)}
                    >
                      <option value="REQUEST_DOCS">Request docs</option>
                      <option value="ADD_EVIDENCE">Add evidence</option>
                      <option value="OVERRIDE_TIER">Override tier</option>
                    </select>
                  </div>
                  <div className="form-group">
                    <label className="form-label">Reason code</label>
                    <select
                      className="form-input"
                      value={reasonCode}
                      onChange={(e) => setReasonCode(e.target.value)}
                    >
                      {reasonCodeOptions.map((option) => (
                        <option key={option.value} value={option.value}>
                          {option.label}
                        </option>
                      ))}
                    </select>
                  </div>
                </div>
                {actionType === 'OVERRIDE_TIER' && (
                  <div className="form-group">
                    <label className="form-label">Override tier (1-5)</label>
                    <input
                      type="number"
                      min="1"
                      max="5"
                      className="form-input"
                      value={overrideTier}
                      onChange={(e) => setOverrideTier(e.target.value)}
                    />
                  </div>
                )}
                {actionNotice && <div className="alert">{actionNotice}</div>}
              </div>
            )}
          </div>
        </section>
      </main>
    </div>
  )
}

function buildEvidence(reasonCode) {
  if (reasonCode === 'VER_KYC_VERIFIED') {
    return {
      verification_method: 'NATIONAL_ID',
      verified_at: new Date().toISOString(),
      verifier_role: 'AGENT'
    }
  }
  if (reasonCode === 'VER_INCOME_VERIFIED') {
    return {
      evidence_type: 'BANK_STATEMENT',
      window_days: 90,
      verified_at: new Date().toISOString()
    }
  }
  if (reasonCode === 'BNK_SAVINGS_BUFFER_CONFIRMED') {
    return {
      average_balance: 12000,
      currency: 'ETB',
      window_days: 90
    }
  }
  return {
    missing_period_days: 30,
    source: 'BANK_PDF'
  }
}

export default App
