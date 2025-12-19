"""Credit Tier AI - Model Service

FastAPI service for ML inference on customer features.
Endpoints:
- POST /infer: Run risk inference on feature snapshot
- POST /evaluate: Evaluate model on dataset (hackathon use)
"""
import uuid
from datetime import datetime
from typing import Any

from fastapi import FastAPI, HTTPException, Request
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse
from pydantic import ValidationError

from models.feature_snapshot import FeatureSnapshot, PROHIBITED_FEATURES
from models.infer_request import InferRequest
from models.infer_response import InferResponse, EvaluateRequest, EvaluateResponse
from services.inference_service import InferenceService

app = FastAPI(
    title="Credit Tier AI Model Service",
    description="ML inference for credit risk scoring",
    version="1.0.0"
)

# Add CORS middleware to allow dashboard to communicate with this service
app.add_middleware(
    CORSMiddleware,
    allow_origins=["http://localhost:5173", "http://localhost:3000", "http://127.0.0.1:5173", "http://localhost:8009"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# Initialize inference service
inference_service = InferenceService()


@app.exception_handler(ValidationError)
async def validation_exception_handler(request: Request, exc: ValidationError):
    """Handle Pydantic validation errors with detailed messages."""
    trace_id = str(uuid.uuid4())
    errors = exc.errors()
    
    # Format error message
    messages = []
    for error in errors:
        field = ".".join(str(loc) for loc in error["loc"])
        msg = error["msg"]
        messages.append(f"Field '{field}': {msg}")
    
    return JSONResponse(
        status_code=400,
        content={
            "trace_id": trace_id,
            "error": "VALIDATION_ERROR",
            "message": "; ".join(messages)
        }
    )


@app.post("/infer", response_model=InferResponse)
async def infer(request: Request):
    """Run risk inference on a feature snapshot.
    
    Validates features, checks for prohibited fields (guardrails),
    and returns risk score, confidence, and top contributing factors.
    """
    trace_id = str(uuid.uuid4())
    
    try:
        # Parse raw JSON to check for prohibited features
        body = await request.json()
    except Exception:
        raise HTTPException(
            status_code=400,
            detail={
                "trace_id": trace_id,
                "error": "PARSE_ERROR",
                "message": "Invalid JSON in request body"
            }
        )
    
    # Check for prohibited features in the raw request
    features_raw = body.get("features", {})
    prohibited_found = set(features_raw.keys()) & PROHIBITED_FEATURES
    
    if prohibited_found:
        raise HTTPException(
            status_code=400,
            detail={
                "trace_id": trace_id,
                "error": "GUARDRAIL_VIOLATION",
                "message": f"Prohibited features cannot be used for scoring: {sorted(prohibited_found)}"
            }
        )
    
    # Validate with Pydantic
    try:
        infer_request = InferRequest(**body)
    except ValidationError as e:
        errors = e.errors()
        messages = []
        for error in errors:
            field = ".".join(str(loc) for loc in error["loc"])
            msg = error["msg"]
            messages.append(f"Field '{field}': {msg}")
        
        raise HTTPException(
            status_code=400,
            detail={
                "trace_id": trace_id,
                "error": "VALIDATION_ERROR",
                "message": "; ".join(messages)
            }
        )
    
    # Run inference
    response = inference_service.infer(infer_request.features)
    return response


@app.post("/evaluate", response_model=EvaluateResponse)
async def evaluate(request: EvaluateRequest):
    """Evaluate model on a dataset.
    
    For hackathon/development use only.
    """
    import pandas as pd
    from sklearn.metrics import f1_score, precision_score, recall_score, confusion_matrix
    from pathlib import Path
    
    trace_id = str(uuid.uuid4())
    
    dataset_path = Path(request.dataset_path)
    if not dataset_path.exists():
        raise HTTPException(
            status_code=400,
            detail={
                "trace_id": trace_id,
                "error": "FILE_NOT_FOUND",
                "message": f"Dataset not found: {request.dataset_path}"
            }
        )
    
    try:
        df = pd.read_csv(dataset_path)
    except Exception as e:
        raise HTTPException(
            status_code=400,
            detail={
                "trace_id": trace_id,
                "error": "PARSE_ERROR",
                "message": f"Failed to parse dataset: {str(e)}"
            }
        )
    
    # Run inference on each row
    y_true = df["label_default"].tolist()
    y_pred = []
    
    for _, row in df.iterrows():
        features = FeatureSnapshot(
            wallet_age_days=int(row["wallet_age_days"]),
            inflow_90d=float(row["inflow_90d"]),
            outflow_90d=float(row["outflow_90d"]),
            inflow_volatility=float(row["inflow_volatility"]),
            avg_balance_90d=float(row["avg_balance_90d"]),
            savings_buffer_ratio=row.get("savings_buffer_ratio"),
            debt_payment_ratio=row.get("debt_payment_ratio"),
            repayment_on_time_ratio=row.get("repayment_on_time_ratio"),
            employment_tenure_months=row.get("employment_tenure_months"),
            income_sources_count=row.get("income_sources_count"),
        )
        result = inference_service.infer(features)
        # Predict default if risk_score < 0.5
        y_pred.append(0 if result.risk_score >= 0.5 else 1)
    
    # Calculate metrics
    # Note: label_default=1 means default, we predict non-default
    f1 = f1_score(y_true, y_pred)
    precision = precision_score(y_true, y_pred)
    recall = recall_score(y_true, y_pred)
    cm = confusion_matrix(y_true, y_pred).tolist()
    
    return EvaluateResponse(
        f1=round(f1, 4),
        precision=round(precision, 4),
        recall=round(recall, 4),
        confusion_matrix=cm
    )


@app.get("/health")
async def health():
    """Health check endpoint."""
    return {"status": "healthy", "service": "model-service"}


@app.get("/meta")
async def meta():
    """Service metadata."""
    return {
        "service": "model-service",
        "version": "1.0.0",
        "model_version": inference_service.MODEL_VERSION,
    }
