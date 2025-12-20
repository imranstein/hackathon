import React, { useState } from 'react';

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
];

const productTypes = [
  { value: 'MICRO_LOAN', label: 'Micro Loan' },
  { value: 'BNPL', label: 'BNPL' },
  { value: 'BUY_NOW_PAY_LATER', label: 'Buy Now Pay Later' },
  { value: 'SME_LOAN', label: 'SME Loan' },
  { value: 'SME_WORKING_CAPITAL', label: 'SME Working Capital' },
  { value: 'SALARY_ADVANCE', label: 'Salary Advance' }
];

export default function CreditForm({ onSubmit, loading, error, isSimulation }) {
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
  });
  
  const [productType, setProductType] = useState('MICRO_LOAN');
  const [customerRef, setCustomerRef] = useState('cust_demo_001');
  const [activeProfile, setActiveProfile] = useState(null);

  const handleChange = (e) => {
    const { name, value } = e.target;
    setFormData((prev) => ({
      ...prev,
      [name]: parseFloat(value) || 0
    }));
  };

  const applyProfile = (profile) => {
    setFormData(profile.data);
    setProductType(profile.productType);
    setCustomerRef(profile.customerRef);
    setActiveProfile(profile.id);
  };

  const handleSubmit = (e) => {
    e.preventDefault();
    onSubmit({
      customerRef,
      productType,
      formData
    });
  };

  return (
    <div className="space-y-6">
      {!isSimulation && (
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
      )}

      <div className="card" style={{ '--delay': '0.15s' }}>
        <div className="card-header">
          <div>
            <h2 className="card-title">{isSimulation ? 'Simulation Inputs' : 'Credit Assessment'}</h2>
            <p className="card-subtitle">
              {isSimulation ? 'Modify values to simulate outcomes' : 'Adjust wallet signals and behavior inputs'}
            </p>
          </div>
          <div className="card-chip">Inputs</div>
        </div>

        <form onSubmit={handleSubmit}>
          {/* Main Form Fields */}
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

          {/* Financials */}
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

          {/* Ratios */}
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

          {/* Banking Signals */}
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
            className={`btn ${isSimulation ? 'bg-green-600 hover:bg-green-700 text-white' : 'btn-primary'} btn-full`}
            disabled={loading}
          >
            {loading ? (
              <>
                <div className="spinner"></div>
                Processing...
              </>
            ) : (
              <>{isSimulation ? 'Run Simulation' : 'Run Credit Assessment'}</>
            )}
          </button>
        </form>
      </div>
    </div>
  );
}
