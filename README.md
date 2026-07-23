# Customer Support Escalation Agent

An autonomous e-commerce customer support agent built with **LangGraph4j 1.8.20**, **Spring AI 2.0**, and **Spring Boot 4.1**. Demonstrates core LangGraph4j concepts: stateful graphs, conditional routing, parallel execution, human-in-the-loop interruption, retry loops, and PostgreSQL checkpointing.

---

## Graph

![Agent Graph](graph.svg)

---

## LangGraph4j Concepts Demonstrated

| Concept | Where |
|---|---|
| `StateGraph` + `AgentState` | `ComplaintState` — shared map flowing through every node |
| Normal edges | `triage → fetch_order`, `triage → fetch_customer`, `draft_resolution → human_approval` |
| Conditional edges | `investigate` → resolvable/unresolvable; `human_approval` → approved/rejected/escalate |
| Parallel execution | `fetch_order` + `fetch_customer` run simultaneously |
| Human-in-the-loop | Graph pauses **before** `human_approval` via `interruptBefore` |
| Retry loop | Rejection loops back to `draft_resolution` (max 3 attempts) |
| PostgreSQL checkpointing | Full state persisted after every node — survives server restarts |

---

## Stack

- Java 25, Spring Boot 4.1, Gradle
- LangGraph4j 1.8.20 (`langgraph4j-core`, `langgraph4j-spring-ai`, `langgraph4j-postgres-saver`)
- Spring AI 2.0 + Anthropic Claude (`claude-sonnet-4-6`)
- PostgreSQL 16 + Flyway migrations

---

## Prerequisites

- Java 21+
- Docker + Docker Compose
- `jq`
- Anthropic API key: `export ANTHROPIC_API_KEY=sk-ant-...`

---

## Quick Start

```bash
# Start PostgreSQL
docker-compose up -d

# Run the app
./gradlew bootRun
```

App starts on `http://localhost:8081`.

---

## REST API

| Method | Path | Description |
|---|---|---|
| `POST` | `/complaints` | Submit a new complaint |
| `GET` | `/complaints/{id}` | Get current status |
| `POST` | `/complaints/{id}/review` | Approve or reject the proposed resolution |

---

## Test Flows

### Flow 1 — Auto-escalation (unresolvable complaint)

The agent investigates and decides it cannot resolve automatically. No human approval needed.

```bash
curl -s -X POST http://localhost:8081/complaints \
  -H "Content-Type: application/json" \
  -d '{
    "customerEmail": "angry.customer@example.com",
    "complaintText": "My PlayStation 5 (ORD-004) never arrived and UPS tracking shows it as lost. I have been waiting over a month. I want a full refund immediately."
  }' | jq '{status, complaintType, urgency, escalated}'
```

**Expected:** `status: ESCALATED` — customer has 5 previous complaints, order is LOST. Agent escalates with a detailed summary for a human agent.

---

### Flow 2 — Happy path (approve first draft)

The agent resolves the complaint automatically and drafts a response. You approve it.

```bash
# Step 1: Submit
COMPLAINT_ID=$(curl -s -X POST http://localhost:8081/complaints \
  -H "Content-Type: application/json" \
  -d '{
    "customerEmail": "jane.smith@example.com",
    "complaintText": "I received my Zara Summer Dress order ORD-005 last week but one of the dresses has a tear in it. I would like a refund please."
  }' | jq -r '.complaintId')

echo "Complaint ID: $COMPLAINT_ID"

# Step 2: Check status — should be PENDING_REVIEW
curl -s http://localhost:8081/complaints/$COMPLAINT_ID | jq '{status, urgency, proposedResolution}'

# Step 3: Approve
curl -s -X POST http://localhost:8081/complaints/$COMPLAINT_ID/review \
  -H "Content-Type: application/json" \
  -d '{"approved": true, "feedback": null}' \
  | jq '{status, resolutionAttempts, finalResponse}'
```

