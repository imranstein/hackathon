# Credit Tier AI Platform

**AI-Powered Credit Decisioning for Financial Inclusion**

[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2-brightgreen)](https://spring.io/projects/spring-boot)
[![FastAPI](https://img.shields.io/badge/FastAPI-0.109.0-009688)](https://fastapi.tiangolo.com/)
[![React](https://img.shields.io/badge/React-19-61DAFB)](https://react.dev/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16%20pgvector-336791)](https://www.postgresql.org/)

---

## 🎯 Overview

Credit Tier AI is an intelligent credit decisioning platform that uses alternative data and AI to make fair, explainable credit decisions in seconds. Built for financial inclusion, it enables banks and fintech companies to serve the unbanked and underbanked populations.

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
| **🔮 Credit Simulator** | Interactive "What-If" analysis tool for applicants |

---

## 🏗️ Architecture

```
┌─────────────────┐     ┌─────────────────┐     ┌─────────────────┐
│   Dashboard     │────▶│ Decisioning API │────▶│  PostgreSQL     │
│   (React)       │     │  (Spring Boot)  │     │  (pgvector)     │
│   Port: 5173    │     │   Port: 8080    │     │   Port: 5433    │
└─────────────────┘     └────────┬────────┘     └─────────────────┘
                                 │
                    ┌────────────┴────────────┐
                    ▼                         ▼
           ┌─────────────────┐       ┌─────────────────┐
           │  Model Service  │       │   AI Service    │
           │   (FastAPI)     │       │   (FastAPI)     │
           │   Port: 8009    │       │   Port: 8010    │
           └─────────────────┘       └─────────────────┘
```

### Services

| Service | Technology | Purpose |
|---------|------------|---------|
| **dashboard** | React 19 + Vite 7 | Modern UI for credit assessments |
| **decisioning-api** | Spring Boot 3.2 | Core API gateway with policy engine |
| **model-service** | FastAPI + scikit-learn | ML inference and risk scoring |
| **ai-service** | FastAPI + Sentence-Transformers | Embeddings and RAG explanations |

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

## 🚀 Quick Start

### Prerequisites

- **Java**: 17+
- **Python**: 3.10+
- **Node.js**: 18+
- **Docker & Docker Compose**

### 0. Automated Setup (Recommended)

```bash
bash e2e_setup.sh
```

### 1. Manual Setup: Start the Database

```bash
cd infra
docker compose up -d postgres
```

### 2. Start the Model Service

```bash
cd apps/model-service
python -m venv venv
source venv/bin/activate  # On Windows: venv\Scripts\activate
pip install -r requirements.txt
uvicorn main:app --host 0.0.0.0 --port 8009 --reload
```

### 3. Start the AI Service

```bash
cd apps/ai-service
python -m venv venv
source venv/bin/activate
pip install -r requirements.txt
uvicorn main:app --host 0.0.0.0 --port 8010 --reload
```

### 4. Start the Decisioning API

```bash
cd apps/decisioning-api
./mvnw spring-boot:run
# Or on Windows: mvnw.cmd spring-boot:run
```

### 5. Start the Dashboard

```bash
cd apps/dashboard
npm install
npm run dev
```

### 6. Access the Application

- **Dashboard**: http://localhost:5173
- **Decisioning API**: http://localhost:8080
- **Model Service**: http://localhost:8009/docs
- **AI Service**: http://localhost:8010/docs

---

## 📡 API Endpoints

### Decisioning API (Spring Boot)

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/score` | POST | Submit features for scoring |
| `/decisions` | GET | List historical decisions |
| `/review/queue` | GET | Pending manual reviews |
| `/agent/actions` | POST | Agent override action |
| `/outcomes` | POST | Record loan outcome |
| `/meta` | GET | Service metadata |

### Model Service (FastAPI)

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/infer` | POST | ML inference on features |
| `/evaluate` | POST | Batch model evaluation |
| `/health` | GET | Health check |

### AI Service (FastAPI)

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/embed` | POST | Generate embeddings |
| `/similar` | POST | Find similar cases |
| `/explain` | POST | RAG explanation |

---

## 📊 Features Analyzed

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

## 🛡️ Trust & Safety

### Prohibited Features (Guardrails)
The following features are explicitly blocked to prevent bias:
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

## 📁 Project Structure

```
hackathon/
├── apps/
│   ├── dashboard/          # React frontend
│   ├── decisioning-api/    # Spring Boot API
│   ├── model-service/      # FastAPI ML service
│   └── ai-service/         # FastAPI RAG service
├── data/
│   ├── sample_requests/    # Example API requests
│   └── synthetic/          # Training data
├── docs/
│   ├── policy-v1.yaml      # Policy rules
│   ├── reason-catalog-v1.yaml  # Reason codes
│   ├── PITCH_DECK.md       # Startup pitch
│   └── TECHNICAL_DEEP_DIVE.md  # Technical docs
└── infra/
    ├── docker-compose.yml  # Container orchestration
    └── postgres/           # Database schema
```

---

## 🧪 Testing

### Run Model Service Tests

```bash
cd apps/model-service
pytest -v
```

### Run Decisioning API Tests

```bash
cd apps/decisioning-api
./mvnw test
```

---

## 🐳 Docker Deployment

```bash
cd infra
docker compose up -d
```

---

## 📚 Documentation

- [Pitch Deck](docs/PITCH_DECK.md) - Startup pitch presentation
- [Technical Deep Dive](docs/TECHNICAL_DEEP_DIVE.md) - Architecture details
- [Architecture Overview](docs/architecture.md) - System design
- [Demo Script](docs/demo-script.md) - Walkthrough guide
- [Runbook](docs/runbook.md) - Operational procedures

---

## 🤝 Contributing

1. Fork the repository
2. Create your feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add some amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

---

## 📄 License

This project was built at the **Kifiya Financial Technologies Hackathon 2024**.

---

## 📞 Contact

**"Let's bank the unbanked — intelligently."**

📧 Contact: team@creditai.et

---

*Built with ❤️ using FastAPI, Spring Boot, React, and PostgreSQL*
