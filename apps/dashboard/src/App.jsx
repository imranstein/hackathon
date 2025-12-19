import { useState, useEffect } from 'react'
import './App.css'

// API base URL - points to model-service
const API_BASE = 'http://localhost:8009'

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
    income_sources_count: 2
  })
  
  const [result, setResult] = useState(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState(null)
  const [serviceStatus, setServiceStatus] = useState('checking')

  // Check service health on load
  useEffect(() => {
    checkHealth()
  }, [])

  const checkHealth = async () => {
    try {
      const res = await fetch(`${API_BASE}/health`)
      if (res.ok) {
        setServiceStatus('online')
      } else {
        setServiceStatus('offline')
      }
    } catch {
      setServiceStatus('offline')
    }
  }

  const handleChange = (e) => {
    const { name, value } = e.target
    setFormData(prev => ({
      ...prev,
      [name]: parseFloat(value) || 0
    }))
  }

  const handleSubmit = async (e) => {
    e.preventDefault()
    setLoading(true)
    setError(null)
    
    try {
      const response = await fetch(`${API_BASE}/infer`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          as_of: new Date().toISOString(),
          features: formData
        })
      })
      
      if (!response.ok) {
        const errData = await response.json()
        throw new Error(errData.detail?.message || 'Scoring failed')
      }
      
      const data = await response.json()
      
      // Apply policy rules client-side for demo
      const tier = getTierFromScore(data.risk_score)
      const decision = getDecisionFromTier(tier, data.confidence)
      const limit = calculateLimit(tier, data.confidence)
      
      setResult({
        ...data,
        tier,
        decision,
        limit_amount: limit,
        currency: 'ETB'
      })
    } catch (err) {
      setError(err.message)
    } finally {
      setLoading(false)
    }
  }

  // Policy rules (matching PolicyEngine.java)
  const getTierFromScore = (score) => {
    if (score >= 0.85) return 1
    if (score >= 0.70) return 2
    if (score >= 0.55) return 3
    if (score >= 0.40) return 4
    return 5
  }

  const getDecisionFromTier = (tier, confidence) => {
    if (confidence < 0.55) return 'REVIEW'
    if (tier <= 2) return 'APPROVE'
    if (tier <= 4) return 'REVIEW'
    return 'REJECT'
  }

  const calculateLimit = (tier, confidence) => {
    const baseLimits = [0, 50000, 25000, 12000, 5000, 0]
    let multiplier = 0.8
    if (confidence >= 0.80) multiplier = 1.2
    else if (confidence >= 0.65) multiplier = 1.0
    return Math.round(baseLimits[tier] * multiplier)
  }

  return (
    <div className="app">
      <header className="header">
        <div className="logo">
          <div className="logo-icon">🎯</div>
          <span className="logo-text">Credit Tier AI</span>
        </div>
        <div className="service-status">
          <div className={`status-dot ${serviceStatus === 'online' ? 'status-online' : 'status-offline'}`}></div>
          <span>{serviceStatus === 'online' ? 'Model Service Online' : 'Connecting...'}</span>
        </div>
      </header>

      <main className="main-content">
        {/* Left: Scoring Form */}
        <div className="card">
          <div className="card-header">
            <h2 className="card-title">Credit Assessment</h2>
            <div className="card-icon">📊</div>
          </div>
          
          <form onSubmit={handleSubmit}>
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

            {error && (
              <div className="explanation-box" style={{borderColor: 'var(--accent-danger)'}}>
                <div className="explanation-title" style={{color: 'var(--accent-danger)'}}>Error</div>
                <div className="explanation-text">{error}</div>
              </div>
            )}

            <button 
              type="submit" 
              className="btn btn-primary btn-full"
              disabled={loading || serviceStatus !== 'online'}
            >
              {loading ? (
                <>
                  <div className="spinner" style={{width: '20px', height: '20px', borderWidth: '2px'}}></div>
                  Processing...
                </>
              ) : (
                <>🚀 Run Credit Assessment</>
              )}
            </button>
          </form>
        </div>

        {/* Right: Results */}
        <div className="card">
          <div className="card-header">
            <h2 className="card-title">Decision Result</h2>
            <div className="card-icon">✨</div>
          </div>

          {!result && !loading && (
            <div className="empty-state">
              <div className="empty-icon">🔮</div>
              <p>Enter customer data and run assessment to see results</p>
            </div>
          )}

          {loading && (
            <div className="loading">
              <div className="spinner"></div>
              <p className="loading-text">AI model analyzing credit profile...</p>
            </div>
          )}

          {result && !loading && (
            <div className="result-panel">
              <div className={`tier-badge tier-${result.tier}`}>
                {result.tier}
              </div>
              <div className={`decision-label decision-${result.decision.toLowerCase()}`}>
                {result.decision}
              </div>
              <div className="limit-display">
                {result.limit_amount.toLocaleString()}
                <span className="limit-currency"> {result.currency}</span>
              </div>

              {/* Score Meter */}
              <div className="score-meter">
                <div className="meter-track">
                  <div 
                    className="meter-fill" 
                    style={{
                      width: `${result.risk_score * 100}%`,
                      background: `linear-gradient(90deg, var(--tier-5), var(--tier-3), var(--tier-1))`
                    }}
                  ></div>
                </div>
                <div className="meter-labels">
                  <span>Risk Score: {(result.risk_score * 100).toFixed(1)}%</span>
                  <span>Confidence: {(result.confidence * 100).toFixed(1)}%</span>
                </div>
              </div>

              {/* Stats */}
              <div className="stats-grid">
                <div className="stat-card">
                  <div className="stat-value">{(result.risk_score * 100).toFixed(0)}%</div>
                  <div className="stat-label">Risk Score</div>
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

              {/* Top Factors */}
              {result.top_factors && result.top_factors.length > 0 && (
                <div className="factors-list">
                  <h4 style={{marginBottom: '0.75rem', color: 'var(--text-secondary)'}}>Key Contributing Factors</h4>
                  {result.top_factors.map((factor, idx) => (
                    <div key={idx} className="factor-item">
                      <span className="factor-name">{factor.feature.replace(/_/g, ' ')}</span>
                      <span className={`factor-value ${factor.contribution >= 0 ? 'factor-positive' : 'factor-negative'}`}>
                        {factor.contribution >= 0 ? '↑' : '↓'} {Math.abs(factor.contribution * 100).toFixed(1)}%
                      </span>
                    </div>
                  ))}
                </div>
              )}

              {/* Explanation */}
              <div className="explanation-box">
                <div className="explanation-title">AI Explanation</div>
                <div className="explanation-text">
                  {result.decision === 'APPROVE' && 
                    `This customer shows strong creditworthiness with a Tier ${result.tier} classification. 
                    The credit limit of ${result.limit_amount.toLocaleString()} ETB reflects their stable financial profile.`
                  }
                  {result.decision === 'REVIEW' && 
                    `This application requires additional review. The confidence level suggests more information 
                    may be needed to make a final determination.`
                  }
                  {result.decision === 'REJECT' && 
                    `Based on the current financial indicators, this application does not meet the minimum 
                    requirements for credit approval at this time.`
                  }
                </div>
              </div>
            </div>
          )}
        </div>
      </main>
    </div>
  )
}

export default App
