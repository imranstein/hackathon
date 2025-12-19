"""Explanation service using LLM for RAG-based explanations.

Generates human-readable explanations grounded in policy.
"""
import logging
import os
from pathlib import Path
from typing import Optional

import yaml

from models.explain import ExplainRequest, ExplainResponse, TopFactor

logger = logging.getLogger(__name__)

# LLM configuration
GEMINI_API_KEY = os.getenv("GEMINI_API_KEY")


class ExplanationService:
    """Generate RAG-based explanations using LLM."""
    
    def __init__(self, policy_path: Optional[Path] = None):
        """Initialize explanation service.
        
        Args:
            policy_path: Path to policy YAML file
        """
        self.policy = None
        self.llm_client = None
        
        # Load policy
        if policy_path and policy_path.exists():
            self._load_policy(policy_path)
        else:
            # Try default path
            default_path = Path(__file__).parent.parent.parent.parent / "docs" / "policy-v1.yaml"
            if default_path.exists():
                self._load_policy(default_path)
    
    def _load_policy(self, path: Path):
        """Load policy from YAML file."""
        try:
            with open(path) as f:
                self.policy = yaml.safe_load(f)
            logger.info(f"Policy loaded from {path}")
        except Exception as e:
            logger.error(f"Failed to load policy: {e}")
    
    async def initialize_llm(self):
        """Initialize LLM client."""
        if self.llm_client is not None:
            return
        
        if GEMINI_API_KEY:
            try:
                import google.generativeai as genai
                genai.configure(api_key=GEMINI_API_KEY)
                self.llm_client = genai.GenerativeModel('gemini-pro')
                logger.info("Gemini LLM client initialized")
            except Exception as e:
                logger.error(f"Failed to initialize Gemini: {e}")
        else:
            logger.warning("GEMINI_API_KEY not set, using template-based explanations")
    
    async def explain(self, request: ExplainRequest) -> ExplainResponse:
        """Generate explanation for a decision.
        
        Args:
            request: Explanation request with tier, decision, reasons, factors
            
        Returns:
            ExplainResponse with explanation, checklist, and tips
        """
        # Build context from policy and request
        context = self._build_context(request)
        
        if self.llm_client:
            return await self._generate_llm_explanation(request, context)
        else:
            return self._generate_template_explanation(request)
    
    def _build_context(self, request: ExplainRequest) -> str:
        """Build context string for LLM prompt."""
        context_parts = [
            f"Tier: {request.tier}",
            f"Decision: {request.decision}",
        ]
        
        if request.reasons:
            context_parts.append(f"Reasons: {', '.join(request.reasons)}")
        
        if request.top_factors:
            factors = [f"{f.feature} ({f.contribution:+.2f})" for f in request.top_factors]
            context_parts.append(f"Key factors: {', '.join(factors)}")
        
        if self.policy:
            context_parts.append(f"\nPolicy version: {self.policy.get('version', 'unknown')}")
            
            # Add relevant tier info from policy
            tier_mapping = self.policy.get("tier_mapping", [])
            for tier_info in tier_mapping:
                if tier_info.get("tier") == request.tier:
                    context_parts.append(f"Tier criteria: {tier_info.get('when', 'N/A')}")
                    break
        
        return "\n".join(context_parts)
    
    async def _generate_llm_explanation(
        self, 
        request: ExplainRequest, 
        context: str
    ) -> ExplainResponse:
        """Generate explanation using LLM."""
        prompt = f"""You are a credit decisioning assistant. Generate a clear, helpful explanation 
for a customer about their credit decision. Be professional and empathetic.

Context:
{context}

Guidelines:
1. Explain what the decision means in simple terms
2. Do NOT reveal specific scoring formulas or thresholds
3. For REVIEW decisions, suggest what documents might help
4. Provide general tips for financial health improvement
5. Keep response concise (2-3 sentences for explanation)

Respond in this JSON format:
{{
  "explanation": "...",
  "missing_evidence_checklist": ["...", "..."],
  "safe_improvement_tips": ["...", "..."]
}}
"""
        
        try:
            response = await self.llm_client.generate_content_async(prompt)
            
            # Parse JSON response
            import json
            text = response.text.strip()
            if text.startswith("```"):
                text = text.split("\n", 1)[1].rsplit("```", 1)[0]
            
            data = json.loads(text)
            
            return ExplainResponse(
                explanation=data.get("explanation", ""),
                missing_evidence_checklist=data.get("missing_evidence_checklist", []),
                safe_improvement_tips=data.get("safe_improvement_tips", [])
            )
            
        except Exception as e:
            logger.error(f"LLM generation error: {e}")
            return self._generate_template_explanation(request)
    
    def _generate_template_explanation(self, request: ExplainRequest) -> ExplainResponse:
        """Generate explanation using templates (fallback)."""
        explanations = {
            "APPROVE": (
                f"Your application has been approved for Tier {request.tier} credit. "
                "This decision is based on your positive financial indicators and credit history."
            ),
            "REVIEW": (
                f"Your application requires additional review. "
                "We need to verify some information before making a final decision. "
                "This is a standard part of our process for ensuring accurate assessments."
            ),
            "REJECT": (
                "Unfortunately, we are unable to approve your application at this time. "
                "This decision is based on the current assessment of your financial profile."
            )
        }
        
        checklist = []
        if request.decision == "REVIEW":
            if "LOW_CONFIDENCE" in request.reasons:
                checklist.extend([
                    "Recent bank statements (last 3 months)",
                    "Proof of income or employment",
                ])
            if "BORDERLINE_SCORE" in request.reasons:
                checklist.extend([
                    "Additional transaction history",
                    "Proof of savings or assets",
                ])
        
        tips = [
            "Maintain consistent income sources",
            "Keep your account balance positive",
            "Make payments on time for existing obligations",
        ]
        if request.tier >= 4:
            tips.append("Build a longer financial history with regular transactions")
        
        return ExplainResponse(
            explanation=explanations.get(request.decision, "Decision has been made."),
            missing_evidence_checklist=checklist,
            safe_improvement_tips=tips
        )


# Singleton instance
_service: Optional[ExplanationService] = None


def get_explanation_service() -> ExplanationService:
    """Get singleton explanation service instance."""
    global _service
    if _service is None:
        _service = ExplanationService()
    return _service
