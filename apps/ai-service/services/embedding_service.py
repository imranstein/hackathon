"""Embedding service using sentence-transformers.

Property 10: Embedding Dimensionality
For any text input, returns exactly 384 floating-point values.
"""
import logging
from typing import Optional

logger = logging.getLogger(__name__)

# Lazy loading to avoid slow startup
_model = None
_model_name = "all-MiniLM-L6-v2"
EMBEDDING_DIMENSIONS = 384


def _get_model():
    """Lazy load the sentence transformer model."""
    global _model
    if _model is None:
        try:
            from sentence_transformers import SentenceTransformer
            logger.info(f"Loading embedding model: {_model_name}")
            _model = SentenceTransformer(_model_name)
            logger.info("Embedding model loaded successfully")
        except ImportError:
            logger.warning("sentence-transformers not installed, using mock embeddings")
            _model = "mock"
    return _model


class EmbeddingService:
    """Generate embeddings for text using sentence-transformers.
    
    Uses all-MiniLM-L6-v2 model which produces 384-dimensional vectors.
    """
    
    def __init__(self):
        """Initialize embedding service."""
        self.dimensions = EMBEDDING_DIMENSIONS
    
    def embed(self, text: str) -> list[float]:
        """Generate embedding for text.
        
        Args:
            text: Input text to embed
            
        Returns:
            384-dimensional embedding vector
            
        Property 10: Embedding Dimensionality
        Returns exactly 384 floating-point values for any input.
        """
        model = _get_model()
        
        if model == "mock":
            # Return mock embedding for testing
            import hashlib
            hash_val = int(hashlib.md5(text.encode()).hexdigest(), 16)
            # Generate deterministic pseudo-random values
            embedding = []
            for i in range(self.dimensions):
                val = ((hash_val + i * 17) % 1000) / 1000.0 - 0.5
                embedding.append(val)
            return embedding
        
        # Generate real embedding
        embedding = model.encode(text)
        return embedding.tolist()
    
    def get_dimensions(self) -> int:
        """Get the number of dimensions in embeddings."""
        return self.dimensions


# Singleton instance
_service: Optional[EmbeddingService] = None


def get_embedding_service() -> EmbeddingService:
    """Get singleton embedding service instance."""
    global _service
    if _service is None:
        _service = EmbeddingService()
    return _service
