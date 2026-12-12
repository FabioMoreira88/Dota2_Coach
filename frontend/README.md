# Dota 2 Coach: front-end

Next.js 16 (App Router) + TypeScript + Tailwind 4. Conversa com o backend Spring pela API `/api/v1`.

## Rodar local

1. Suba o backend (porta 8080), com o Postgres do `infra/docker-compose.yml`.
2. Na pasta `frontend`:

```bash
npm install
npm run dev
```

Abra http://localhost:3000. O Next repassa `/api/*` para o backend (`API_URL`, padrão `http://localhost:8080`),
então o cookie da sessão da Steam fica na mesma origem.

## Tipos da API

`src/lib/api/schema.ts` é gerado do contrato OpenAPI do backend. Depois de mudar um endpoint:

```bash
npm run api:types        # com o backend rodando
npm run api:types:file   # ou a partir de backend/api/target/openapi.json (gerado pelo mvnw verify)
```

## Verificações (as mesmas do CI)

```bash
npm run lint
npm run format:check
npm run typecheck
npm test
npm run build
```
