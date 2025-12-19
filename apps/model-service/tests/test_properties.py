"""Property-based tests for Model Service.

Uses Hypothesis for property-based testing as specified in the design doc.
"""
import sys
from pathlib import Path

# Add parent to path for imports
sys.path.insert(0, str(Path(__file__).parent.parent))

import pytest
from hypothesis import given, strategies as st, settings, assume
from httpx import AsyncClient, ASGITransport

from main import app
from models.feature_snapshot import FeatureSnapshot, PROHIBITED_FEATURES
from services.inference_service import InferenceService


# Custom strategies for generating valid feature values
feature_snapshot_strategy = st.fixed_dictionaries({
    "wallet_age_days": st.integers(min_value=0, max_value=3650),
    "inflow_90d": st.floats(min_value=0, max_value=1000000, allow_nan=False, allow_infinity=False),
    "outflow_90d": st.floats(min_value=0, max_value=1000000, allow_nan=False, allow_infinity=False),
    "inflow_volatility": st.floats(min_value=0, max_value=10, allow_nan=False, allow_infinity=False),
    "avg_balance_90d": st.floats(min_value=-100000, max_value=1000000, allow_nan=False, allow_infinity=False),
    "savings_buffer_ratio": st.one_of(st.none(), st.floats(min_value=0, max_value=5, allow_nan=False, allow_infinity=False)),
    "debt_payment_ratio": st.one_of(st.none(), st.floats(min_value=0, max_value=1, allow_nan=False, allow_infinity=False)),
    "repayment_on_time_ratio": st.one_of(st.none(), st.floats(min_value=0, max_value=1, allow_nan=False, allow_infinity=False)),
    "employment_tenure_months": st.one_of(st.none(), st.integers(min_value=0, max_value=600)),
    "income_sources_count": st.one_of(st.none(), st.integers(min_value=0, max_value=20)),
    "region_code": st.one_of(st.none(), st.text(min_size=1, max_size=10, alphabet="ABCDEFGHIJ")),
})


class TestInferenceOutputBounds:
    """
    **Feature: credit-tier-ai-platform, Property 1: Inference Output Bounds**
    
    For any valid FeatureSnapshot, the Model_Service SHALL return 
    a risk_score in [0.0, 1.0] and confidence in [0.0, 1.0].
    
    **Validates: Requirements 1.1, 1.2**
    """
    
    @given(features=feature_snapshot_strategy)
    @settings(max_examples=100)
    def test_risk_score_bounds(self, features):
        """Property 1.1: risk_score must be in [0.0, 1.0]."""
        service = InferenceService()
        feature_snapshot = FeatureSnapshot(**features)
        
        result = service.infer(feature_snapshot)
        
        assert 0.0 <= result.risk_score <= 1.0, \
            f"risk_score {result.risk_score} is not in [0.0, 1.0]"
    
    @given(features=feature_snapshot_strategy)
    @settings(max_examples=100)
    def test_confidence_bounds(self, features):
        """Property 1.2: confidence must be in [0.0, 1.0]."""
        service = InferenceService()
        feature_snapshot = FeatureSnapshot(**features)
        
        result = service.infer(feature_snapshot)
        
        assert 0.0 <= result.confidence <= 1.0, \
            f"confidence {result.confidence} is not in [0.0, 1.0]"
    
    @given(features=feature_snapshot_strategy)
    @settings(max_examples=100)
    def test_response_contains_required_fields(self, features):
        """Property 1.3: Response must contain all required fields."""
        service = InferenceService()
        feature_snapshot = FeatureSnapshot(**features)
        
        result = service.infer(feature_snapshot)
        
        assert hasattr(result, "risk_score")
        assert hasattr(result, "confidence")
        assert hasattr(result, "top_factors")
        assert hasattr(result, "model_version")
        assert len(result.top_factors) > 0, "Must return at least one top factor"
    
    @given(features=feature_snapshot_strategy)
    @settings(max_examples=100)
    def test_model_version_is_string(self, features):
        """Property 1.4: model_version must be a non-empty string."""
        service = InferenceService()
        feature_snapshot = FeatureSnapshot(**features)
        
        result = service.infer(feature_snapshot)
        
        assert isinstance(result.model_version, str)
        assert len(result.model_version) > 0