**Expected:** `PENDING_REVIEW` → approve → `RESOLVED` with `resolutionAttempts: 1`.

---

### Flow 3 — Rejection loop (reject then approve)

Reject the first draft with feedback. The agent rewrites the response incorporating your feedback. Approve the revised draft.

```bash
# Step 1: Submit
COMPLAINT_ID=$(curl -s -X POST http://localhost:8081/complaints \
  -H "Content-Type: application/json" \
  -d '{
    "customerEmail": "loyal.shopper@example.com",
    "complaintText": "I received order ORD-009 (Dyson V15 Vacuum) but it is missing the main brush attachment. The box was sealed but the accessory was not inside. Can you send the missing part?"
  }' | jq -r '.complaintId')

echo "Complaint ID: $COMPLAINT_ID"

# Step 2: Check status
curl -s http://localhost:8081/complaints/$COMPLAINT_ID | jq '{status, proposedResolution}'

# Step 3: Reject with feedback
curl -s -X POST http://localhost:8081/complaints/$COMPLAINT_ID/review \
  -H "Content-Type: application/json" \
  -d '{
    "approved": false,
    "feedback": "Do not offer a replacement brush. We should send the missing attachment directly from our warehouse within 24 hours."
  }' | jq '{status, resolutionAttempts, proposedResolution}'

# Step 4: Approve the revised draft
curl -s -X POST http://localhost:8081/complaints/$COMPLAINT_ID/review \
  -H "Content-Type: application/json" \
  -d '{"approved": true, "feedback": null}' \
  | jq '{status, resolutionAttempts, finalResponse}'
```

**Expected:** `PENDING_REVIEW` (attempt 1) → reject → `PENDING_REVIEW` (attempt 2, revised) → approve → `RESOLVED`.

---

### Flow 4 — Checkpoint recovery (resume after restart)

Demonstrates PostgreSQL checkpointing — the graph state survives a server restart.

```bash
# Step 1: Submit complaint
COMPLAINT_ID=$(curl -s -X POST http://localhost:8081/complaints \
  -H "Content-Type: application/json" \
  -d '{
    "customerEmail": "john.doe@example.com",
    "complaintText": "My Apple AirPods Pro order ORD-003 was placed 5 days ago and is still showing as PROCESSING with no tracking number. I need these for a trip tomorrow."
  }' | jq -r '.complaintId')

echo "Complaint ID: $COMPLAINT_ID"

# Step 2: Verify PENDING_REVIEW
curl -s http://localhost:8081/complaints/$COMPLAINT_ID | jq .status

# Step 3: RESTART THE SERVER (Ctrl+C then ./gradlew bootRun)

# Step 4: State is recovered from PostgreSQL — approve works after restart
curl -s -X POST http://localhost:8081/complaints/$COMPLAINT_ID/review \
  -H "Content-Type: application/json" \
  -d '{"approved": true, "feedback": null}' \
  | jq '{status, finalResponse}'
```

**Expected:** Graph resumes from PostgreSQL checkpoint — no state lost across restarts.

---

### Flow 5 — Max retries escalation

Reject the draft 3 times — the graph auto-escalates after the third rejection.

```bash
COMPLAINT_ID=$(curl -s -X POST http://localhost:8081/complaints \
  -H "Content-Type: application/json" \
  -d '{
    "customerEmail": "jane.smith@example.com",
    "complaintText": "I received my yoga mat from order ORD-014 but it smells terrible and is unusable. I want a full refund."
  }' | jq -r '.complaintId')

echo "Complaint ID: $COMPLAINT_ID"

# Reject 3 times
for i in 1 2 3; do
  echo "--- Rejection $i ---"
  curl -s -X POST http://localhost:8081/complaints/$COMPLAINT_ID/review \
    -H "Content-Type: application/json" \
    -d "{\"approved\": false, \"feedback\": \"Attempt $i: rewrite needed\"}" \
    | jq '{status, resolutionAttempts, escalated}'
done
```

