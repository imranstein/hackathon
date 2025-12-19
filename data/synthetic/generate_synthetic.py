import csv
import random
import math
from pathlib import Path

def clamp(x, lo, hi):
    return max(lo, min(hi, x))

def sigmoid(x):
    return 1.0 / (1.0 + math.exp(-x))

def generate_row():
    wallet_age_days = random.randint(0, 1500)
    inflow_90d = random.uniform(0, 250000)
    outflow_90d = inflow_90d * random.uniform(0.6, 1.2)
    inflow_volatility = random.uniform(0.05, 2.5)
    avg_balance_90d = random.uniform(0, 60000)
    savings_buffer_ratio = clamp(random.gauss(0.4, 0.3), 0, 2.5)
    debt_payment_ratio = clamp(random.gauss(0.35, 0.25), 0, 2.0)
    repayment_on_time_ratio = clamp(random.gauss(0.8, 0.2), 0, 1)
    employment_tenure_months = clamp(int(random.gauss(18, 12)), 0, 120)
    income_sources_count = clamp(int(random.gauss(2, 1)), 0, 8)

    # Synthetic label: default likelihood
    # Higher inflow, higher balance, better repayment, older wallet reduce risk
    # High volatility and high debt ratio increase risk
    x = 0.0
    x += -0.003 * (wallet_age_days / 10.0)
    x += -0.002 * (inflow_90d / 1000.0)
    x += -0.004 * (avg_balance_90d / 1000.0)
    x += -2.0 * repayment_on_time_ratio
    x += 1.3 * inflow_volatility
    x += 2.0 * debt_payment_ratio
    x += -0.15 * income_sources_count
    default_prob = sigmoid(x)

    # Label: 1 means default likely
    label = 1 if random.random() < default_prob else 0

    return {
        "wallet_age_days": wallet_age_days,
        "inflow_90d": round(inflow_90d, 2),
        "outflow_90d": round(outflow_90d, 2),
        "inflow_volatility": round(inflow_volatility, 3),
        "avg_balance_90d": round(avg_balance_90d, 2),
        "savings_buffer_ratio": round(savings_buffer_ratio, 3),
        "debt_payment_ratio": round(debt_payment_ratio, 3),
        "repayment_on_time_ratio": round(repayment_on_time_ratio, 3),
        "employment_tenure_months": employment_tenure_months,
        "income_sources_count": income_sources_count,
        "label_default": label,
    }

def main(out_path: str, n: int = 5000, seed: int = 42):
    random.seed(seed)
    out = Path(out_path)
    out.parent.mkdir(parents=True, exist_ok=True)

    fieldnames = [
        "wallet_age_days","inflow_90d","outflow_90d","inflow_volatility","avg_balance_90d",
        "savings_buffer_ratio","debt_payment_ratio","repayment_on_time_ratio","employment_tenure_months",
        "income_sources_count","label_default"
    ]
    with out.open("w", newline="", encoding="utf-8") as f:
        w = csv.DictWriter(f, fieldnames=fieldnames)
        w.writeheader()
        for _ in range(n):
            w.writerow(generate_row())

if __name__ == "__main__":
    main("data/synthetic/train.csv", n=5000, seed=42)
