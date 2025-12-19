"""Explanation request/response models."""
from typing import Optional
from pydantic import BaseModel, Field


class TopFactor(BaseModel):
    """A contributing factor."""
    feature: str
    contribution: float


class ExplainRequest(BaseModel):
    """Request for /explain endpoint."""
    tier: int = Field(..., ge=1, le=5, description="Assigned tier")
    decision: str = Field(..., description="Decision (APPROVE, REVIEW, REJECT)")
    reasons: list[str] = Field(default_factory=list, description="Reason codes")
    top_factors: list[TopFactor] = Field(default_factory=list, description="Top contributing factors")
    policy_version: str = Field("1", description="Policy version used")


class ExplainResponse(BaseModel):
    """Response from /explain endpoint."""
    explanation: str = Field(..., description="Human-readable explanation")
    missing_evidence_checklist: list[str] = Field(
        default_factory=list, 
        description="Checklist of missing evidence (for REVIEW decisions)"
    )
    safe_improvement_tips: list[str] = Field(
        default_factory=list,
        description="Tips for improving creditworthiness (without revealing scoring logic)"
    )
