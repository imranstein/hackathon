"""Inference request model."""
from datetime import datetime
from typing import Any, Optional
from pydantic import BaseModel, Field

from .feature_snapshot import FeatureSnapshot, PROHIBITED_FEATURES


class InferRequest(BaseModel):
    """Request body for /infer endpoint."""
    as_of: datetime = Field(..., description="Point-in-time for scoring")
    features: FeatureSnapshot = Field(..., description="Customer financial features")
    
    
class InferRequestRaw(BaseModel):
    """Raw request that accepts any features for guardrail checking."""
    as_of: datetime = Field(..., description="Point-in-time for scoring")
    features: dict[str, Any] = Field(..., description="Raw feature dictionary")
    
    def has_prohibited_features(self) -> bool:
        """Check if request contains any prohibited features."""
        return bool(set(self.features.keys()) & PROHIBITED_FEATURES)
    
    def get_prohibited_features(self) -> list[str]:
        """Get list of prohibited features present in request."""
        return list(set(self.features.keys()) & PROHIBITED_FEATURES)
