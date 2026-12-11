# Spring AI RAG Assistant

A Java backend project that lets users upload text knowledge and ask natural-language questions about it. It uses Spring Boot, Spring AI, an OpenAI-compatible chat/embedding API, and PostgreSQL with pgvector for semantic retrieval.

> **Status:** Initial implementation with automated build verification. GitHub Actions successfully ran `mvn verify` on Java 21, including the unit tests. A live OpenAI + pgvector end-to-end test and local deployment still need to be run with your own API key and database.

[![Maven build and tests](https://github.com/ShubhamTechie/Java_Fullstack_Ai/actions/workflows/rag-assistant-ci.yml/badge.svg?branch=programs)](https://github.com/ShubhamTechie/Java_Fullstack_Ai/actions/workflows/rag-assistant-ci.yml)

## Architecture

```mermaid
flowchart LR
    U[Client / Postman] --> API[Spring Boot REST API]
    API --> ING[Document ingestion]
    ING --> CH[Text chunking]
    CH --> EMB[Embedding model]
    EMB --> PG[(PostgreSQL + pgvector)]
    API --> Q[Question endpoint]
    Q --> EMBQ[Query embedding]
    EMBQ --> VS[Similarity search]
    VS --> PG
    PG --> CTX[Retrieved context]
    CTX --> LLM[Chat model via Spring AI]
    LLM --> ANS[Grounded answer + source labels]
    ANS --> U
```

## Planned capabilities

- Ingest text documents through a REST endpoint.
- Split long text into overlapping chunks.
- Generate vector embeddings through Spring AI.
- Persist embeddings and metadata in pgvector.
- Retrieve the top relevant chunks for a question.
- Build a context-grounded prompt and generate an answer with an LLM.
- Return source labels with the answer.
- Keep model keys and database credentials in environment variables.

## Technology

- Java 21
- Spring Boot 4.2.0
- Spring AI 2.1.0
- Spring Web and Bean Validation
- OpenAI chat and embedding models
- PostgreSQL 17 + pgvector
- Maven and Docker Compose

Spring AI 2.1.0 is the GA line used in this starter; it is built on Spring Boot 4.2. See the [Spring AI 2.1.0 release notes](https://spring.io/blog/2026/11/20/spring-ai-2-1-0-GA-available-now/).

## Run locally

### 1. Requirements

- JDK 21
- Maven 3.9+
- Docker
- An API key for the configured model provider

### 2. Start PostgreSQL with pgvector

```bash
docker compose up -d
```

### 3. Configure environment variables

PowerShell:

```powershell
$env:OPENAI_API_KEY="your-api-key"
$env:DB_URL="jdbc:postgresql://localhost:5432/knowledge"
$env:DB_USERNAME="knowledge"
$env:DB_PASSWORD="knowledge"
```

Linux/macOS:

```bash
export OPENAI_API_KEY="your-api-key"
export DB_URL="jdbc:postgresql://localhost:5432/knowledge"
export DB_USERNAME="knowledge"
export DB_PASSWORD="knowledge"
```

Never commit API keys or real credentials.

### 4. Start the application

```bash
mvn spring-boot:run
```

The API starts on port `8086`.

## API

### Ingest a text document

```http
POST /api/v1/knowledge/documents
Content-Type: application/json
```

```json
{
  "title": "Banking FAQ",
  "content": "A savings account is a deposit account..."
}
```

### Ask a question

```http
POST /api/v1/knowledge/ask
Content-Type: application/json
```

```json
{
  "question": "What is a savings account?"
}
```

The response contains an answer and source labels from retrieved chunks.

## Quick API demo

After starting PostgreSQL and the application and configuring `OPENAI_API_KEY`, ingest a sample document:

```bash
curl -X POST http://localhost:8086/api/v1/knowledge/documents \
  -H "Content-Type: application/json" \
  -d '{"title":"banking-faq.txt","content":"A savings account is a deposit account that earns interest. A current account is designed for frequent business transactions."}'
```

Then ask a question against the indexed content:

```bash
curl -X POST http://localhost:8086/api/v1/knowledge/ask \
  -H "Content-Type: application/json" \
  -d '{"question":"What is a savings account?"}'
```

The ask response contains an `answer` and a `sources` array. The LLM should answer from retrieved document context; when no relevant chunks are found, the API returns a safe fallback without calling the chat model.

## Automated verification

GitHub Actions runs `mvn verify` with Java 21. The current suite has three passing unit tests covering:
- Chunking long text and preserving source/chunk metadata during ingestion.
- Returning a safe fallback when retrieval finds no relevant documents.
- Generating a grounded answer from mocked retrieved context and returning source labels.

These tests mock the vector store and chat client. They validate the RAG service orchestration, **not** a live OpenAI request or a real PostgreSQL/pgvector integration.

## Current limitations and next steps

- This first version ingests plain text only; PDF/DOCX parsing is a planned enhancement.
- Add document ownership and tenant-level metadata filters before multi-user use.
- Add authentication, rate limiting, upload limits, and request auditing.
- Add robust chunking/token-aware splitting and document deduplication.
- Add citations with chunk/page references in the response.
- Add integration tests with Testcontainers and a mock model. (The current CI includes unit tests for chunking/source metadata and empty retrieval.)
- Evaluate retrieval quality, prompt-injection resistance, latency, and token usage.
- Add streaming responses and persistent conversation sessions as separate milestones.

## Repository layout

```text
spring-ai-rag-assistant/
├── src/main/java/com/shubham/ai/
│   ├── RagAssistantApplication.java
│   ├── api/KnowledgeController.java
│   └── service/KnowledgeService.java
├── src/main/resources/application.yml
├── docker-compose.yml
├── pom.xml
└── README.md
```

---
Built as a Java backend learning project by [Shubham Sahu](https://github.com/ShubhamTechie).
