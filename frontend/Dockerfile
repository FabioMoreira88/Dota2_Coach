# Imagem de produção do site (Next.js).
# Construa na pasta frontend:  docker build -t dota2coach-web .
FROM node:22-alpine AS deps
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci

FROM node:22-alpine AS build
WORKDIR /app
COPY --from=deps /app/node_modules ./node_modules
COPY . .
# O Next grava o destino do /api e as variáveis NEXT_PUBLIC_ durante o build.
ARG API_URL=http://api:8080
ARG NEXT_PUBLIC_RECORDER_DOWNLOAD_URL=/downloads/Dota2CoachGravador.msi
ENV API_URL=$API_URL \
    NEXT_PUBLIC_RECORDER_DOWNLOAD_URL=$NEXT_PUBLIC_RECORDER_DOWNLOAD_URL \
    NEXT_TELEMETRY_DISABLED=1
RUN npm run build

FROM node:22-alpine
WORKDIR /app
ENV NODE_ENV=production \
    NEXT_TELEMETRY_DISABLED=1 \
    PORT=3000 \
    HOSTNAME=0.0.0.0
COPY --from=build --chown=node:node /app/.next/standalone ./
COPY --from=build --chown=node:node /app/.next/static ./.next/static
# Arquivos estáticos nossos, como os ícones do DotA original em public/dota1.
COPY --from=build --chown=node:node /app/public ./public
USER node
EXPOSE 3000
CMD ["node", "server.js"]