**Expected:** After the 3rd rejection `resolutionAttempts: 3`, the graph routes to `escalate` → `status: ESCALATED`.

---

## Mock Data

### Customers

| Email | Tier | Orders | Complaints | Notes |
|---|---|---|---|---|
| `john.doe@example.com` | GOLD | 47 | 1 | Reliable, high-value customer |
| `jane.smith@example.com` | SILVER | 12 | 0 | Clean history |
| `sarah.jones@example.com` | PLATINUM | 89 | 0 | Top-tier customer |
| `loyal.shopper@example.com` | GOLD | 61 | 2 | Long-term customer |
| `angry.customer@example.com` | BRONZE | 3 | 5 | High-risk, many complaints |
| `new.buyer@example.com` | BRONZE | 1 | 0 | First-time buyer |
| `fraud.suspect@example.com` | BRONZE | 2 | 8 | Blacklisted |

### Orders

| Order ID | Customer | Status | Items | Amount |
|---|---|---|---|---|
| `ORD-001` | john.doe | DELIVERED | Nike Air Max x1, Adidas Socks x3 | €129.99 |
| `ORD-002` | jane.smith | IN_TRANSIT | Samsung Galaxy Buds x1 | €89.99 |
| `ORD-003` | john.doe | PROCESSING | Apple AirPods Pro x1 | €249.99 |
| `ORD-004` | angry.customer | LOST | PlayStation 5 x1 | €549.99 |
| `ORD-005` | jane.smith | DELIVERED | Zara Summer Dress x2 | €79.98 |
| `ORD-006` | sarah.jones | DELIVERED | MacBook Pro M4 x1 | €2499.00 |
| `ORD-007` | sarah.jones | RETURNED | iPhone 16 Case x2 | €39.98 |
| `ORD-008` | angry.customer | DELAYED | LEGO Technic Set x1 | €199.99 |
| `ORD-009` | loyal.shopper | DELIVERED | Dyson V15 Vacuum x1 | €649.99 |
| `ORD-010` | new.buyer | PROCESSING | Kindle Paperwhite x1 | €149.99 |
| `ORD-011` | loyal.shopper | IN_TRANSIT | Nespresso Vertuo x1, Pods x3 | €189.97 |
| `ORD-012` | john.doe | DELIVERED | Levi's Jeans x2 | €119.98 |
| `ORD-013` | fraud.suspect | CANCELLED | iPhone 16 Pro x3 | €3299.97 |
| `ORD-014` | jane.smith | DELIVERED | Yoga Mat x1, Resistance Bands x2 | €54.97 |
| `ORD-015` | angry.customer | IN_TRANSIT | Sony WH-1000XM5 x1 | €299.99 |

---

## Project Structure

```
support-agent/
├── build.gradle
├── docker-compose.yml
├── docs/
│   └── graph.svg
└── src/main/java/in/phani/support/
    ├── SupportAgentApplication.java
    ├── api/
    │   ├── ComplaintController.java
    │   └── dto/
    │       ├── ComplaintStatusResponse.java
    │       ├── ReviewDecisionRequest.java
    │       └── SubmitComplaintRequest.java
    ├── config/
    │   └── ChatConfig.java
    ├── graph/
    │   ├── CheckpointConfig.java
    │   ├── ComplaintGraph.java
    │   ├── ComplaintState.java
    │   └── nodes/
    │       ├── DraftResolutionNode.java
    │       ├── EscalateNode.java
    │       ├── FetchCustomerHistoryNode.java
    │       ├── FetchOrderNode.java
    │       ├── HumanApprovalNode.java
    │       ├── InvestigateNode.java
    │       ├── SendResolutionNode.java
    │       └── TriageNode.java
    ├── model/
    │   ├── Customer.java
    │   └── Order.java
    └── service/
        ├── MockCustomerService.java
        └── MockOrderService.java
```