import type { NextConfig } from "next";

// O navegador só fala com o Next; o Next repassa /api para o backend Spring. Assim o cookie da sessão
// e o token CSRF ficam na mesma origem, sem CORS.
const apiUrl = process.env.API_URL ?? "http://localhost:8080";

const nextConfig: NextConfig = {
  cacheComponents: true,
  // O "N" no canto da tela é o indicador do Next em modo de desenvolvimento (não aparece em produção). Fica
  // desligado para a tela de desenvolvimento ficar igual à do usuário; erros de build continuam aparecendo.
  devIndicators: false,
  // Produção (Docker): gera um servidor enxuto em .next/standalone. Não muda nada no npm run dev.
  output: "standalone",
  partialPrefetching: true,
  turbopack: {
    rules: {
      "*.css": {
        loaders: ["@tailwindcss/turbopack"],
        as: "*.css",
      },
    },
  },
  async rewrites() {
    return [{ source: "/api/:path*", destination: `${apiUrl}/api/:path*` }];
  },
};

export default nextConfig;
