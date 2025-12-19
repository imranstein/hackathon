"""Embedding request/response models."""
from pydantic import BaseModel, Field


class EmbedRequest(BaseModel):
    """Request for /embed endpoint."""
    text: str = Field(..., min_length=1, description="Text to embed")


class EmbedResponse(BaseModel):
    """Response from /embed endpoint."""
    embedding: list[float] = Field(..., description="384-dimensional embedding vector")
    dimensions: int = Field(384, description="Number of dimensions")
