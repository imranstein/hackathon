"""Inference response models."""
from pydantic import BaseModel, Field


class TopFactor(BaseModel):
    """A contributing factor to the risk score."""
    feature: str = Field(..., description="Feature name")
    contribution: float = Field(..., description="Contribution to score (positive = increases risk)")
    description: str | None = Field(None, description="Human readable explanation")


class InferResponse(BaseModel):
    """Response from /infer endpoint."""
    risk_score: float = Field(..., ge=0.0, le=1.0, description="Risk score (0=high risk, 1=low risk)")
    confidence: float = Field(..., ge=0.0, le=1.0, description="Model confidence in prediction")
    top_factors: list[TopFactor] = Field(..., description="Top contributing factors")
    model_version: str = Field(..., description="Version of the model used")


class EvaluateRequest(BaseModel):
    """Request for model evaluation."""
    dataset_path: str = Field(..., description="Path to evaluation dataset")


class EvaluateResponse(BaseModel):
    """Response from model evaluation."""
    f1: float = Field(..., ge=0.0, le=1.0)
    precision: float = Field(..., ge=0.0, le=1.0)
    recall: float = Field(..., ge=0.0, le=1.0)
    confusion_matrix: list[list[int]] = Field(...)
