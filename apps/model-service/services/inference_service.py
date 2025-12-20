"""ML Inference service using logistic regression."""
import os
import numpy as np
import joblib
from pathlib import Path
from typing import Optional

from models.feature_snapshot import FeatureSnapshot
from models.infer_response import InferResponse, TopFactor
from services.preprocessing import FeaturePreprocessor


class InferenceService:
    """Performs ML inference for credit risk scoring.
    
    Uses logistic regression for simplicity and interpretability.
    Outputs:
    - risk_score: probability of non-default (higher = better credit)
    - confidence: based on prediction certainty and feature completeness
    - top_factors: feature contributions to the score
    """
    
    MODEL_VERSION = "1.0.0"
    MODEL_PATH = Path(__file__).parent.parent / "model" / "credit_model.joblib"
    
    FEATURE_DESCRIPTIONS = {
        "wallet_age_days": {
            "good": "Long wallet history demonstrates stability",
            "bad": "Short wallet history increases uncertainty"
        },
        "inflow_outflow_ratio": {
            "good": "Positive cash flow indicates healthy management",
            "bad": "High outflow relative to inflow"
        },
        "inflow_volatility": {
            "good": "Steady and predictable income stream",
            "bad": "Volatile or irregular income patterns"
        },
        "avg_balance_90d": {
            "good": "Strong average balance buffer",
            "bad": "Low average balance limits capacity"
        },
        "savings_buffer_ratio": {
            "good": "Healthy savings buffer ratio",
            "bad": "Low savings relative to spending"
        },
        "debt_payment_ratio": {
            "good": "Manageable debt obligations",
            "bad": "High debt burden relative to income"
        },
        "repayment_on_time_ratio": {
            "good": "Excellent repayment history",
            "bad": "History of late repayments"
        },
        "employment_tenure_months": {
            "good": "Stable employment history",
            "bad": "Scanning employment history"
        },
        "income_sources_count": {
            "good": "Diversified income sources",
            "bad": "Reliance on single income source"
        }
    }
    
    def __init__(self, model_path: Optional[Path] = None):
        """Initialize inference service."""
        self.preprocessor = FeaturePreprocessor()
        self.model = None
        self.model_path = model_path or self.MODEL_PATH
        self._load_model()
    
    def _load_model(self):
        """Load trained model from disk."""
        if self.model_path.exists():
            self.model = joblib.load(self.model_path)
        else:
            # If no model exists, use a simple heuristic model
            # This will be replaced when we train the actual model
            self.model = None
    
    def _calculate_heuristic_score(self, features: FeatureSnapshot) -> tuple[float, float]:
        """Calculate risk score using simple heuristics when no ML model available.
        
        Returns (risk_score, confidence).
        """
        score = 0.5  # Start neutral
        
        # Wallet age (older = better)
        if features.wallet_age_days > 365:
            score += 0.1
        elif features.wallet_age_days < 90:
            score -= 0.1
        
        # Inflow/outflow ratio (positive cash flow = better)
        if features.outflow_90d > 0:
            flow_ratio = features.inflow_90d / features.outflow_90d
            if flow_ratio > 1.2:
                score += 0.15
            elif flow_ratio < 0.8:
                score -= 0.15
        
        # Volatility (lower = better)
        if features.inflow_volatility < 0.3:
            score += 0.1
        elif features.inflow_volatility > 0.7:
            score -= 0.1
        
        # Balance buffer
        if features.avg_balance_90d > 20000:
            score += 0.1
        elif features.avg_balance_90d < 5000:
            score -= 0.1
        
        # Optional features boost confidence and score
        optional_count = 0
        if features.savings_buffer_ratio is not None:
            optional_count += 1
            if features.savings_buffer_ratio > 0.5:
                score += 0.05
        
        if features.debt_payment_ratio is not None:
            optional_count += 1
            if features.debt_payment_ratio < 0.4:
                score += 0.05
        
        if features.repayment_on_time_ratio is not None:
            optional_count += 1
            if features.repayment_on_time_ratio > 0.9:
                score += 0.1
            elif features.repayment_on_time_ratio < 0.6:
                score -= 0.1
        
        if features.employment_tenure_months is not None:
            optional_count += 1
            if features.employment_tenure_months > 24:
                score += 0.05
        
        if features.income_sources_count is not None:
            optional_count += 1
            if features.income_sources_count >= 2:
                score += 0.05
        
        # Clamp score to [0, 1]
        score = max(0.0, min(1.0, score))
        
        # Confidence based on prediction certainty and feature completeness
        # Certainty: how far from 0.5
        certainty = abs(score - 0.5) * 2  # 0 at 0.5, 1 at extremes
        # Completeness: fraction of optional features provided
        completeness = optional_count / 5.0
        
        confidence = 0.5 * certainty + 0.5 * completeness
        confidence = max(0.2, min(1.0, confidence))  # Minimum 0.2 confidence
        
        return score, confidence
    
    def _get_description(self, feature: str, contribution: float) -> str:
        """Get human readable description based on feature and contribution sign.
        contribution > 0 means increased risk (Bad).
        contribution < 0 means decreased risk (Good).
        """
        # Normalize feature name (handle suffixes like _scaled if any)
        base_feature = feature
        
        desc_map = self.FEATURE_DESCRIPTIONS.get(base_feature)
        if not desc_map:
            return f"Impact of {feature.replace('_', ' ')}"
            
        if contribution < 0:
            return desc_map["good"]
        else:
            return desc_map["bad"]

    def _extract_top_factors(
        self, 
        features: FeatureSnapshot, 
        score: float,
        n_factors: int = 3
    ) -> list[TopFactor]:
        """Extract top contributing factors to the risk score."""
        factors = []
        
        # Calculate individual feature contributions
        contributions = {}
        
        # Inflow/outflow ratio contribution
        if features.outflow_90d > 0:
            flow_ratio = features.inflow_90d / features.outflow_90d
            contributions["inflow_outflow_ratio"] = (flow_ratio - 1.0) * 0.2
        
        # Wallet age contribution
        age_contrib = (features.wallet_age_days - 365) / 365 * 0.1
        contributions["wallet_age_days"] = age_contrib
        
        # Volatility contribution (negative = lower volatility is good)
        contributions["inflow_volatility"] = -(features.inflow_volatility - 0.5) * 0.2
        
        # Balance contribution
        balance_contrib = (features.avg_balance_90d - 10000) / 50000 * 0.15
        contributions["avg_balance_90d"] = balance_contrib
        
        # Optional features
        if features.repayment_on_time_ratio is not None:
            contributions["repayment_on_time_ratio"] = (features.repayment_on_time_ratio - 0.8) * 0.3
        
        if features.debt_payment_ratio is not None:
            contributions["debt_payment_ratio"] = -(features.debt_payment_ratio - 0.3) * 0.2
        
        if features.savings_buffer_ratio is not None:
            contributions["savings_buffer_ratio"] = (features.savings_buffer_ratio - 0.5) * 0.15
        
        # Sort by absolute contribution and take top N
        sorted_factors = sorted(
            contributions.items(), 
            key=lambda x: abs(x[1]), 
            reverse=True
        )[:n_factors]
        
        for feature, contribution in sorted_factors:
            factors.append(TopFactor(
                feature=feature, 
                contribution=round(contribution, 4),
                description=self._get_description(feature, contribution)
            ))
        
        return factors
    
    def infer(self, features: FeatureSnapshot) -> InferResponse:
        """Run inference on feature snapshot.
        
        Args:
            features: Customer financial features
            
        Returns:
            InferResponse with risk_score, confidence, top_factors, model_version
        """
        if self.model is not None:
            # Use trained ML model
            feature_dict = features.to_feature_vector()
            X = self.preprocessor.preprocess(feature_dict).reshape(1, -1)
            
            # Get probability of default (class 1 in the trained model)
            proba = self.model.predict_proba(X)[0]
            # The model was trained on label_default where 1=default, 0=non-default
            # proba[1] = P(default), so risk_score = 1 - P(default) = P(non-default)
            risk_score = float(1 - proba[1])  # Probability of good outcome (non-default)
            
            # Confidence from prediction certainty
            certainty = abs(risk_score - 0.5) * 2
            confidence = max(0.3, min(1.0, certainty + 0.3))
            
            # Get feature importances from coefficients
            coefs = self.model.coef_[0]
            feature_names = self.preprocessor.get_feature_names()
            
            factor_list = [
                (name, float(coef * X[0, i]))
                for i, (name, coef) in enumerate(zip(feature_names, coefs))
            ]
            factor_list.sort(key=lambda x: abs(x[1]), reverse=True)
            
            top_factors = [
                TopFactor(
                    feature=name, 
                    contribution=round(contrib, 4),
                    description=self._get_description(name, contrib)
                )
                for name, contrib in factor_list[:3]
            ]
        else:
            # Use heuristic model
            risk_score, confidence = self._calculate_heuristic_score(features)
            top_factors = self._extract_top_factors(features, risk_score)
        
        return InferResponse(
            risk_score=round(risk_score, 4),
            confidence=round(confidence, 4),
            top_factors=top_factors,
            model_version=self.MODEL_VERSION
        )
