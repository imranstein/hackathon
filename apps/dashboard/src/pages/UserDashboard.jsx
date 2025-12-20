import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import CreditForm from '../components/CreditForm';
import DecisionResult from '../components/DecisionResult';

const API_BASE = import.meta.env.VITE_DECISIONING_URL || 'http://localhost:8080';

export default function UserDashboard() {
  const [activeTab, setActiveTab] = useState('apply');
  const [result, setResult] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);
  const navigate = useNavigate();

  const handleScore = async ({ customerRef, productType, formData }) => {
    setLoading(true);
    setError(null);
    setResult(null);

    const isSimulation = activeTab === 'simulate';
    const endpoint = isSimulation ? `${API_BASE}/score/simulate` : `${API_BASE}/score`;

    try {
      const payload = {
        request_id: `${isSimulation ? 'sim' : 'req'}-${Date.now()}`,
        customer_ref: customerRef || `cust_${Date.now()}`,
        product_type: productType,
        as_of: new Date().toISOString(),
        features: formData
      };

      const response = await fetch(endpoint, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload)
      });

      if (!response.ok) {
        const errData = await response.json();
        throw new Error(errData.message || 'Scoring failed');
      }

      const data = await response.json();
      setResult(data);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="app">
      <header className="header">
        <div className="logo">
          <div>
            <div className="logo-title">Credit Tier AI</div>
            <div className="logo-subtitle">User Dashboard</div>
          </div>
        </div>
        <div className="header-actions">
          <div className="tab-bar">
            <button
              type="button"
              onClick={() => { setActiveTab('apply'); setResult(null); setError(null); }}
              className={`tab-button ${activeTab === 'apply' ? 'active' : ''}`}
            >
              Apply
            </button>
            <button
              type="button"
              onClick={() => { setActiveTab('simulate'); setResult(null); setError(null); }}
              className={`tab-button ${activeTab === 'simulate' ? 'active' : ''}`}
            >
              Simulate
            </button>
          </div>
          <button onClick={() => navigate('/login')} className="btn action-pill">
            Logout
          </button>
        </div>
      </header>

      <div className="page-summary">
        <h2>{activeTab === 'apply' ? 'Credit Application' : 'Score Simulator'}</h2>
        <p>
          {activeTab === 'apply'
            ? 'Complete the form to receive an instant credit decision.'
            : 'Adjust values to see how different factors impact your tier.'}
        </p>
      </div>

      <div className="main-grid">
        <section className="panel panel-left">
          <CreditForm
            onSubmit={handleScore}
            loading={loading}
            error={error}
            isSimulation={activeTab === 'simulate'}
          />
        </section>
        <section className="panel panel-right">
          <DecisionResult result={result} loading={loading} />
        </section>
      </div>
    </div>
  );
}
