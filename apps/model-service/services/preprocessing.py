"""Feature preprocessing pipeline for ML model."""
import numpy as np
from typing import Optional


class FeaturePreprocessor:
    """Handles feature normalization and null imputation.
    
    Uses median imputation for missing values and standard scaling.
    """
    
    # Feature order for model input (must match training)
    FEATURE_ORDER = [
        "wallet_age_days",
        "inflow_90d", 
        "outflow_90d",
        "inflow_volatility",
        "avg_balance_90d",
        "savings_buffer_ratio",
        "debt_payment_ratio",
        "repayment_on_time_ratio",
        "employment_tenure_months",
        "income_sources_count",
    ]
    
    # Default median values for imputation (from synthetic training data)
    DEFAULT_MEDIANS = {
        "wallet_age_days": 365.0,
        "inflow_90d": 50000.0,
        "outflow_90d": 45000.0,
        "inflow_volatility": 0.5,
        "avg_balance_90d": 10000.0,
        "savings_buffer_ratio": 0.5,
        "debt_payment_ratio": 0.3,
        "repayment_on_time_ratio": 0.8,
        "employment_tenure_months": 24.0,
        "income_sources_count": 1.0,
    }
    
    # Scaling factors (approximate std from training data)
    DEFAULT_SCALES = {
        "wallet_age_days": 300.0,
        "inflow_90d": 80000.0,
        "outflow_90d": 70000.0,
        "inflow_volatility": 0.4,
        "avg_balance_90d": 20000.0,
        "savings_buffer_ratio": 0.4,
        "debt_payment_ratio": 0.2,
        "repayment_on_time_ratio": 0.2,
        "employment_tenure_months": 20.0,
        "income_sources_count": 1.5,
    }
    
    def __init__(
        self,
        medians: Optional[dict[str, float]] = None,
        scales: Optional[dict[str, float]] = None
    ):
        """Initialize preprocessor with optional custom statistics."""
        self.feature_order = tuple(self.FEATURE_ORDER)
        self.medians = medians or self.DEFAULT_MEDIANS.copy()
        self.scales = scales or self.DEFAULT_SCALES.copy()
        self._median_array = np.array(
            [self.medians[feat] for feat in self.feature_order],
            dtype=float
        )
        self._scale_array = np.array(
            [self.scales[feat] for feat in self.feature_order],
            dtype=float
        )
    
    def impute_missing(self, features: dict[str, Optional[float]]) -> dict[str, float]:
        """Impute missing values with median."""
        imputed = {}
        for feat in self.feature_order:
            value = features.get(feat)
            if value is None:
                imputed[feat] = self.medians[feat]
            else:
                imputed[feat] = float(value)
        return imputed
    
    def scale_features(self, features: dict[str, float]) -> dict[str, float]:
        """Scale features using standard scaling (mean-centered, unit variance)."""
        scaled = {}
        for feat in self.feature_order:
            value = features[feat]
            median = self.medians[feat]
            scale = self.scales[feat]
            scaled[feat] = (value - median) / scale if scale != 0 else 0.0
        return scaled
    
    def to_array(self, features: dict[str, float]) -> np.ndarray:
        """Convert feature dict to numpy array in correct order."""
        return np.array([features[feat] for feat in self.feature_order], dtype=float)
    
    def preprocess(self, features: dict[str, Optional[float]]) -> np.ndarray:
        """Full preprocessing pipeline: impute -> scale -> to array."""
        values = np.array(
            [
                (features.get(feat) if features.get(feat) is not None else np.nan)
                for feat in self.feature_order
            ],
            dtype=float
        )
        imputed = np.where(np.isnan(values), self._median_array, values)
        scaled = np.where(
            self._scale_array != 0,
            (imputed - self._median_array) / self._scale_array,
            0.0
        )
        return scaled
    
    def get_feature_names(self) -> list[str]:
        """Get ordered list of feature names."""
        return list(self.feature_order)
