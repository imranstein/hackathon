import requests
import json
import time

BASE_URL = "http://localhost:8080"
headers = {"Content-Type": "application/json"}

def test_score():
    print("Testing /score...")
    payload = {
        "request_id": f"req-{int(time.time())}",
        "customer_ref": "test-backend-fix-001",
        "product_type": "BNPL",
        "as_of": "2023-12-20T10:00:00Z",
        "features": {
            "wallet_age_days": 365,
            "inflow_90d": 50000,
            "outflow_90d": 40000,
            "inflow_volatility": 0.3,
            "avg_balance_90d": 15000,
            "repayment_on_time_ratio": 0.95
        }
    }
    
    try:
        response = requests.post(f"{BASE_URL}/score", json=payload, headers=headers)
        print(f"Status: {response.status_code}")
        if response.status_code == 200:
            print("Response:", json.dumps(response.json(), indent=2))
            return True
        else:
            print("Error:", response.text)
            return False
    except Exception as e:
        print(f"Exception: {e}")
        return False

def test_security_endpoints():
    print("\nTesting Security Endpoints...")
    endpoints = ["/review/queue", "/decisions"]
    success = True
    
    for ep in endpoints:
        print(f"Checking {ep}...")
        try:
            response = requests.get(f"{BASE_URL}{ep}?limit=10", headers=headers)
            print(f"Status: {response.status_code}")
            if response.status_code == 200:
                print("Access Granted.")
                # print("Body:", response.json())
            elif response.status_code == 403:
                print("Access Denied (403) - Security Fix Failed!")
                success = False
            else:
                print(f"Unexpected status: {response.status_code}")
                success = False
        except Exception as e:
            print(f"Exception: {e}")
            success = False
            
    return success

if __name__ == "__main__":
    score_ok = test_score()
    sec_ok = test_security_endpoints()
    
    if score_ok and sec_ok:
        print("\n\n✅ BACKEND VERIFICATION SUCCESSFUL")
    else:
        print("\n\n❌ BACKEND VERIFICATION FAILED")
