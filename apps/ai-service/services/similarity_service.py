"""Similarity search service using pgvector.

Property 11: Similarity Search Ordering
Results are ordered by similarity score descending, count <= top_k.
"""
import logging
import os
from typing import Optional

from models.similar import SimilarCase

logger = logging.getLogger(__name__)

# Database configuration from environment
DATABASE_URL = os.getenv(
    "DATABASE_URL", 
    "postgresql://credit:credit@localhost:5432/credit_tier_ai"
)


class SimilarityService:
    """Find similar historical cases using pgvector cosine similarity."""
    
    def __init__(self, db_pool=None):
        """Initialize similarity service.
        
        Args:
            db_pool: Optional asyncpg connection pool
        """
        self.db_pool = db_pool
        self._initialized = False
    
    async def initialize(self):
        """Initialize database connection pool."""
        if self._initialized:
            return
        
        if self.db_pool is None:
            try:
                import asyncpg
                from pgvector.asyncpg import register_vector
                
                self.db_pool = await asyncpg.create_pool(
                    DATABASE_URL,
                    min_size=2,
                    max_size=10
                )
                
                # Register vector type
                async with self.db_pool.acquire() as conn:
                    await register_vector(conn)
                
                logger.info("Database pool initialized")
                self._initialized = True
            except Exception as e:
                logger.error(f"Failed to initialize database pool: {e}")
                self._initialized = False
    
    async def find_similar(
        self, 
        embedding: list[float], 
        top_k: int = 3
    ) -> list[SimilarCase]:
        """Find similar cases using cosine similarity.
        
        Property 11: Similarity Search Ordering
        Results ordered by similarity descending, count <= top_k.
        
        Args:
            embedding: Query embedding (384 dimensions)
            top_k: Maximum number of results
            
        Returns:
            List of similar cases ordered by similarity
        """
        if not self._initialized or self.db_pool is None:
            logger.warning("Database not initialized, returning empty results")
            return []
        
        try:
            query = """
                SELECT 
                    ce.decision_id::text,
                    d.tier,
                    d.decision,
                    1 - (ce.embedding <=> $1::vector) as similarity
                FROM case_embeddings ce
                JOIN decisions d ON ce.decision_id = d.decision_id
                ORDER BY ce.embedding <=> $1::vector
                LIMIT $2
            """
            
            async with self.db_pool.acquire() as conn:
                rows = await conn.fetch(query, embedding, top_k)
            
            similar_cases = []
            for row in rows:
                similar_cases.append(SimilarCase(
                    decision_id=row["decision_id"],
                    tier=row["tier"],
                    decision=row["decision"],
                    similarity=round(float(row["similarity"]), 4)
                ))
            
            return similar_cases
            
        except Exception as e:
            logger.error(f"Similarity search error: {e}")
            return []
    
    async def close(self):
        """Close database connection pool."""
        if self.db_pool:
            await self.db_pool.close()
            self._initialized = False


# Singleton instance
_service: Optional[SimilarityService] = None


def get_similarity_service() -> SimilarityService:
    """Get singleton similarity service instance."""
    global _service
    if _service is None:
        _service = SimilarityService()
    return _service
