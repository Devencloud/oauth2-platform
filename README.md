# OAuth2 Authorization Platform

**A centralized authentication and authorization platform built with Java 21 and Spring Boot.**

Implementing OAuth 2.0, OpenID Connect, secure token management, and distributed session revocation across a microservices architecture.

[![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk&logoColor=white)](https://www.java.com/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.x-6DB33F?logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![Spring Security](https://img.shields.io/badge/Spring%20Security-6.x-6DB33F?logo=springsecurity&logoColor=white)](https://spring.io/projects/spring-security)
[![OAuth 2.0](https://img.shields.io/badge/OAuth-2.0-blue)](https://oauth.net/2/)
[![OpenID Connect](https://img.shields.io/badge/OpenID-Connect-purple)](https://openid.net/)
[![Redis](https://img.shields.io/badge/Redis-Session%20Management-DC382D?logo=redis&logoColor=white)](https://redis.io/)
[![MySQL](https://img.shields.io/badge/MySQL-Database-4479A1?logo=mysql&logoColor=white)](https://www.mysql.com/)
[![React](https://img.shields.io/badge/React-Frontend-61DAFB?logo=react&logoColor=black)](https://react.dev/)

---

## Table of Contents

- [Overview](#overview)
- [Architecture](#architecture)
- [Technology Stack](#technology-stack)
- [Authentication Flow](#authentication-flow)
- [Security Features](#security-features)
- [Demo Application — Bites](#demo-application--bites)
- [Project Structure](#project-structure)
- [Getting Started](#getting-started)
- [Service Endpoints](#service-endpoints)
- [Security Demonstrations](#security-demonstrations)

---

## Overview

This project implements a centralized **OAuth 2.0 Authorization Platform** using a microservices architecture.

Instead of implementing authentication independently in every application, the platform provides a dedicated Authorization Server responsible for identity verification, token issuance, and session management.

The architecture consists of three backend components:

| Component | Responsibility |
|:---|:---|
| **Authorization Server** | Authentication, OAuth2 authorization, token issuance, refresh-token rotation, and session management. |
| **API Gateway** | Request routing, access-token validation, session revocation checks, and token relay. |
| **Resource Server** | Protected application resources and business logic. |

A separate React-based food ordering application, **Bites**, acts as a demonstration client.

The primary objective is to explore how authentication and session security can be implemented and managed across distributed backend services.

## Architecture

```mermaid
flowchart TD
    A["React Frontend<br/>Bites Demo Application"]
    B["API Gateway"]
    C["Authorization Server"]
    D["Resource Server"]
    E[("MySQL")]
    F[("Redis")]

    A -->|"Login / Application Requests"| B
    B <-->|"OAuth2 Authorization Flow"| C
    B -->|"Authenticated Requests<br/>Token Relay"| D

    C <--> E
    C <--> F
    B <--> F
    D <--> E
```

### Core Components

**1. Authorization Server**

Responsible for centralized authentication and authorization.

- User authentication.
- OAuth 2.0 Authorization Code flow with PKCE.
- OpenID Connect integration.
- Access-token and refresh-token issuance.
- Refresh-token rotation and reuse detection.
- User session management.
- Session revocation.
- SSO logout.

**2. API Gateway**

Acts as the entry point for frontend requests.

- Routes requests to backend services.
- Validates incoming access tokens.
- Checks Redis for revoked sessions.
- Relays authenticated requests to the Resource Server.
- Handles gateway session cleanup during logout.

**3. Resource Server**

Contains the application's business logic.

- Restaurant and menu operations.
- Cart management.
- Order placement.
- Order history.
- Protected application endpoints.

---

## Technology Stack

| Category | Technologies |
|:---|:---|
| Language | Java 21 |
| Backend Framework | Spring Boot |
| Security | Spring Security |
| Authorization Protocol | OAuth 2.0 |
| Identity Protocol | OpenID Connect |
| Authorization Flow | Authorization Code + PKCE |
| API Gateway | Spring Cloud Gateway |
| Access Tokens | JWT (RS256) |
| Session Management | Redis |
| Database | MySQL |
| Token Hashing | SHA-256 |
| Frontend | React, JavaScript, Vite |
| Build Tool | Maven |

---

## Authentication Flow

The platform uses the **OAuth 2.0 Authorization Code Flow with PKCE**.

The frontend does not directly manage access tokens or refresh tokens. Authentication and token handling are performed through the backend architecture.

### High-Level Flow

1. The user initiates login from the frontend.
2. The request reaches the API Gateway.
3. The Gateway initiates the OAuth2 authorization flow.
4. The user is redirected to the Authorization Server.
5. The Authorization Server authenticates the user.
6. The authorization flow completes and tokens are issued.
7. An authenticated session is established.
8. Subsequent frontend requests include the session cookie.
9. The Gateway validates the access token and checks session revocation.
10. Authenticated requests are forwarded to the Resource Server.

### Token Management

| Token | Purpose |
|:---|:---|
| **Access Token** | Short-lived JWT used to access protected resources. |
| **Refresh Token** | Used to obtain a new access token. |
| **ID Token** | Provides identity information through OpenID Connect. |

**Token security mechanisms:**

- RS256 signing for JWT access tokens.
- Refresh-token rotation.
- SHA-256 hashing for refresh-token storage and reuse tracking.
- Detection of previously consumed refresh tokens.

---

## Security Features

The platform implements multiple security mechanisms to protect authentication flows, tokens, and user sessions.

### 1. Authorization Code Flow with PKCE

Implements the OAuth2 Authorization Code flow with PKCE to secure the authorization process.

### 2. JWT Access Token Validation

The API Gateway validates incoming access tokens before forwarding protected requests.

- JWT signature validation.
- Token expiration validation.
- Session revocation checks.

### 3. Refresh Token Rotation

Every successful refresh operation replaces the previously issued refresh token.

The old token cannot be used for normal renewal again.

### 4. Refresh Token Reuse Detection

Detects attempts to reuse previously consumed refresh tokens, helping identify potential token compromise.

Refresh-token values are tracked using SHA-256 hashes rather than storing consumed tokens as plaintext.

### 5. Distributed Session Revocation

Access tokens contain a session identifier (`sid`).

The Gateway checks Redis for the revocation status of the associated session.

This enables session invalidation without waiting for the access token to expire.

### 6. Centralized Logout

Logout terminates the authenticated session across the platform.

The implementation handles:

- Gateway session cleanup.
- Token and session invalidation.
- Authorization Server SSO session termination.

### 7. Login Rate Limiting

Implements per-email login rate limiting using Redis.

| Rule | Configuration |
|:---|:---|
| Maximum failed attempts | 5 |
| Time window | 5 minutes |
| Further attempts | Temporarily blocked |
| Successful login | Resets failed-attempt counter |

### 8. Administrative Account Disablement

Administrators can disable user accounts.

The implementation supports revoking the user's active sessions, preventing existing sessions from continuing to access protected resources.

### 9. Stolen Refresh Token Demonstration

Includes a demo-only endpoint:

`GET /demo/stolen-refresh-token`

It simulates access to a stolen refresh token and demonstrates refresh-token reuse detection.

> **Note:** This endpoint is restricted to localhost requests and is intended exclusively for local security demonstrations. It must not be exposed in production.

---

## Demo Application — Bites

**Bites** is a separate food ordering application used to demonstrate how a client application integrates with the OAuth2 Authorization Platform.

It provides a practical environment for testing authentication, protected API access, session management, and logout.

**Application features:**

- Restaurant listing and menu viewing.
- Cart management.
- Order placement.
- Order history.
- Authentication-protected operations.

The React frontend communicates with the backend through the API Gateway.

---

## Project Structure

```text
oauth2-platform/
│
├── auth-server/
│   └── OAuth2 Authorization Server
│
├── gateway/
│   └── API Gateway
│
├── resource-service/
│   └── Protected Resources & Business Logic
│
├── bites-frontend/
│   └── React Demonstration Application
│
└── pom.xml
```

---

## Getting Started

### Prerequisites

Make sure the following are installed:

- Java 21
- Maven
- Node.js and npm
- MySQL
- Redis

### 1. Clone the Repository

```bash
git clone https://github.com/Devencloud/oauth2-platform.git

cd oauth2-platform
```

### 2. Configure the Backend

Configure the required database, Redis, security, and service settings in the respective `application.properties` files.

```text
auth-server/src/main/resources/application.properties

gateway/src/main/resources/application.properties

resource-service/src/main/resources/application.properties
```

Ensure MySQL and Redis are running before starting the services.

### 3. Start the Backend Services

Run each service in a separate terminal from the project root.

**Authorization Server**

```bash
mvn -pl auth-server spring-boot:run
```

**API Gateway**

```bash
mvn -pl gateway spring-boot:run
```

**Resource Server**

```bash
mvn -pl resource-service spring-boot:run
```

### 4. Start the Frontend

```bash
cd bites-frontend

npm install

npm run dev
```

### 5. Access the Application

Open the frontend:

**http://localhost:5173**

---

## Service Endpoints

| Service | Local URL |
|:---|:---|
| Frontend | `http://localhost:5173` |
| API Gateway | `http://localhost:8081` |
| Resource Server | `http://localhost:8080` |
| Authorization Server | `http://localhost:9000` |

---

## Security Demonstrations

The following scenarios can be demonstrated using the application:

| Scenario | Expected Behaviour |
|:---|:---|
| OAuth2 Login | User authenticates through the Authorization Server. |
| PKCE | Authorization flow uses PKCE. |
| Refresh Token Rotation | Refresh token is replaced after successful renewal. |
| Refresh Token Reuse | Previously consumed refresh token is detected. |
| Session Revocation | Revoked sessions cannot access protected resources. |
| Centralized Logout | Authenticated session is terminated. |
| Login Rate Limiting | Repeated failed login attempts are temporarily blocked. |
| Account Disablement | User's active sessions can be revoked. |

---

**Built with Java 21 · Spring Boot · Spring Security · Redis · MySQL · React**
