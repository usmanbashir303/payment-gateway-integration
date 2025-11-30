# Payment Gateway Integration System

A production-ready payment gateway integration system built with Spring Boot that demonstrates professional payment provider integration, transaction management, webhook handling, and security best practices.

## 🎯 Project Overview

This system provides a unified interface for multiple payment providers (Stripe, PayPal) with:
- **Multi-provider support** via Strategy pattern
- **Idempotent payment processing** to prevent duplicate charges
- **Webhook handling** for asynchronous payment updates
- **API key authentication** for secure access
- **Transaction consistency** with proper error handling
- **Real Stripe SDK integration** + PayPal mock for demonstration

**Perfect for:** FinTech portfolios, demonstrating payment integration expertise, and showcasing enterprise-grade coding practices.

## ✨ Key Features

### Payment Processing
✅ **Multiple Payment Providers** - Stripe (real SDK) and PayPal (mock)
✅ **Idempotency Support** - Prevent duplicate payments with idempotency keys
✅ **Transaction Management** - ACID compliance with optimistic locking
✅ **Refund Processing** - Full and partial refunds
✅ **Payment Cancellation** - Cancel pending payments
✅ **Real-time Status** - Check payment status from provider

### Security & Reliability
✅ **API Key Authentication** - Secure endpoints with X-API-Key header
✅ **Webhook Signature Verification** - Validate webhook authenticity
✅ **Idempotent Webhooks** - Process each webhook exactly once
✅ **Error Handling** - Comprehensive exception handling
✅ **Retry Logic** - Automatic retry on transient failures
✅ **Audit Trail** - Full payment and webhook event logging

### Integration & Architecture
✅ **Strategy Pattern** - Easy to add new payment providers
✅ **Clean Architecture** - Proper layering (Controller → Service → Provider)
✅ **REST API** - Well-documented REST endpoints
✅ **H2 Database** - Embedded database for easy demos
✅ **Docker Ready** - One-command deployment
✅ **Spring Boot 3.2** - Latest framework with best practices

## 📋 Table of Contents

