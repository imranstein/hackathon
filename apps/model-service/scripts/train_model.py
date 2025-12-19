"""Train logistic regression model on synthetic data."""
import sys
from pathlib import Path

import pandas as pd
import numpy as np
import joblib
from sklearn.linear_model import LogisticRegression
from sklearn.model_selection import train_test_split
from sklearn.metrics import f1_score, precision_score, recall_score, confusion_matrix

# Add parent to path for imports
sys.path.insert(0, str(Path(__file__).parent.parent))
from services.preprocessing import FeaturePreprocessor


def load_training_data(data_path: Path) -> pd.DataFrame:
    """Load and clean training data."""
    df = pd.read_csv(data_path)
    print(f"Loaded {len(df)} rows from {data_path}")
    return df


def prepare_features(df: pd.DataFrame, preprocessor: FeaturePreprocessor) -> np.ndarray:
    """Prepare feature matrix from dataframe."""
    X = []
    for _, row in df.iterrows():
        features = {
            "wallet_age_days": row.get("wallet_age_days"),
            "inflow_90d": row.get("inflow_90d"),
            "outflow_90d": row.get("outflow_90d"),
            "inflow_volatility": row.get("inflow_volatility"),
            "avg_balance_90d": row.get("avg_balance_90d"),
            "savings_buffer_ratio": row.get("savings_buffer_ratio") if pd.notna(row.get("savings_buffer_ratio")) else None,
            "debt_payment_ratio": row.get("debt_payment_ratio") if pd.notna(row.get("debt_payment_ratio")) else None,
            "repayment_on_time_ratio": row.get("repayment_on_time_ratio") if pd.notna(row.get("repayment_on_time_ratio")) else None,
            "employment_tenure_months": row.get("employment_tenure_months") if pd.notna(row.get("employment_tenure_months")) else None,
            "income_sources_count": row.get("income_sources_count") if pd.notna(row.get("income_sources_count")) else None,
        }
        X.append(preprocessor.preprocess(features))
    return np.array(X)


def train_model(data_path: Path, output_path: Path):
    """Train logistic regression model and save."""
    # Load data
    df = load_training_data(data_path)
    
    # Calculate medians and scales from training data for preprocessing
    preprocessor = FeaturePreprocessor()
    
    # Update preprocessor with actual medians from data
    feature_cols = preprocessor.FEATURE_ORDER
    for col in feature_cols:
        if col in df.columns:
            median = df[col].median()
            std = df[col].std()
            if pd.notna(median):
                preprocessor.medians[col] = float(median)
            if pd.notna(std) and std > 0:
                preprocessor.scales[col] = float(std)
    
    # Prepare features and labels
    X = prepare_features(df, preprocessor)
    
    # Target: 0 = non-default (good), 1 = default (bad)
    # We predict probability of non-default as risk_score
    y = df["label_default"].values
    
    # Train/test split
    X_train, X_test, y_train, y_test = train_test_split(
        X, y, test_size=0.2, random_state=42, stratify=y
    )
    
    print(f"Training set: {len(X_train)} samples")
    print(f"Test set: {len(X_test)} samples")
    print(f"Default rate in training: {y_train.mean():.2%}")
    
    # Train logistic regression
    model = LogisticRegression(
        C=1.0,
        class_weight="balanced",
        max_iter=1000,
        random_state=42
    )
    model.fit(X_train, y_train)
    
    # Evaluate on test set
    y_pred = model.predict(X_test)
    y_proba = model.predict_proba(X_test)[:, 1]
    
    print("\n=== Test Set Metrics ===")
    print(f"F1 Score: {f1_score(y_test, y_pred):.4f}")
    print(f"Precision: {precision_score(y_test, y_pred):.4f}")
    print(f"Recall: {recall_score(y_test, y_pred):.4f}")
    print(f"Confusion Matrix:\n{confusion_matrix(y_test, y_pred)}")
    
    # Feature importance
    print("\n=== Feature Importance (Coefficients) ===")
    for name, coef in sorted(zip(feature_cols, model.coef_[0]), key=lambda x: abs(x[1]), reverse=True):
        print(f"  {name}: {coef:.4f}")
    
    # Save model and preprocessor stats
    output_path.parent.mkdir(parents=True, exist_ok=True)
    
    model_data = {
        "model": model,
        "medians": preprocessor.medians,
        "scales": preprocessor.scales,
        "feature_order": feature_cols,
        "version": "1.0.0",
    }
    joblib.dump(model_data, output_path)
    print(f"\nModel saved to {output_path}")
    
    # Also save just the model for the inference service
    joblib.dump(model, output_path.parent / "credit_model.joblib")
    print(f"Model artifact saved to {output_path.parent / 'credit_model.joblib'}")


if __name__ == "__main__":
    # Paths
    script_dir = Path(__file__).parent.parent
    data_path = script_dir.parent.parent / "data" / "synthetic" / "train.csv"
    output_path = script_dir / "model" / "credit_model_full.joblib"
    
    if not data_path.exists():
        print(f"Error: Training data not found at {data_path}")
        sys.exit(1)
    
    train_model(data_path, output_path)
