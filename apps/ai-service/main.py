"""Credit Tier AI - AI Service

FastAPI service for embeddings, similarity search, and RAG explanations.
Endpoints:
- POST /embed: Create embedding for text
- POST /similar: Find similar historical cases
- POST /explain: Generate RAG-based explanation
"""
import uuid
from contextlib import asynccontextmanager

from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware

from models.embed import EmbedRequest, EmbedResponse
from models.similar import SimilarRequest, SimilarResponse
from models.explain import ExplainRequest, ExplainResponse
from services.embedding_service import get_embedding_service
from services.similarity_service import get_similarity_service
from services.explanation_service import get_explanation_service


@asynccontextmanager
async def lifespan(app: FastAPI):
    """Application lifespan handler."""
    # Startup
    similarity_service = get_similarity_service()
    await similarity_service.initialize()
    
    explanation_service = get_explanation_service()
    await explanation_service.initialize_llm()
    
    yield
    
    # Shutdown
    await similarity_service.close()


app = FastAPI(
    title="Credit Tier AI - AI Service",
    description="Embeddings, similarity search, and RAG explanations",
    version="1.0.0",
    lifespan=lifespan
)

# Add CORS middleware to allow dashboard to communicate with this service
app.add_middleware(
    CORSMiddleware,
    allow_origins=["http://localhost:5173", "http://localhost:3000", "http://127.0.0.1:5173"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)


@app.post("/embed", response_model=EmbedResponse)
async def embed(request: EmbedRequest):
    """Create embedding for text.
    
    Property 10: Returns exactly 384 floating-point values.
    """
    trace_id = str(uuid.uuid4())
    
    try:
        embedding_service = get_embedding_service()
        embedding = embedding_service.embed(request.text)
        
        # Validate dimensionality (Property 10)
        if len(embedding) != 384:
            raise HTTPException(
                status_code=500,
                detail={
                    "trace_id": trace_id,
                    "error": "EMBEDDING_ERROR",
                    "message": f"Expected 384 dimensions, got {len(embedding)}"
                }
            )
        
        return EmbedResponse(
            embedding=embedding,
            dimensions=len(embedding)
        )
        
    except Exception as e:
        if isinstance(e, HTTPException):
            raise
        raise HTTPException(
            status_code=500,
            detail={
                "trace_id": trace_id,
                "error": "EMBEDDING_ERROR",
                "message": str(e)
            }
        )


@app.post("/similar", response_model=SimilarResponse)
async def similar(request: SimilarRequest):
    """Find similar historical cases.
    
    Property 11: Results ordered by similarity descending, count <= top_k.
    """
    trace_id = str(uuid.uuid4())
    
    # Validate embedding dimensions
    if len(request.embedding) != 384:
        raise HTTPException(
            status_code=400,
            detail={
                "trace_id": trace_id,
                "error": "VALIDATION_ERROR",
                "message": f"Embedding must have 384 dimensions, got {len(request.embedding)}"
            }
        )
    
    try:
        similarity_service = get_similarity_service()
        similar_cases = await similarity_service.find_similar(
            request.embedding, 
            request.top_k
        )
        
        return SimilarResponse(similar_cases=similar_cases)
        
    except Exception as e:
        raise HTTPException(
            status_code=500,
            detail={
                "trace_id": trace_id,
                "error": "SIMILARITY_ERROR",
                "message": str(e)
            }
        )


@app.post("/explain", response_model=ExplainResponse)
async def explain(request: ExplainRequest):
    """Generate RAG-based explanation for a decision."""
    trace_id = str(uuid.uuid4())
    
    try:
        explanation_service = get_explanation_service()
        response = await explanation_service.explain(request)
        return response
        
    except Exception as e:
        raise HTTPException(
            status_code=500,
            detail={
                "trace_id": trace_id,
                "error": "EXPLANATION_ERROR",
                "message": str(e)
            }
        )


@app.get("/health")
async def health():
    """Health check endpoint."""
    return {"status": "healthy", "service": "ai-service"}


@app.get("/meta")
async def meta():
    """Service metadata."""
    embedding_service = get_embedding_service()
    return {
        "service": "ai-service",
        "version": "1.0.0",
        "embedding_model": "all-MiniLM-L6-v2",
        "embedding_dimensions": embedding_service.get_dimensions(),
    }
