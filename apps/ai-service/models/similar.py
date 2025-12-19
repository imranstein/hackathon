"""Similarity search request/response models."""
from typing import Optional
from pydantic import BaseModel, Field


class SimilarCase(BaseModel):
    """A similar historical case."""
    decision_id: str = Field(..., description="Decision ID")
    similarity: float = Field(..., ge=0, le=1, description="Cosine similarity score")
    tier: int = Field(..., ge=1, le=5, description="Tier of the similar case")
    decision: str = Field(..., description="Decision of the similar case")


class SimilarRequest(BaseModel):
    """Request for /similar endpoint."""
    embedding: list[float] = Field(..., description="Query embedding (384 dimensions)")
    top_k: int = Field(3, ge=1, le=10, description="Number of similar cases to return")


class SimilarResponse(BaseModel):
    """Response from /similar endpoint."""
    similar_cases: list[SimilarCase] = Field(..., description="Similar cases ordered by similarity")
