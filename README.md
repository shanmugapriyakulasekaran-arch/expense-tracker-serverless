# Serverless Expense Tracker (Java 17 + AWS Lambda)

A serverless expense-tracking API built with **Java 17**, **AWS Lambda**, **API Gateway**, and **DynamoDB**.
Built as a hands-on project to demonstrate practical AWS experience alongside Spring Boot/microservices work.

## Architecture

```
                     ┌─────────────────┐
   HTTP Request ───▶ │   API Gateway    │
                     └────────┬─────────┘
                              │
                     ┌────────▼─────────┐
                     │  Lambda Handler   │  (routes by HTTP method/path)
                     └────────┬─────────┘
                              │
                     ┌────────▼─────────┐
                     │  ExpenseService   │  (business logic)
                     └────────┬─────────┘
                              │
                     ┌────────▼─────────┐
                     │ ExpenseRepository │  (DynamoDB SDK v2 calls)
                     └────────┬─────────┘
                              │
                     ┌────────▼─────────┐
                     │     DynamoDB      │  (Expenses table)
                     └───────────────────┘

   S3 Upload (CSV) ──▶ S3 Event Trigger ──▶ CsvImportHandler ──▶ DynamoDB (batch insert)
```

## Why this design

- **Lambda + API Gateway** instead of a long-running server: no idle compute cost, scales automatically per-request — good demonstration of serverless trade-offs vs. the ECS/always-on model used in my other projects.
- **DynamoDB** instead of a relational DB: partition key (`userId`) + sort key (`expenseId`) model supports fast per-user queries without needing a provisioned server, and pairs naturally with Lambda's stateless execution model.
- **Handler / Service / Repository separation**: even in a single Lambda function, keeping business logic separate from AWS SDK calls keeps the code testable — the `ExpenseService` layer has zero AWS-specific code and is fully unit-testable with a mocked repository.
- **CSV import via S3 trigger**: demonstrates event-driven Lambda (not just request/response), a pattern that shows up constantly in real cloud-native systems.

## API Endpoints

| Method | Path                          | Description                          |
|--------|-------------------------------|---------------------------------------|
| POST   | /expenses                     | Create a new expense                  |
| GET    | /expenses?userId=xxx          | List all expenses for a user          |
| GET    | /expenses?userId=xxx&month=07 | List expenses for a user in a month   |
| DELETE | /expenses/{expenseId}?userId=xxx | Delete an expense                  |

## Tech Stack

- Java 17
- AWS Lambda (Java runtime)
- Amazon API Gateway (REST API)
- Amazon DynamoDB
- Amazon S3 (CSV import trigger)
- AWS SDK for Java v2
- AWS SAM (Serverless Application Model) for infrastructure-as-code
- JUnit 5 + Mockito for testing
- Maven

## Local Development & Testing

This project separates **business logic** (fully unit-testable, no AWS needed) from **AWS integration** (tested via SAM Local + DynamoDB Local, or LocalStack).

### Run unit tests
```bash
mvn test
```

### Run locally with SAM (requires Docker + AWS SAM CLI)
```bash
sam build
sam local start-api
# API now available at http://127.0.0.1:3000
```

### Test locally with DynamoDB Local
```bash
docker run -p 8000:8000 amazon/dynamodb-local
aws dynamodb create-table --cli-input-json file://infra/create-table.json --endpoint-url http://localhost:8000
```

## Deploying to AWS (Free Tier friendly)

```bash
sam build
sam deploy --guided
```

This provisions:
- 1 DynamoDB table (`Expenses`) — pay-per-request billing, effectively free at low volume
- 2 Lambda functions (API handler, CSV import handler)
- 1 API Gateway REST API
- 1 S3 bucket (CSV upload trigger)

All within AWS Free Tier limits for a personal demo project.

## Design Decisions / Trade-offs

- **DynamoDB single-table design**: chose a simple `userId` (partition key) + `expenseId` (sort key) schema over normalized relational tables, since Lambda + DynamoDB favors denormalized, access-pattern-driven design over joins.
- **No ORM**: used the AWS SDK v2 DynamoDB Enhanced Client directly rather than an abstraction layer, to keep the Lambda cold-start footprint small and to genuinely learn the SDK rather than hide it behind tooling.
- **Cold starts**: acknowledged trade-off of Lambda — for a learning/demo project this is an acceptable cost; in production, provisioned concurrency or a framework like Spring Cloud Function/Micronaut (faster cold start than Spring Boot) would be considered.

## What I'd add next

- Provisioned concurrency demo to show cold-start mitigation
- CloudWatch custom metrics + alarm for error rate
- Cognito-based auth on API Gateway instead of a raw `userId` query param
