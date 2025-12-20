import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { reasonCodeOptions, buildEvidence } from '../utils/decisionUtils';

const API_BASE = import.meta.env.VITE_DECISIONING_URL || 'http://localhost:8080';

export default function AgentDashboard() {
  const [activeTab, setActiveTab] = useState('queue');
  const [reviewQueue, setReviewQueue] = useState([]);
  const [decisions, setDecisions] = useState([]);
  const [loading, setLoading] = useState(false);
  const [actionNotice, setActionNotice] = useState(null);
  const navigate = useNavigate();

  // Action State
  const [selectedDecisionId, setSelectedDecisionId] = useState(null);
  const [actionType, setActionType] = useState('REQUEST_DOCS');
  const [overrideTier, setOverrideTier] = useState('');
  const [reasonCode, setReasonCode] = useState(reasonCodeOptions[0].value);

  useEffect(() => {
    if (activeTab === 'queue') fetchQueue();
    if (activeTab === 'history') fetchDecisions();
  }, [activeTab]);

  const fetchQueue = async () => {
    setLoading(true);
    try {
      const response = await fetch(`${API_BASE}/review/queue?limit=10`);
      const data = await response.json();
      setReviewQueue(data.items || []);
    } catch (e) {
      console.error(e);
      setReviewQueue([]);
    } finally {
      setLoading(false);
    }
  };

  const fetchDecisions = async () => {
    setLoading(true);
    try {
      const response = await fetch(`${API_BASE}/decisions?page=0&size=20`);
      const data = await response.json();
      setDecisions(data.items || []);
    } catch (e) {
      console.error(e);
      setDecisions([]);
    } finally {
      setLoading(false);
    }
  };

  const submitAction = async (decisionId) => {
    setActionNotice(null);
    if (actionType === 'OVERRIDE_TIER' && !overrideTier) {
      setActionNotice('Override tier is required for this action.');
      return;
    }

    const payload = {
      decision_id: decisionId,
      agent_id: 'agent_demo_001',
      action_type: actionType,
      override_to_tier: actionType === 'OVERRIDE_TIER' ? Number(overrideTier) : null,
      reason_codes: [reasonCode],
      evidence: buildEvidence(reasonCode),
      notes: 'Demo Agent Action'
    };

    try {
      const response = await fetch(`${API_BASE}/agent/actions`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload)
      });

      if (!response.ok) {
        const errData = await response.json();
        throw new Error(errData.message || 'Action failed');
      }

      setActionNotice('Action recorded successfully.');
      setTimeout(() => setActionNotice(null), 3000);
      fetchQueue();
      setSelectedDecisionId(null);
    } catch (err) {
      setActionNotice(err.message);
    }
  };

  return (
    <div className="app">
      <header className="header">
        <div className="logo">
          <div>
            <div className="logo-title">Credit Tier AI</div>
            <div className="logo-subtitle">Agent Dashboard</div>
          </div>
        </div>
        <div className="header-actions">
          <div className="tab-bar">
            <button
              type="button"
              onClick={() => setActiveTab('queue')}
              className={`tab-button ${activeTab === 'queue' ? 'active' : ''}`}
            >
              Review Queue
            </button>
            <button
              type="button"
              onClick={() => setActiveTab('history')}
              className={`tab-button ${activeTab === 'history' ? 'active' : ''}`}
            >
              History
            </button>
          </div>
          <button onClick={() => navigate('/login')} className="btn action-pill">
            Logout
          </button>
        </div>
      </header>

      <div className="page-summary">
        <h2>{activeTab === 'queue' ? 'Review Queue' : 'Decision History'}</h2>
        <button
          type="button"
          onClick={activeTab === 'queue' ? fetchQueue : fetchDecisions}
          className="btn action-pill"
        >
          Refresh
        </button>
      </div>

      <div className="panel">
        {loading && (
          <div className="card loading">
            <div className="spinner spinner-lg"></div>
            <p className="loading-text">Loading data...</p>
          </div>
        )}

        {/* Review Queue Tab */}
        {!loading && activeTab === 'queue' && (
          <div className="card" style={{ '--delay': '0.05s' }}>
            <div className="card-header">
              <div>
                <h2 className="card-title">Pending Reviews</h2>
                <p className="card-subtitle">{reviewQueue.length} items awaiting action</p>
              </div>
              <div className="card-chip">Queue</div>
            </div>

            {reviewQueue.length === 0 && (
              <div className="empty-state">
                <p>No items in the review queue.</p>
              </div>
            )}

            <div className="queue-list">
              {reviewQueue.map((item) => (
                <div key={item.decision_id} className="queue-item">
                  <div className="queue-info">
                    <div className="queue-ref">{item.customer_ref}</div>
                    <div className="queue-meta">
                      ID: {item.decision_id?.substring(0, 8)}...
                    </div>
                    <div className="queue-badges">
                      <span className={`tier-badge tier-${item.tier}`}>Tier {item.tier}</span>
                      <span className={`decision-label decision-${item.decision?.toLowerCase()}`}>
                        {item.decision}
                      </span>
                    </div>
                  </div>
                  <button
                    type="button"
                    onClick={() => setSelectedDecisionId(selectedDecisionId === item.decision_id ? null : item.decision_id)}
                    className="btn action-pill"
                  >
                    {selectedDecisionId === item.decision_id ? 'Cancel' : 'Action'}
                  </button>

                  {selectedDecisionId === item.decision_id && (
                    <div className="action-panel">
                      <h4>Perform Action</h4>
                      <div className="form-row">
                        <div className="form-group">
                          <label className="form-label">Action Type</label>
                          <select
                            value={actionType}
                            onChange={(e) => setActionType(e.target.value)}
                            className="form-input"
                          >
                            <option value="REQUEST_DOCS">Request Documents</option>
                            <option value="ADD_EVIDENCE">Add Evidence</option>
                            <option value="OVERRIDE_TIER">Override Tier</option>
                          </select>
                        </div>
                        <div className="form-group">
                          <label className="form-label">Reason Code</label>
                          <select
                            value={reasonCode}
                            onChange={(e) => setReasonCode(e.target.value)}
                            className="form-input"
                          >
                            {reasonCodeOptions.map((opt) => (
                              <option key={opt.value} value={opt.value}>
                                {opt.label}
                              </option>
                            ))}
                          </select>
                        </div>
                      </div>

                      {actionType === 'OVERRIDE_TIER' && (
                        <div className="form-group">
                          <label className="form-label">New Tier (1-5)</label>
                          <input
                            type="number"
                            min="1"
                            max="5"
                            value={overrideTier}
                            onChange={(e) => setOverrideTier(e.target.value)}
                            className="form-input"
                          />
                        </div>
                      )}

                      {actionNotice && (
                        <div className="alert alert-error">
                          <div className="alert-text">{actionNotice}</div>
                        </div>
                      )}

                      <button
                        type="button"
                        onClick={() => submitAction(item.decision_id)}
                        className="btn btn-primary"
                      >
                        Submit Action
                      </button>
                    </div>
                  )}
                </div>
              ))}
            </div>
          </div>
        )}

        {/* Decision History Tab */}
        {!loading && activeTab === 'history' && (
          <div className="card" style={{ '--delay': '0.05s' }}>
            <div className="card-header">
              <div>
                <h2 className="card-title">Decision History</h2>
                <p className="card-subtitle">Recent credit decisions</p>
              </div>
              <div className="card-chip">History</div>
            </div>

            {decisions.length === 0 && (
              <div className="empty-state">
                <p>No decisions found.</p>
              </div>
            )}

            <div className="history-table">
              <div className="history-header">
                <span>Date</span>
                <span>Reference</span>
                <span>Tier</span>
                <span>Limit</span>
                <span>Status</span>
              </div>
              {decisions.map((decision) => (
                <div key={decision.decision_id} className="history-row">
                  <span>{new Date(decision.created_at || Date.now()).toLocaleDateString()}</span>
                  <span className="history-ref">{decision.customer_ref}</span>
                  <span>
                    <span className={`tier-badge tier-${decision.tier}`}>Tier {decision.tier}</span>
                  </span>
                  <span>{decision.limit_amount?.toLocaleString() || 0} {decision.currency}</span>
                  <span>
                    <span className={`decision-label decision-${decision.decision?.toLowerCase()}`}>
                      {decision.decision}
                    </span>
                  </span>
                </div>
              ))}
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
