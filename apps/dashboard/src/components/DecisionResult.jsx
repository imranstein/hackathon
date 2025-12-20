import React, { useMemo } from 'react';

const tabs = [
  { id: 'metrics', label: 'Metrics' },
  { id: 'ai', label: 'AI Insights' },
  { id: 'outcomes', label: 'Outcomes' },
];

export default function DecisionResult({ result, loading, activeTab, setActiveTab }) {
    
  const formatRatio = (value) => Number(value || 0).toFixed(2);
  
  // Calculate signal bars based on result input or features if available
  // In the original App, it used formData. For now, we might receive features in result or pass them down
  // Simplification: We will just show the result card and the AI insights for now.
  
  const agentAssist = useMemo(() => {
    if (!result) return null;
    if (result.agent_suggestions && result.agent_suggestions.length > 0) {
      const suggestion = result.agent_suggestions[0];
      return {
        headline: suggestion.title,
        body: suggestion.description,
        action: suggestion.action?.replace(/_/g, ' ')
      };
    }
    if (result.decision === 'APPROVE') {
      return {
        headline: 'Fast-track approval',
        body: 'Proceed with automated approval.',
        action: 'Issue terms'
      };
    }
    return {
      headline: 'Manual review required',
      body: 'Check missing info.',
      action: 'Route to review'
    };
  }, [result]);

  return (
    <div className="space-y-6">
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
                <p>Run the assessment to generate a decision.</p>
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
                  {result.limit_amount?.toLocaleString()}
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
       
       {result && (
        <div className="card" style={{ '--delay': '0.15s' }}>
             <div className="tab-bar">
               <button className={`tab-button active`}>AI Insights</button>
             </div>
             
             <div className="tab-panel">
                 <div className="alert alert-info">
                   <div className="alert-title">Narrative</div>
                   <div className="alert-text">
                     {result.explanation || 'No explanation generated.'}
                   </div>
                 </div>
                 
                 <div className="insight-grid">
                   <div className="insight-card">
                     <h4>Missing evidence</h4>
                     {result.missing_evidence_checklist?.length ? (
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
                     {result.safe_improvement_tips?.length ? (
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
                 
                 {result.similar_cases?.length > 0 && (
                   <div className="similar-section mt-4">
                     <h4>Similar Cases</h4>
                      <div className="similar-list">
                        {result.similar_cases.map((item, idx) => (
                          <div key={idx} className="similar-item">
                            <div>
                              <div className="similar-id">{item.decision_id?.substring(0,8)}...</div>
                              <div className="similar-meta">Tier {item.tier} • {item.decision}</div>
                            </div>
                            <div className="similar-score">{(item.similarity * 100).toFixed(1)}%</div>
                          </div>
                        ))}
                      </div>
                   </div>
                 )}
             </div>
        </div>
       )}
    </div>
  );
}