- [Architecture](#architecture)
- [Technology Stack](#technology-stack)
- [Prerequisites](#prerequisites)
- [Quick Start](#quick-start)
- [API Documentation](#api-documentation)
- [Security](#security)
- [Webhook Integration](#webhook-integration)
- [Database Schema](#database-schema)
- [Project Structure](#project-structure)
- [Configuration](#configuration)
- [Testing](#testing)

## 🏗️ Architecture

### System Architecture

```
┌─────────────────┐
│  Client/API     │
│   Consumers     │
└────────┬────────┘
         │
         │ REST API (secured with API Key)
         │
┌────────▼─────────────────────────────────────────────┐
│           Payment Gateway Application                 │
│                                                        │
│  ┌──────────────┐      ┌─────────────────┐          │
│  │  Controllers │      │  Security       │          │
│  │  - Payment   │      │  - API Key Auth │          │
│  │  - Webhook   │      │  - Filters      │          │
│  └──────┬───────┘      └─────────────────┘          │
│         │                                             │
│  ┌──────▼────────────────────────────┐              │
│  │      Payment Service               │              │
│  │  - Idempotency Check               │              │
│  │  - Transaction Management          │              │
│  │  - Provider Orchestration          │              │
│  └──────┬─────────────────────────────┘              │
│         │                                             │
│  ┌──────▼─────────────────┐                         │
│  │   Provider Strategy    │                         │
│  │                        │                         │
│  │  ┌─────────────────┐  │  ┌──────────────────┐  │
│  │  │ Stripe Provider │  │  │ PayPal Provider  │  │
│  │  │  (Real SDK)     │  │  │    (Mock)        │  │
│  │  └─────────────────┘  │  └──────────────────┘  │
│  └────────────────────────┘                         │
│                                                       │
│  ┌──────────────────────────────────────┐           │
│  │          H2 Database                 │           │
│  │   - payments                          │           │
│  │   - webhook_events                    │           │
│  └──────────────────────────────────────┘           │
└───────────────────────────────────────────────────────┘
         │                          │
         │                          │
    ┌────▼────┐              ┌─────▼──────┐
    │ Stripe  │              │  PayPal    │
    │   API   │              │    API     │
    └─────────┘              └────────────┘
```

### Payment Flow

```
1. Client sends payment request with idempotency key
   ↓
2. System checks if idempotency key exists
   ├─ Exists: Return existing payment (duplicate prevention)
   └─ New: Continue processing
   ↓
3. Create payment record (status: PENDING)
   ↓
4. Select appropriate provider (Strategy pattern)
   ↓
5. Call provider SDK/API to process payment
   ↓
6. Update payment record with provider response
   ↓
7. Return payment response to client
   ↓
8. Provider sends webhook for async updates
   ↓
9. Verify webhook signature
   ↓
10. Process webhook event (idempotent)
```

## 🛠️ Technology Stack

### Backend Framework
- **Spring Boot 3.2.0** - Latest Spring framework
- **Spring Security** - API key authentication
- **Spring Data JPA** - Database abstraction with Hibernate
- **Spring Web** - REST API endpoints

### Payment Integration
- **Stripe Java SDK 24.2.0** - Official Stripe library
- **WebFlux** - HTTP client for PayPal API calls
- **Jackson** - JSON processing

### Data Storage
- **H2 Database** - Embedded database (perfect for demos)
- **Hibernate** - ORM with automatic schema generation

### Build & Deploy
- **Maven** - Dependency management
- **Docker** - Containerization
- **Lombok** - Reduce boilerplate code

## 📦 Prerequisites

- **Java 17** or higher
- **Maven 3.6+**
- **Docker** (optional, for containerized deployment)
- **Stripe Test Account** (optional, for real API testing)

## 🚀 Quick Start

### 1. Clone the Repository

```bash
git clone <repository-url>
cd payment-gateway-integration
```

### 2. Configure API Keys

Edit `src/main/resources/application.yml`:

```yaml
payment:
  gateway:
    stripe:
      api-key: sk_test_your_stripe_test_key  # Get from Stripe Dashboard
      webhook-secret: whsec_your_webhook_secret

api:
  key:
    valid-keys:
      - your-secure-api-key-here
```

### 3. Run with Docker (Recommended)

```bash
docker-compose up --build
```

The application will be available at: http://localhost:8080

### 4. Run Locally (Alternative)

```bash
mvn clean install
mvn spring-boot:run
```

### 5. Verify It's Running

```bash
curl http://localhost:8080/actuator/health
```

Expected response:
```json
{
  "status": "UP"
}
```

### 6. Access H2 Database Console

- URL: http://localhost:8080/h2-console
- JDBC URL: `jdbc:h2:file:./data/payment_gateway_db`
- Username: `sa`
- Password: _(leave empty)_

## 📚 API Documentation

### Authentication

All payment endpoints require API key authentication via the `X-API-Key` header.

```bash
X-API-Key: demo-api-key-1234567890
```

### Endpoints

#### 1. Create Payment

**POST** `/api/payments`

```bash
curl -X POST http://localhost:8080/api/payments \
  -H "Content-Type: application/json" \
  -H "X-API-Key: demo-api-key-1234567890" \
  -d '{
    "provider": "STRIPE",
    "amount": 99.99,
    "currency": "USD",
    "customerEmail": "customer@example.com",
    "customerName": "John Doe",
    "description": "Premium subscription",
    "idempotencyKey": "unique-key-12345",
    "metadata": {
      "orderId": "ORDER-123",
      "customField": "value"
    }
  }'
```

**Response:**
```json
{
  "id": 1,
  "paymentReference": "PAY-ABC123DEF4567",
  "provider": "STRIPE",
  "providerTransactionId": "pi_3Abc123Def456Ghi",
  "amount": 99.99,
  "currency": "USD",
  "status": "SUCCEEDED",
  "customerEmail": "customer@example.com",
  "customerName": "John Doe",
  "description": "Premium subscription",
  "createdAt": "2024-01-15T10:30:00",
  "completedAt": "2024-01-15T10:30:02"
}
```

#### 2. Get Payment

**GET** `/api/payments/{paymentReference}`

```bash
curl http://localhost:8080/api/payments/PAY-ABC123DEF4567 \
  -H "X-API-Key: demo-api-key-1234567890"
```

#### 3. Get Payment Status (from Provider)

**GET** `/api/payments/{paymentReference}/status`

```bash
curl http://localhost:8080/api/payments/PAY-ABC123DEF4567/status \
  -H "X-API-Key: demo-api-key-1234567890"
```

#### 4. Refund Payment

**POST** `/api/payments/refund`

```bash
curl -X POST http://localhost:8080/api/payments/refund \
  -H "Content-Type: application/json" \
  -H "X-API-Key: demo-api-key-1234567890" \
  -d '{
    "paymentReference": "PAY-ABC123DEF4567",
    "amount": 99.99,
    "reason": "Customer requested refund"
  }'
```

#### 5. Cancel Payment

**POST** `/api/payments/{paymentReference}/cancel`

```bash
curl -X POST http://localhost:8080/api/payments/PAY-ABC123DEF4567/cancel \
  -H "X-API-Key: demo-api-key-1234567890"
```

#### 6. Get Customer Payments

**GET** `/api/payments/customer/{customerEmail}`

```bash
curl http://localhost:8080/api/payments/customer/customer@example.com \
  -H "X-API-Key: demo-api-key-1234567890"
```

### Webhook Endpoints

Webhooks do NOT require API key authentication (they use signature verification instead).

#### Stripe Webhook

**POST** `/api/webhooks/stripe`

```bash
# Stripe sends webhooks automatically
# You need to configure webhook URL in Stripe Dashboard:
# https://dashboard.stripe.com/webhooks

# Example webhook URL:
# https://your-domain.com/api/webhooks/stripe
```

#### PayPal Webhook

**POST** `/api/webhooks/paypal`

```bash
# Configure in PayPal Developer Dashboard
# https://developer.paypal.com/dashboard/webhooks
```

## 🔒 Security

### API Key Authentication

All payment endpoints are secured with API key authentication:

1. **Generate API Key**: Add to `application.yml`
2. **Include in Requests**: Send in `X-API-Key` header
3. **Validation**: Automatically validated by Spring Security filter

### Webhook Security

Webhooks use signature verification instead of API keys:

1. **Stripe**: Uses `Stripe-Signature` header
2. **PayPal**: Uses `Paypal-Transmission-Sig` header
3. **Verification**: Each provider's SDK verifies signature
4. **Replay Protection**: Event IDs tracked to prevent duplicates

### Best Practices Implemented

✅ **Idempotency Keys** - Prevent duplicate payments
✅ **Optimistic Locking** - Prevent race conditions
✅ **Input Validation** - Jakarta Validation annotations
✅ **Exception Handling** - Global exception handler
✅ **Webhook Idempotency** - Process each event once
✅ **Signature Verification** - Validate webhook authenticity

## 🔔 Webhook Integration

### How Webhooks Work

1. **Provider sends webhook** to your endpoint
2. **Signature verification** ensures authenticity
3. **Idempotency check** prevents duplicate processing
4. **Event processing** updates payment status
5. **Event logged** in database for audit trail

### Webhook Events Handled

**Stripe:**
- `payment_intent.succeeded`
- `payment_intent.payment_failed`
- `charge.refunded`

**PayPal:**
- `PAYMENT.CAPTURE.COMPLETED`
- `PAYMENT.CAPTURE.REFUNDED`

### Testing Webhooks Locally

Use **Stripe CLI** to forward webhooks to localhost:

```bash
# Install Stripe CLI
brew install stripe/stripe-cli/stripe

# Login to Stripe
stripe login

# Forward webhooks to local server
stripe listen --forward-to localhost:8080/api/webhooks/stripe

# Trigger test events
stripe trigger payment_intent.succeeded
```

## 💾 Database Schema

### Tables

#### payments
```sql
CREATE TABLE payments (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  payment_reference VARCHAR(50) UNIQUE NOT NULL,
  idempotency_key VARCHAR(100) UNIQUE NOT NULL,
  provider VARCHAR(20) NOT NULL,
  provider_transaction_id VARCHAR(100),
  amount DECIMAL(19,2) NOT NULL,
  currency VARCHAR(3) NOT NULL,
  status VARCHAR(30) NOT NULL,
  customer_email VARCHAR(100),
  customer_name VARCHAR(100),
  description VARCHAR(500),
  metadata VARCHAR(1000),
  error_message VARCHAR(1000),
  retry_count INT DEFAULT 0,
  completed_at TIMESTAMP,
  created_at TIMESTAMP NOT NULL,
  updated_at TIMESTAMP NOT NULL,
  version BIGINT  -- Optimistic locking
);
```

#### webhook_events
```sql
CREATE TABLE webhook_events (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  event_id VARCHAR(100) UNIQUE NOT NULL,
  provider VARCHAR(20) NOT NULL,
  event_type VARCHAR(50) NOT NULL,
  payload TEXT,
  processed BOOLEAN DEFAULT FALSE,
  processing_error VARCHAR(1000),
  processed_at TIMESTAMP,
  received_at TIMESTAMP NOT NULL
);
```

### View Data

Access H2 Console: http://localhost:8080/h2-console

**Useful Queries:**

```sql
-- View all payments
SELECT * FROM payments ORDER BY created_at DESC;

-- View successful payments
SELECT payment_reference, amount, currency, status, created_at
FROM payments
WHERE status = 'SUCCEEDED'
ORDER BY created_at DESC;

-- View webhooks
SELECT * FROM webhook_events ORDER BY received_at DESC;

-- Payment statistics
SELECT
  status,
  COUNT(*) as count,
  SUM(amount) as total_amount
FROM payments
GROUP BY status;
```

## 📁 Project Structure

```
payment-gateway-integration/
├── src/main/java/com/fintech/gateway/
│   ├── config/
│   │   ├── PaymentProviderConfig.java
│   │   └── SecurityConfig.java
│   ├── controller/
│   │   ├── PaymentController.java
│   │   └── WebhookController.java
│   ├── dto/
│   │   ├── CreatePaymentRequest.java
│   │   ├── PaymentResponse.java
│   │   └── RefundRequest.java
│   ├── exception/
│   │   ├── GlobalExceptionHandler.java
│   │   └── PaymentNotFoundException.java
│   ├── model/
│   │   ├── Payment.java
│   │   ├── PaymentProvider.java
│   │   ├── PaymentStatus.java
│   │   └── WebhookEvent.java
│   ├── provider/
│   │   ├── PaymentProviderInterface.java  (Strategy Pattern)
│   │   ├── stripe/
│   │   │   └── StripePaymentProvider.java  (Real Stripe SDK)
│   │   └── paypal/
│   │       └── PayPalPaymentProvider.java  (Mock)
│   ├── repository/
│   │   ├── PaymentRepository.java
│   │   └── WebhookEventRepository.java
│   ├── security/
│   │   └── ApiKeyAuthFilter.java
│   ├── service/
│   │   ├── PaymentService.java
│   │   └── WebhookService.java
│   └── PaymentGatewayApplication.java
├── src/main/resources/
│   └── application.yml
├── Dockerfile
├── docker-compose.yml
├── pom.xml
└── README.md
```

## ⚙️ Configuration

### Application Properties

Key configurations in `application.yml`:

```yaml
payment:
  gateway:
    stripe:
      api-key: ${STRIPE_API_KEY:sk_test_demo_key}
      webhook-secret: ${STRIPE_WEBHOOK_SECRET:whsec_demo}
    paypal:
      client-id: ${PAYPAL_CLIENT_ID:demo_client_id}
      client-secret: ${PAYPAL_CLIENT_SECRET:demo_secret}
      mode: sandbox

api:
  key:
    valid-keys: ${API_KEYS:demo-api-key-1234567890}
```

### Environment Variables (Production)

```bash
export STRIPE_API_KEY=sk_live_your_real_stripe_key
export STRIPE_WEBHOOK_SECRET=whsec_your_real_secret
export API_KEYS=your-secure-api-key-1,your-secure-api-key-2
```

## 🧪 Testing

### Manual Testing

See complete testing examples in [API_EXAMPLES.md](API_EXAMPLES.md)

### Test with cURL

```bash
# Create payment
curl -X POST http://localhost:8080/api/payments \
  -H "Content-Type: application/json" \
  -H "X-API-Key: demo-api-key-1234567890" \
  -d '{
    "provider": "STRIPE",
    "amount": 50.00,
    "currency": "USD",
    "customerEmail": "test@example.com",
    "idempotencyKey": "test-'$(date +%s)'"
  }'
```

### Test Idempotency

```bash
# Send same request twice with same idempotency key
# Second request should return existing payment, not create new one

IDEMPOTENCY_KEY="test-idempotency-123"

# First request
curl -X POST http://localhost:8080/api/payments \
  -H "Content-Type: application/json" \
  -H "X-API-Key: demo-api-key-1234567890" \
  -d '{
    "provider": "STRIPE",
    "amount": 100.00,
    "currency": "USD",
    "customerEmail": "test@example.com",
    "idempotencyKey": "'$IDEMPOTENCY_KEY'"
  }'

# Second request (should return same payment)
curl -X POST http://localhost:8080/api/payments \
  -H "Content-Type: application/json" \
  -H "X-API-Key: demo-api-key-1234567890" \
  -d '{
    "provider": "STRIPE",
    "amount": 100.00,
    "currency": "USD",
    "customerEmail": "test@example.com",
    "idempotencyKey": "'$IDEMPOTENCY_KEY'"
  }'
```

## 🌟 Key Features Demonstrated

This project showcases:

1. ✅ **Payment Provider Integration** - Real Stripe SDK integration
2. ✅ **Strategy Pattern** - Clean provider abstraction
3. ✅ **Idempotency** - Prevent duplicate payments
4. ✅ **Webhook Processing** - Async updates from providers
5. ✅ **Transaction Consistency** - ACID compliance
6. ✅ **Security Best Practices** - API keys + signature verification
7. ✅ **Clean Architecture** - Proper layering and separation of concerns
8. ✅ **Error Handling** - Comprehensive exception handling
9. ✅ **Audit Trail** - Complete logging and tracking
10. ✅ **Production Ready** - Docker, health checks, actuator endpoints

## 🤝 Contributing

This is a portfolio project. Feel free to fork and customize for your own use!