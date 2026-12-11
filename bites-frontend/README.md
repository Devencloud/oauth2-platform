# Bites — Food Ordering Demo Frontend

A React + Vite demo frontend for the OAuth2/OIDC food-ordering backend.

## Requirements

- Node.js 18+
- Backend services running, with the gateway available at `http://localhost:8081`

## Run locally

```bash
npm install
npm run dev
```

Open `http://localhost:5173`.

## Implementation notes

- The frontend calls the gateway directly at `http://localhost:8081`; there is no Vite proxy.
- All API requests include browser credentials.
- Authentication is handled by the gateway using its session cookie. The frontend does not store or handle access/refresh tokens.
- POST requests read `XSRF-TOKEN` and send it as `X-XSRF-TOKEN`.
- The cart is stored only in `localStorage` under `cart`.
- Login return navigation uses `postLoginRedirect` in `localStorage`.

## Routes

- `/` — restaurant listing
- `/restaurants/:id` — restaurant menu
- `/cart` — protected cart and order placement
- `/orders` — protected order history
