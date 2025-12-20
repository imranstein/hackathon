#!/bin/bash

# Base URL
API_URL="http://localhost:8080"

echo "========================================================"
echo "Verifying Backend Advanced Features (DEBUG MODE)"
echo "========================================================"

# 1. Test Simulation Endpoint
echo ""
echo "[TEST 1] Testing /score/simulate"
SIM_REQUEST_ID="sim-$(date +%s)"
# Remove -s to see progress if needed, but keeping it for now, just printing output
SIM_RESPONSE=$(curl -v -X POST "$API_URL/score/simulate" \
  -H "Content-Type: application/json" \
  -d '{
    "request_id": "'"$SIM_REQUEST_ID"'",
    "customer_ref": "SIM_USER_001",
    "product_type": "Bnpl",
    "as_of": "2023-10-27T10:00:00Z",
    "features": {
        "wallet_age_days": 365,
        "inflow_90d": 15000.00,
        "outflow_90d": 12000.00,
        "inflow_volatility": 0.1,
        "avg_balance_90d": 3000.00,
        "savings_buffer_ratio": 0.25,
        "debt_payment_ratio": 0.1,
        "repayment_on_time_ratio": 1.0,
        "employment_tenure_months": 24,
        "income_sources_count": 1,
        "region_code": "ADDIS_ABABA",
        "bank_account_age_days": 1000,
        "avg_monthly_savings": 500.00,
        "overdraft_events_90d": 0,
        "cash_withdrawal_ratio": 0.1,
        "salary_inflow_ratio": 0.9,
        "mobile_money_active_days_90d": 80
    }
  }' 2>&1)

echo "Simulation Response Raw:"
echo "$SIM_RESPONSE"

# 2. Test Agent Override Guardrail
echo ""
echo "[TEST 2] Testing Agent Override Guardrail"

# Create a regular decision
REAL_REQUEST_ID="real-$(date +%s)"
SCORE_RESPONSE=$(curl -v -X POST "$API_URL/score" \
  -H "Content-Type: application/json" \
  -d '{
    "request_id": "'"$REAL_REQUEST_ID"'",
    "customer_ref": "OVERRIDE_TEST_USER",
    "product_type": "Bnpl",
    "as_of": "2023-10-27T10:00:00Z",
    "features": {
        "wallet_age_days": 100,
        "inflow_90d": 5000.00,
        "outflow_90d": 4500.00,
        "inflow_volatility": 0.5,
        "avg_balance_90d": 500.00
    }
  }' 2>&1)

echo "Score Response Raw:"
echo "$SCORE_RESPONSE"

# Extract ID for override attempt (simple python parser might be better but grep for now)
# Looking for "decision_id":"UUID"
DECISION_ID=$(echo "$SCORE_RESPONSE" | grep -o 'decision_id":"[^"]*"' | cut -d'"' -f3)

if [ -z "$DECISION_ID" ]; then
    echo "FAILED to get decision ID. Cannot proceed with override test."
else
    echo "Got Decision ID: $DECISION_ID"
    
    # Attempt Override
    echo "Attempting Override..."
    OVERRIDE_RESPONSE=$(curl -v -X POST "$API_URL/agent/actions" \
      -H "Content-Type: application/json" \
      -d '{
        "decision_id": "'"$DECISION_ID"'",
        "agent_id": "test-agent-001",
        "action_type": "OVERRIDE_TIER",
        "override_to_tier": 2,
        "reason_codes": ["MANUAL_REVIEW_COMPLETED"],
        "evidence": {},
        "notes": "Testing override functionality"
      }' 2>&1)
      
    echo "Override Response Raw:"
    echo "$OVERRIDE_RESPONSE"
fi