class TestGuardrailEnforcement:
    """
    **Feature: credit-tier-ai-platform, Property 12: Guardrail Enforcement**
    
    For any FeatureSnapshot containing prohibited fields (gender, religion, 
    ethnicity, political_affiliation), the Model_Service SHALL reject the 
    request with HTTP 400.
    
    **Validates: Requirements 13.1**
    """
    
    @pytest.mark.asyncio
    @given(
        features=feature_snapshot_strategy,
        prohibited_field=st.sampled_from(list(PROHIBITED_FEATURES)),
        prohibited_value=st.text(min_size=1, max_size=20)
    )
    @settings(max_examples=100)
    async def test_rejects_prohibited_features(self, features, prohibited_field, prohibited_value):
        """Property 12.1: Requests with prohibited features must be rejected."""
        # Add prohibited field to valid features
        features_with_prohibited = dict(features)
        features_with_prohibited[prohibited_field] = prohibited_value
        
        async with AsyncClient(transport=ASGITransport(app=app), base_url="http://test") as client:
            response = await client.post(
                "/infer",
                json={
                    "as_of": "2025-01-01T00:00:00Z",
                    "features": features_with_prohibited
                }
            )
        
        assert response.status_code == 400, \
            f"Expected 400 for prohibited field '{prohibited_field}', got {response.status_code}"
        
        data = response.json()
        assert "GUARDRAIL_VIOLATION" in str(data.get("error", "") or data.get("detail", {}).get("error", ""))
    
    @pytest.mark.asyncio
    async def test_each_prohibited_field_rejected(self):
        """Test that each specific prohibited field is rejected."""
        base_features = {
            "wallet_age_days": 365,
            "inflow_90d": 50000,
            "outflow_90d": 40000,
            "inflow_volatility": 0.3,
            "avg_balance_90d": 10000,
        }
        
        async with AsyncClient(transport=ASGITransport(app=app), base_url="http://test") as client:
            for field in ["gender", "religion", "ethnicity", "political_affiliation"]:
                features = dict(base_features)
                features[field] = "test_value"
                
                response = await client.post(
                    "/infer",
                    json={
                        "as_of": "2025-01-01T00:00:00Z",
                        "features": features
                    }
                )
                
                assert response.status_code == 400, \
                    f"Field '{field}' should be rejected but got status {response.status_code}"


class TestValidRequestsAccepted:
    """Test that valid requests without prohibited features are accepted."""
    
    @pytest.mark.asyncio
    async def test_valid_request_accepted(self):
        """Valid requests should return 200 with proper response."""
        async with AsyncClient(transport=ASGITransport(app=app), base_url="http://test") as client:
            response = await client.post(
                "/infer",
                json={
                    "as_of": "2025-01-01T00:00:00Z",
                    "features": {
                        "wallet_age_days": 365,
                        "inflow_90d": 50000,
                        "outflow_90d": 40000,
                        "inflow_volatility": 0.3,
                        "avg_balance_90d": 10000,
                        "repayment_on_time_ratio": 0.95
                    }
                }
            )
        
        assert response.status_code == 200
        data = response.json()
        assert "risk_score" in data
        assert "confidence" in data
        assert "top_factors" in data
        assert "model_version" in data


class TestNullHandling:
    """
    Test that optional features with null values are handled gracefully.
    
    **Validates: Requirements 1.5**
    """
    
    @pytest.mark.asyncio
    async def test_null_optional_features_accepted(self):
        """Null optional features should not cause errors."""
        async with AsyncClient(transport=ASGITransport(app=app), base_url="http://test") as client:
            response = await client.post(
                "/infer",
                json={
                    "as_of": "2025-01-01T00:00:00Z",
                    "features": {
                        "wallet_age_days": 365,
                        "inflow_90d": 50000,
                        "outflow_90d": 40000,
                        "inflow_volatility": 0.3,
                        "avg_balance_90d": 10000,
                        "savings_buffer_ratio": None,
                        "debt_payment_ratio": None,
                        "repayment_on_time_ratio": None,
                        "employment_tenure_months": None,
                        "income_sources_count": None,
                    }
                }
            )
        
        assert response.status_code == 200
        data = response.json()
        assert 0.0 <= data["risk_score"] <= 1.0
        assert 0.0 <= data["confidence"] <= 1.0


if __name__ == "__main__":
    pytest.main([__file__, "-v"])
