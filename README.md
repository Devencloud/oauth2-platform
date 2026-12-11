# OAuth2 Authorization Platform

A centralized authentication platform built on **OAuth 2.1 / OpenID Connect** with Spring Authorization Server, an OAuth2-client API Gateway (BFF pattern), and a JWT-protected resource service. The focus is on what most JWT tutorials skip: **revoking stateless tokens, detecting stolen refresh tokens, and killing sessions across services instantly.**

![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2-6DB33F?logo=springboot)
![Spring Security](https://img.shields.io/badge/Spring%20Security-7-6DB33F?logo=springsecurity)
![Spring Authorization Server](https://img.shields.io/badge/Spring-Authorization%20Server-6DB33F?logo=spring)
![Redis](https://img.shields.io/badge/Redis-DC382D?logo=redis&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-4479A1?logo=mysql&logoColor=white)
![React](https://img.shields.io/badge/React-Vite-61DAFB?logo=react)

---

## Highlights

- **Authorization Code + PKCE** login through a dedicated Authorization Server
- **BFF pattern**: the browser never sees a token; the gateway keeps tokens in a Redis-backed session
- **Instant revocation of stateless JWTs** using a `sid` claim and a Redis check at the gateway
- **Refresh token rotation with reuse detection**: a replayed refresh token kills the whole session (detected in ~80–100 ms locally)
- **One revocation path, three triggers**: user logout, refresh-token replay, and the admin kill switch all go through the same `revokeSession`
- **Admin kill switch**: disable a user and every session on every device dies immediately
- **Login rate limiting** per email with Redis counters
- **Real logout**: gateway session, tokens, and the Authorization Server's SSO session are all terminated

---

## Architecture

```mermaid
flowchart LR
    B["Browser<br/>React demo app :5173"]
    G["API Gateway :8081<br/>OAuth2 Client / BFF"]
    A["Authorization Server :9000<br/>Spring Authorization Server"]
    R["Resource Service :8080<br/>OAuth2 Resource Server"]
    RD[("Redis<br/>sessions, revoked sids,<br/>used refresh tokens,<br/>login counters")]
    M1[("MySQL<br/>oauth_auth_db")]
    M2[("MySQL<br/>oauth_orders_db")]

    B -- "session cookie + CSRF" --> G
    G -- "Auth Code + PKCE,<br/>token refresh" --> A
    G -- "TokenRelay<br/>(Bearer JWT)" --> R
    R -- "JWKS" --> A
    G --- RD
    A --- RD
    A --- M1
    R --- M2
```

| Service | Port | Role |
|---|---|---|
| `auth-server` | 9000 | Issues tokens (RS256 JWT), login and sign-up pages, refresh rotation, revocation, admin page |
| `gateway` | 8081 | OAuth2 client, holds tokens in the session, relays them to APIs, blocks revoked sessions |
| `resource-service` | 8080 | Business APIs, validates JWTs via the auth server's JWKS |
| `bites-frontend` | 5173 | React demo client (no token handling at all) |

---

## How It Works

### Login (Authorization Code + PKCE)

1. The user clicks **Sign in** in the React app.
2. The gateway starts the authorization flow with a PKCE challenge and redirects to the Authorization Server.
3. The user logs in on the Authorization Server's own page, so credentials never touch the gateway or the frontend.
4. The gateway exchanges the code (with the PKCE verifier) for access, refresh, and ID tokens.
5. The tokens are stored in the gateway's Redis-backed session. The browser only gets a session cookie.
6. API calls go through the gateway, which attaches the access token (`TokenRelay`) before forwarding.

### Revoking Stateless JWTs

A JWT is valid until it expires, so deleting it somewhere doesn't stop it. Here, every access token carries a `sid` claim (the authorization's id).

- Revoking a session writes `auth:revoked_sid:<sid>` to Redis, with a TTL slightly longer than the access-token lifetime.
- The gateway checks that key on every request. If present, it invalidates the session and returns `401`.
- The authorization row is deleted, so its refresh token is dead too.
- The user's login session on the Authorization Server is ended, so there is no silent re-login: the password page appears again.

This is a per-session check rather than a per-token JTI blacklist, so one key revokes every token the session ever issued.

### Refresh Token Rotation and Reuse Detection

- Every refresh issues a **new** refresh token. The old one is recorded in Redis as `auth:used_rt:<sha256 of the token>` → `sid`.
- If a consumed refresh token is ever presented again, it means two parties hold it (the user and an attacker). The Authorization Server can't tell which is which, so it **revokes the whole session**.
- Only hashes of consumed tokens are kept, never the tokens themselves.

### One Revocation Path

```text
User logout          ─┐
Refresh token replay ─┼──►  revokeSession(sid)  ──►  revoked sid in Redis
Admin kill switch    ─┘                              authorization deleted
                                                     login session ended
```

### Kill Switch

From the admin page (`/admin/users` on the auth server), an admin can disable a user. This:

1. Sets the account to disabled, which blocks new logins.
2. Finds every active authorization of that user and calls `revokeSession` on each, ending sessions on all devices.

Admin accounts cannot be disabled, so the admin can't lock themselves out.

### Login Rate Limiting

| Rule | Value |
|---|---|
| Failed attempts allowed | 5 per email |
| Lockout | 5 minutes, fixed (attempts during lockout don't extend it) |
| Storage | Redis counter `auth:login_fail:<email>` with TTL |
| Reset | A successful login clears the counter |

Unknown emails count the same as wrong passwords, so the limiter doesn't reveal which accounts exist.

### Logout

The React app posts to the gateway's `/logout` (with the CSRF token). The gateway clears its session and redirects to the Authorization Server's OIDC logout endpoint, which revokes the session (`sid`) and ends the SSO login session before redirecting back to the app.

---

## Demo Application: Bites

**Bites** is a small Zomato-style food ordering app that exists only to exercise the platform.

- Guests can browse restaurants and menus (public endpoints).
- The cart lives in the browser's `localStorage`, so it survives the login redirect.
- Placing an order and viewing order history require login.
- The server prices every order from its own catalog. The client sends only item ids and quantities.

| Endpoint (via gateway) | Access |
|---|---|
| `GET /api/restaurants` | Public |
| `GET /api/restaurants/{id}/menu` | Public |
| `POST /api/orders` | Login required |
| `GET /api/orders` | Login required |
| `GET /gw/me` | Login required (returns claims, never raw tokens) |

---

## Security Demo Endpoint

`GET /demo/stolen-refresh-token` on the auth server returns the newest session's refresh token, to simulate token theft and trigger reuse detection.

> **Warning:** This endpoint is for local demonstrations only. It answers only requests from localhost and must never be deployed.

---

## Project Structure

```text
oauth2-platform/
├── auth-server/        Spring Authorization Server, login, sign-up, admin, revocation
├── gateway/            Spring Cloud Gateway as OAuth2 client (BFF)
├── resource-service/   Restaurants and orders API (OAuth2 Resource Server)
├── bites-frontend/     React + Vite demo client
└── pom.xml             Maven parent
```

---

## Running Locally

### Prerequisites

- Java 21
- Node.js and npm
- MySQL
- Redis (a Docker container is the easiest)

### 1. Databases

Create the two databases. The entity tables (users, orders) are created automatically.

```sql
CREATE DATABASE oauth_auth_db;
CREATE DATABASE oauth_orders_db;
```
The tables `oauth2_registered_client` and `oauth2_authorization` are not created automatically. Create them in `oauth_auth_db` by running Spring Authorization Server's schema scripts (`oauth2-registered-client-schema.sql` and `oauth2-authorization-schema.sql`), which are included in the `spring-security-oauth2-authorization-server` jar.

### 2. Redis

```bash
docker run -d --name oauth-redis -p 6379:6379 redis redis-server --requirepass <your-redis-password>
```

### 3. Signing Key

The auth server signs tokens with an RSA key from a PKCS12 keystore. Generate one inside `auth-server/` (the `keys/` folder is gitignored):

```bash
cd auth-server
mkdir keys
keytool -genkeypair -alias auth-signing -keyalg RSA -keysize 2048 -storetype PKCS12 -keystore keys/signing.p12 -validity 3650 -dname "CN=auth-server"
```

The alias must be `auth-signing`, since that is the alias `JwkConfig` reads. Use the same password for `SIGNING_KEYSTORE_PASSWORD` below.

### 4. Environment Files

Each service reads secrets from a `.env` file in its own folder.

`auth-server/.env`
```dotenv
DB_PASSWORD=
REDIS_PASSWORD=
ADMIN_PASSWORD=
GATEWAY_CLIENT_SECRET=
SIGNING_KEYSTORE_PATH=file:keys/signing.p12
SIGNING_KEYSTORE_PASSWORD=
```

`gateway/.env`
```dotenv
REDIS_PASSWORD=
GATEWAY_CLIENT_SECRET=
```

`resource-service/.env`
```dotenv
DB_PASSWORD=
```

`GATEWAY_CLIENT_SECRET` must be the same in the auth server and the gateway.

### 5. Start the Services

Start them in this order, each in its own terminal. The gateway and resource service read the auth server's discovery document at startup.

```bash
cd auth-server && ./mvnw spring-boot:run
cd gateway && ./mvnw spring-boot:run
cd resource-service && ./mvnw spring-boot:run
```

```bash
cd bites-frontend
npm install
npm run dev
```

Open **http://localhost:5173**.

An admin account (`jason@gmail.com`) is created at startup using `ADMIN_PASSWORD`. The admin page is at http://127.0.0.1:9000/admin/users. New users can sign up from the login page.

> **Note:** The issuer is `http://127.0.0.1:9000`. Use `127.0.0.1`, not `localhost`, for the auth server, or the cookies and the token issuer won't match.

---

## Tech Stack

| Area | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4.2, Spring Security 7 |
| Authorization Server | Spring Authorization Server (OAuth 2.1, OIDC) |
| Gateway | Spring Cloud Gateway (reactive), OAuth2 Client, TokenRelay |
| Resource Server | Spring OAuth2 Resource Server (JWT, JWKS) |
| Tokens | RS256 JWT, PKCS12 keystore |
| State | Redis (sessions, revocation, reuse detection, rate limiting) |
| Database | MySQL (users, OAuth2 clients and authorizations, orders) |
| Frontend | React, Vite |
