import requests
import time
import sys
import json

# Configuration
DECISIONING_API_URL = "http://localhost:8080"
MODEL_SERVICE_URL = "http://localhost:8000"
AI_SERVICE_URL = "http://localhost:8010"

def check_health(name, url):
    print(f"Checking {name} at {url}...")
    try:
        # Try both /health and /docs or root for health check
        endpoints = ["/health", "/docs", "/actuator/health", "/"]
        for endpoint in endpoints:
            try:
                response = requests.get(f"{url}{endpoint}", timeout=5)
                if response.status_code < 400:
                    print(f"✅ {name} is UP (responded to {endpoint})")
                    return True
            except requests.exceptions.RequestException:
                continue
        print(f"❌ {name} is DOWN or unreachable")
        return False
    except Exception as e:
        print(f"❌ {name} check failed: {e}")
        return False

def test_score_endpoint():
    print("\nTesting /score endpoint on Decisioning API...")
    payload = {
        "request_id": "test-req-001",
        "customer_ref": "cust-123",
        "product_type": "BNPL",
        "as_of": "2025-12-19T12:00:00Z",
        "features": {
            "wallet_age_days": 365,
            "inflow_volatility": 0.5,
            "inflow_90d": 10000.0,
            "outflow_90d": 8000.0,
            "avg_balance_90d": 2000.0,
            "savings_buffer_ratio": 0.2,
            "debt_payment_ratio": 0.1,
            "repayment_on_time_ratio": 1.0,
            "employment_tenure_months": 24,
            "income_sources_count": 2
        }
    }
    
    try:
        response = requests.post(
            f"{DECISIONING_API_URL}/score", 
            json=payload,
            headers={"Content-Type": "application/json"}
        )
        
        if response.status_code == 200:
            data = response.json()
            print(f"✅ /score request successful!")
            print(f"   Tier: {data.get('tier')}")
            print(f"   Limits: {data.get('upper_limit')} - {data.get('lower_limit')}")
            print(f"   Reasoning: {data.get('reasoning')}")
            return True
        else:
            print(f"❌ /score request failed with status {response.status_code}")
            print(f"   Response: {response.text}")
            return False
    except Exception as e:
        print(f"❌ /score test exception: {e}")
        return False

def main():
    print("=== E2E Backend Verification ===")
    
    # Check services
    services_up = True
    services_up &= check_health("Model Service", MODEL_SERVICE_URL)
    services_up &= check_health("AI Service", AI_SERVICE_URL)
    services_up &= check_health("Decisioning API", DECISIONING_API_URL)
    
    if not services_up:
        print("\n❌ Not all services are running. Aborting E2E test.")
        # sys.exit(1) # Don't exit yet, try test anyway in case one probe failed but service works
    
    # Run business logic test
    print("\nRunning Business Logic Tests...")
    if test_score_endpoint():
        print("\n✅ E2E Backend Test PASSED")
    else:
        print("\n❌ E2E Backend Test FAILED")
        sys.exit(1)

if __name__ == "__main__":
    main()
