# ReviewLens frontend

React + TypeScript + Vite.

## Requirements

- Node.js (tested with the version printed by `v24.12.0`)
- npm

## Run locally

    npm install
    copy .env.example .env

    # Windows (cmd)
    copy .env.example .env

    # Linux / macOS
    cp .env.example .env
    
    npm run dev

Open http://localhost:5173

## Scripts

- `npm run dev` - start the dev server
- `npm run build` - type-check and build
- `npm run lint` - run ESLint
- `npm run preview` - preview the production build

## Configuration

- `VITE_API_BASE_URL` - backend address, default http://localhost:8080
  (see `.env.example`)

## Structure

- `src/pages` - page components
- `src/api` - API client code