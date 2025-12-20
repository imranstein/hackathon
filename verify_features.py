import requests
import json
import time

API_BASE = "http://localhost:8080"
AUTH_URL = f"{API_BASE}/auth/login"
SCORE_URL = f"{API_BASE}/score"
DECISIONS_URL = f"{API_BASE}/decisions"

# Test User Credentials (from DataInitializer)
USER_EMAIL = "demouser@example.com"
USER_PASS = "password123"

def login():
    print(f"Logging in as {USER_EMAIL}...")
    try:
        res = requests.post(AUTH_URL, json={"email": USER_EMAIL, "password": USER_PASS})
        if res.status_code == 200:
            token = res.json()["token"]
            print("Login successful.")
            return token
        else:
            print(f"Login failed: {res.status_code} {res.text}")
            return None
    except Exception as e:
        print(f"Login error: {e}")
        return None

def get_decision_count(token):
    try:
        res = requests.get(DECISIONS_URL, headers={"Authorization": f"Bearer {token}"})
        if res.status_code == 200:
            return res.json()["total"]
        return -1
    except:
        return -1

def run_score(token, simulation=False):
    payload = {
        "request_id": f"test-{'sim' if simulation else 'real'}-{int(time.time())}",
        "customer_ref": "cust-123",
        "product_type": "loan",
        "as_of": "2023-10-27T10:00:00Z",
        "simulation": simulation,
        "features": {
            "wallet_age_days": 400,
            "inflow_90d": 60000.0,
            "outflow_90d": 45000.0,
            "inflow_volatility": 0.2,
            "avg_balance_90d": 20000.0,
            "savings_buffer_ratio": 0.2,
            "debt_payment_ratio": 0.3,
            "repayment_on_time_ratio": 0.95,
            "employment_tenure_months": 36,
            "income_sources_count": 2
        }
    }
    
    print(f"Running {'SIMULATION' if simulation else 'REAL'} scoring...")
    res = requests.post(SCORE_URL, json=payload, headers={"Authorization": f"Bearer {token}"})
    if res.status_code == 200:
        data = res.json()
        print(f"Success. Score: {data.get('score')}")
        
        # Check XAI
        factors = data.get("top_factors", [])
        if factors:
            print("Top Factors found:")
            for f in factors:
                desc = f.get("description", "NO_DESCRIPTION")
                print(f" - {f.get('feature')}: {f.get('contribution')} ({desc})")
        else:
            print("WARNING: No top_factors returned!")
            
        return True
    else:
        print(f"Failed: {res.status_code} {res.text}")
        return False

def main():
    token = login()
    if not token:
        print("Cannot proceed without token.")
        return

    # Check initial count
    initial_count = get_decision_count(token)
    print(f"Initial Decision Count: {initial_count}")
    
    # Run Simulation
    if run_score(token, simulation=True):
        print("Simulation run completed.")
    
    # Check count again
    after_sim_count = get_decision_count(token)
    print(f"Count after Simulation: {after_sim_count}")
    
    if after_sim_count == initial_count:
        print("PASS: Simulation did NOT increase decision count.")
    else:
        print("FAIL: Simulation increased decision count!")

    # Run Real
    if run_score(token, simulation=False):
        print("Real run completed.")
        
    # Check count again
    final_count = get_decision_count(token)
    print(f"Final Decision Count: {final_count}")
    
    if final_count > after_sim_count:
        print("PASS: Real request increased decision count.")
    else:
        print("FAIL: Real request did NOT increase decision count.")

if __name__ == "__main__":
    main()
