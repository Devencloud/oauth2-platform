# OAuth2 Authorization Platform

\<p align="center">   A centralized authentication and authorization platform built with Java and Spring Boot.   \<br />   Implementing OAuth 2.0, OpenID Connect, secure token management, and distributed session revocation. \</p>

\<p align="center">   \<img src="[https://img.shields.io/badge/Java-21-orange?logo=openjdk](https://img.shields.io/badge/Java-21-orange?logo=openjdk)" />   \<img src="[https://img.shields.io/badge/Spring%20Boot-3.x-brightgreen?logo=springboot](https://img.shields.io/badge/Spring%20Boot-3.x-brightgreen?logo=springboot)" />   \<img src="[https://img.shields.io/badge/Spring%20Security-6.x-brightgreen?logo=springsecurity](https://img.shields.io/badge/Spring%20Security-6.x-brightgreen?logo=springsecurity)" />   \<img src="[https://img.shields.io/badge/Redis-Session%20Management-red?logo=redis](https://img.shields.io/badge/Redis-Session%20Management-red?logo=redis)" />   \<img src="[https://img.shields.io/badge/MySQL-Database-blue?logo=mysql](https://img.shields.io/badge/MySQL-Database-blue?logo=mysql)" />   \<img src="[https://img.shields.io/badge/React-Frontend-61DAFB?logo=react](https://img.shields.io/badge/React-Frontend-61DAFB?logo=react)" /> \</p>

---

## Overview

This project implements a centralized **OAuth 2.0 Authorization Platform** using a microservices architecture.

It separates authentication and authorization responsibilities from application business logic through three independent backend components:

- **Authorization Server** — Handles authentication, OAuth2 authorization, token issuance, refresh-token rotation, and session management.
- **API Gateway** — Acts as the entry point for client requests, validates access tokens, checks session revocation, and routes requests.
- **Resource Server** — Hosts protected application resources and business logic.

A separate React-based food ordering application, **Bites**, is used as a demonstration client to interact with the platform.

The primary focus is implementing practical authentication and security mechanisms across distributed services.

## Architecture

```mermaid
flowchart TD
    A["React Frontend<br/>(Bites Demo Application)"]
    B["API Gateway"]
    C["Authorization Server"]
    D["Resource Server"]
    E[("MySQL")]
    F[("Redis")]

    A -->|"Application Requests"| B
    B -->|"OAuth2 Authorization Flow"| C
    C -->|"Authentication / Authorization"| A
    A -->|"Authenticated Requests"| B
    B -->|"Token Validation & Session Check"| B
    B -->|"Token Relay"| D

    C <--> E
    C <--> F
    B <--> F
    D <--> E
```

### Core Components

| Component            | Responsibility                                              |   Port |
| -------------------- | ----------------------------------------------------------- | -----: |
| Authorization Server | Authentication, authorization, token and session management | `9000` |
| API Gateway          | Request routing, access-token validation and session checks | `8081` |
| Resource Server      | Protected resources and business logic                      | `8080` |
| Bites Frontend       | Demonstration client application                            | `5173` |

## Technology Stack

| Area                   | Technologies              |
| ---------------------- | ------------------------- |
| Language               | Java 21                   |
| Backend Framework      | Spring Boot               |
| Security               | Spring Security           |
| Authorization Protocol | OAuth 2.0                 |
| Identity Protocol      | OpenID Connect            |
| Authorization Flow     | Authorization Code + PKCE |
| Gateway                | Spring Cloud Gateway      |
| Access Tokens          | JWT (RS256)               |
| Session Management     | Redis                     |
| Database               | MySQL                     |
| Token Hashing          | SHA-256                   |
| Frontend               | React, JavaScript, Vite   |
| Build Tool             | Maven                     |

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
8. Subsequent requests are sent through the Gateway using the session cookie.
9. The Gateway validates the access token and checks session revocation.
10. Authenticated requests are forwarded to the Resource Server.

### Token Management

| Token         | Purpose                                              |
| ------------- | ---------------------------------------------------- |
| Access Token  | Short-lived JWT used to access protected resources   |
| Refresh Token | Used to obtain a new access token                    |
| ID Token      | Provides identity information through OpenID Connect |

**Token security mechanisms:**

- RS256 signing for JWT access tokens.
- Refresh-token rotation.
- SHA-256 hashing for refresh-token storage and reuse tracking.
- Detection of previously consumed refresh tokens.

---

## Security Features

The platform implements several security mechanisms to protect authentication flows, tokens, and user sessions.

### 1. Authorization Code Flow with PKCE

Implements the OAuth2 Authorization Code flow with PKCE to protect the authorization process.

### 2. JWT Access Token Validation

The API Gateway validates incoming access tokens before forwarding protected requests.

- JWT signature validation.
- Token expiration validation.
- Session revocation checks.

### 3. Refresh Token Rotation

Every successful refresh operation replaces the previously issued refresh token.

The old token cannot be used for normal renewal again.

### 4. Refresh Token Reuse Detection

Detects attempts to reuse previously consumed refresh tokens.

This helps identify potential refresh-token compromise.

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

| Rule                    | Configuration                 |
| ----------------------- | ----------------------------- |
| Maximum failed attempts | 5                             |
| Time window             | 5 minutes                     |
| Further attempts        | Temporarily blocked           |
| Successful login        | Resets failed-attempt counter |

### 8. Administrative Account Disablement

Administrators can disable user accounts.

The implementation supports revoking the user's active sessions, preventing existing sessions from continuing to access protected resources.

### 9. Stolen Refresh Token Demonstration

Includes a demo-only endpoint:

`GET /demo/stolen-refresh-token`

It simulates access to a stolen refresh token and helps demonstrate refresh-token reuse detection.

**Note:** This endpoint is restricted to localhost requests and is intended exclusively for local security demonstrations. It must not be exposed in production.

---

## Bites — Demonstration Application

**Bites** is a food ordering application used to demonstrate how a client application integrates with the OAuth2 Authorization Platform.

It provides a practical environment for testing authentication, protected API access, session management, and logout.

### Application Features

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

## Running Locally

### Prerequisites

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

```text
http://localhost:5173
```

---

## Service Endpoints

| Service              | Local URL               |
| -------------------- | ----------------------- |
| Frontend             | `http://localhost:5173` |
| API Gateway          | `http://localhost:8081` |
| Resource Server      | `http://localhost:8080` |
| Authorization Server | `http://localhost:9000` |

---

## Security Demonstrations

The following scenarios can be demonstrated using the application:

| Scenario               | Expected Behaviour                                     |
| ---------------------- | ------------------------------------------------------ |
| OAuth2 Login           | User authenticates through the Authorization Server    |
| PKCE                   | Authorization flow uses PKCE                           |
| Refresh Token Rotation | Refresh token is replaced after successful renewal     |
| Refresh Token Reuse    | Previously consumed refresh token is detected          |
| Session Revocation     | Revoked sessions cannot access protected resources     |
| Centralized Logout     | Authenticated session is terminated                    |
| Login Rate Limiting    | Repeated failed login attempts are temporarily blocked |
| Account Disablement    | User's active sessions can be revoked                  |

---

\<p align="center">
&#x20; \<b>OAuth2 Authorization Platform\</b>
&#x20; \<br />
&#x20; Built with Java 21, Spring Boot, Spring Security, Redis, MySQL, and React.
\</p>
