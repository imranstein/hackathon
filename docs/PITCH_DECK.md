# Credit Tier AI Platform
## Startup Pitch Deck

---

## 🎯 The Problem

**Financial inclusion remains Africa's biggest challenge.**

- **70%** of Africans are unbanked or underbanked
- Traditional credit scoring fails for **informal economy workers**
- Banks reject applications due to **lack of credit history**
- Manual underwriting is **slow, expensive, and inconsistent**

---

## 💡 Our Solution

**Credit Tier AI** — An intelligent credit decisioning platform that uses alternative data and AI to make fair, explainable credit decisions in seconds.

### How It Works:
```
Customer Data → AI Analysis → Risk Score → Tier Assignment → Credit Decision
    (wallet, mobile money,      (ML Model)     (1-5)         (Approve/Review/Reject)
     transaction history)
```

---

## ✨ Key Features

| Feature | Description |
|---------|-------------|
| **🤖 AI-Powered Scoring** | ML models analyze wallet age, transaction patterns, and behavioral data |
| **🛡️ Ethical Guardrails** | Built-in protections against bias (no gender, religion, ethnicity) |
| **📊 Explainable Decisions** | RAG-based explanations for every credit decision |
| **⚡ Real-Time Processing** | Credit decisions in under 3 seconds |
| **🔄 Agent Workflow** | Human-in-the-loop review for edge cases |

---

## 🏗️ Technical Architecture

```
┌─────────────────┐     ┌─────────────────┐     ┌─────────────────┐
│   Dashboard     │────▶│ Decisioning API │────▶│  PostgreSQL     │
│   (React)       │     │  (Spring Boot)  │     │  (pgvector)     │
└─────────────────┘     └────────┬────────┘     └─────────────────┘
                                 │
                    ┌────────────┴────────────┐
                    ▼                         ▼
           ┌─────────────────┐       ┌─────────────────┐
           │  Model Service  │       │   AI Service    │
           │   (FastAPI)     │       │   (FastAPI)     │
           │   ML Scoring    │       │  RAG/Embeddings │
           └─────────────────┘       └─────────────────┘
```

---

## 📈 Credit Tier System

| Tier | Risk Score | Decision | Credit Limit |
|------|-----------|----------|--------------|
| **Tier 1** | 85-100% | ✅ Approve | Up to 50,000 ETB |
| **Tier 2** | 70-84% | ✅ Approve | Up to 25,000 ETB |
| **Tier 3** | 55-69% | 🔄 Review | Up to 12,000 ETB |
| **Tier 4** | 40-54% | 🔄 Review | Up to 5,000 ETB |
| **Tier 5** | 0-39% | ❌ Reject | 0 ETB |

---

## 🔒 Trust & Safety

### Prohibited Features (Guardrails)
- ❌ Gender
- ❌ Religion  
- ❌ Ethnicity
- ❌ Political Affiliation

### Explainability
Every decision includes:
- Top contributing factors
- Similar historical cases
- Policy rule mappings
- Human-readable explanations

---

## 📊 Features We Analyze

**Core Features (Required):**
- Wallet age (days)
- Inflow/Outflow (90 days)
- Transaction volatility
- Average balance

**Enhanced Features (Optional):**
- Savings buffer ratio
- Debt payment ratio
- Repayment history
- Employment tenure
- Income sources count

---

## 🚀 Demo Walkthrough

1. **Open Dashboard** → http://localhost:5173
2. **Enter Customer Data** → Financial indicators
3. **Run Assessment** → AI processes in real-time
4. **View Decision** → Tier, limit, confidence score
5. **See Explanation** → Why this decision was made

---

## 💰 Business Model

| Revenue Stream | Description |
|---------------|-------------|
| **API Calls** | Pay-per-decision pricing |
| **SaaS Platform** | Monthly subscription for dashboard |
| **Enterprise** | Custom deployment & integration |
| **Model Training** | Custom models for specific markets |

---

## 🎯 Target Market

### Primary: Ethiopian Financial Services
- Mobile money providers (Telebirr, M-PESA)
- Microfinance institutions
- Digital lenders
- SACCO cooperatives

### Expansion: East Africa
- Kenya, Uganda, Tanzania, Rwanda

---

## 📌 Competitive Advantage

| Us | Traditional Scoring |
|----|---------------------|
| Alternative data | Bank statements only |
| 3-second decisions | Days/weeks |
| Explainable AI | Black box |
| Ethical by design | Bias-prone |
| API-first | Legacy systems |

---

## 🏆 Team

Building **Credit Tier AI** at the Kifiya Financial Technologies Hackathon.

---

## 📞 Call to Action

**"Let's bank the unbanked — intelligently."**

🌐 Demo: http://localhost:5173  
📧 Contact: team@creditai.et

---

*Built with ❤️ using FastAPI, Spring Boot, React, and PostgreSQL*
