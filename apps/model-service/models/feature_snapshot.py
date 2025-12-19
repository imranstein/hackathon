"""Feature Snapshot model matching OpenAPI spec."""
from typing import Optional
from pydantic import BaseModel, Field, field_validator


# Prohibited features that must be rejected (guardrails)
PROHIBITED_FEATURES = {"gender", "religion", "ethnicity", "political_affiliation"}


class FeatureSnapshot(BaseModel):
    """Customer financial features for credit scoring.
    
    All monetary values are in ETB (Ethiopian Birr).
    """
    # Required features
    wallet_age_days: int = Field(..., ge=0, description="Days since wallet creation")
    inflow_90d: float = Field(..., ge=0, description="Total inflows in last 90 days")
    outflow_90d: float = Field(..., ge=0, description="Total outflows in last 90 days")
    inflow_volatility: float = Field(..., ge=0, le=10, description="Coefficient of variation of inflows")
    avg_balance_90d: float = Field(..., description="Average wallet balance over 90 days")
    
    # Optional features
    savings_buffer_ratio: Optional[float] = Field(None, ge=0, le=5, description="Savings as ratio of monthly expenses")
    debt_payment_ratio: Optional[float] = Field(None, ge=0, le=1, description="Debt payments as ratio of income")
    repayment_on_time_ratio: Optional[float] = Field(None, ge=0, le=1, description="Fraction of repayments made on time")
    employment_tenure_months: Optional[int] = Field(None, ge=0, description="Months at current employment")
    income_sources_count: Optional[int] = Field(None, ge=0, le=20, description="Number of distinct income sources")
    region_code: Optional[str] = Field(None, max_length=10, description="Regional code (optional context)")

    # Optional banking signals (used for policy, not model features)
    bank_account_age_days: Optional[int] = Field(None, ge=0, description="Days since primary bank account opened")
    avg_monthly_savings: Optional[float] = Field(None, ge=0, description="Average monthly savings balance")
    overdraft_events_90d: Optional[int] = Field(None, ge=0, description="Overdraft events in last 90 days")
    cash_withdrawal_ratio: Optional[float] = Field(None, ge=0, le=1, description="Share of withdrawals in cash")
    salary_inflow_ratio: Optional[float] = Field(None, ge=0, le=1, description="Share of inflows from salary")
    mobile_money_active_days_90d: Optional[int] = Field(None, ge=0, le=90, description="Active mobile money days in 90d")
    
    @field_validator("*", mode="before")
    @classmethod
    def check_prohibited_fields(cls, v, info):
        """Validate that no prohibited features are present."""
        if info.field_name in PROHIBITED_FEATURES:
            raise ValueError(f"Prohibited feature '{info.field_name}' cannot be used for scoring")
        return v
    
    def to_feature_vector(self) -> dict[str, float]:
        """Convert to feature dictionary for ML model, handling nulls."""
        return {
            "wallet_age_days": float(self.wallet_age_days),
            "inflow_90d": self.inflow_90d,
            "outflow_90d": self.outflow_90d,
            "inflow_volatility": self.inflow_volatility,
            "avg_balance_90d": self.avg_balance_90d,
            "savings_buffer_ratio": self.savings_buffer_ratio,
            "debt_payment_ratio": self.debt_payment_ratio,
            "repayment_on_time_ratio": self.repayment_on_time_ratio,
            "employment_tenure_months": float(self.employment_tenure_months) if self.employment_tenure_months else None,
            "income_sources_count": float(self.income_sources_count) if self.income_sources_count else None,
        }


class FeatureSnapshotWithProhibited(BaseModel):
    """Extended model that includes prohibited features for guardrail testing."""
    # Include all regular features
    wallet_age_days: Optional[int] = None
    inflow_90d: Optional[float] = None
    outflow_90d: Optional[float] = None
    inflow_volatility: Optional[float] = None
    avg_balance_90d: Optional[float] = None
    savings_buffer_ratio: Optional[float] = None
    debt_payment_ratio: Optional[float] = None
    repayment_on_time_ratio: Optional[float] = None
    employment_tenure_months: Optional[int] = None
    income_sources_count: Optional[int] = None
    region_code: Optional[str] = None
    
    # Prohibited features (should trigger rejection)
    gender: Optional[str] = None
    religion: Optional[str] = None
    ethnicity: Optional[str] = None
    political_affiliation: Optional[str] = None
    
    def has_prohibited_features(self) -> bool:
        """Check if any prohibited features are set."""
        return any([
            self.gender is not None,
            self.religion is not None,
            self.ethnicity is not None,
            self.political_affiliation is not None,
        ])
    
    def get_prohibited_features(self) -> list[str]:
        """Get list of prohibited features that are set."""
        prohibited = []
        if self.gender is not None:
            prohibited.append("gender")
        if self.religion is not None:
            prohibited.append("religion")
        if self.ethnicity is not None:
            prohibited.append("ethnicity")
        if self.political_affiliation is not None:
            prohibited.append("political_affiliation")
        return prohibited
