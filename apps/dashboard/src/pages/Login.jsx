import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';

export default function Login({ onLogin }) {
  const [selectedRole, setSelectedRole] = useState('user');
  const navigate = useNavigate();

  const handleLogin = (e) => {
    e.preventDefault();
    onLogin(selectedRole);
    navigate(selectedRole === 'agent' ? '/dashboard/agent' : '/dashboard/user');
  };

  return (
    <div className="login-page">
      <div className="login-container">
        <div className="login-card card">
          <div className="login-header">
            <div className="logo-image-wrapper">
              <svg xmlns="http://www.w3.org/2000/svg" width="48" height="48" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" className="login-icon">
                <path d="M12 2L2 7l10 5 10-5-10-5z" />
                <path d="M2 17l10 5 10-5" />
                <path d="M2 12l10 5 10-5" />
              </svg>
            </div>
            <h1 className="login-title">Credit Tier AI</h1>
            <p className="login-subtitle">Select your role to continue</p>
          </div>

          <form onSubmit={handleLogin} className="login-form">
            <div className="form-group">
              <label className="form-label">Select Role</label>
              <select
                id="role"
                name="role"
                className="form-input"
                value={selectedRole}
                onChange={(e) => setSelectedRole(e.target.value)}
              >
                <option value="user">User (Borrower)</option>
                <option value="agent">Agent (Credit Analyst)</option>
              </select>
            </div>

            <button type="submit" className="btn btn-primary btn-full">
              Sign in
            </button>
          </form>

          <div className="login-footer">
            <div className="login-divider">
              <span>Demo Mode</span>
            </div>
            <div className="login-hints">
              <p><strong>User Role:</strong> Credit Application & Simulation</p>
              <p><strong>Agent Role:</strong> Review Queue & Overrides</p>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
