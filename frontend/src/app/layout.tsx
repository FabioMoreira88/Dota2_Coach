import type { Metadata } from "next";
import { Cinzel } from "next/font/google";
import { Suspense } from "react";
import Link from "next/link";
import { Medicao } from "@/components/Medicao";
import { VendedorRodape } from "@/components/Vendedor";
import { AccountMenu } from "@/components/AccountMenu";
import { Emblema } from "@/components/ui/Emblema";
import { Fundo } from "@/components/ui/Fundo";
import { ThemeToggle } from "@/components/ThemeToggle";
import { THEME_BOOT_SCRIPT } from "@/lib/theme";
import "./globals.css";
import { Providers } from "./providers";

// Fonte de títulos (licença OFL), com cara de fantasia sem usar as fontes do jogo.
const cinzel = Cinzel({ subsets: ["latin"], weight: ["600", "700"], variable: "--font-cinzel" });

export const metadata: Metadata = {
  title: "Raio-X Coach · coach de Dota 2",
  description: "Análise do seu histórico de Dota 2 depois do jogo, com focos de melhoria e evolução.",
};

export default function RootLayout({ children }: LayoutProps<"/">) {
  return (
    <html lang="pt-BR" className={`h-full antialiased ${cinzel.variable}`} suppressHydrationWarning>
      <head>
        <script dangerouslySetInnerHTML={{ __html: THEME_BOOT_SCRIPT }} />
      </head>
      <body className="flex min-h-full flex-col">
        <Providers>
          <Fundo />
          <header className="app-header sticky top-0 z-10">
            <div className="mx-auto flex max-w-5xl flex-wrap items-center justify-between gap-3 px-4 py-3">
              <Link href="/" className="flex items-center gap-2 font-display text-lg font-bold tracking-wider">
                <Emblema />
                <span>
                  RAIO-X <span className="text-gold">COACH</span>
                </span>
              </Link>
              <div className="flex items-center gap-3">
                {/* O menu lê a rota atual; com Cache Components isso fica dentro de um Suspense. */}
                <Suspense fallback={<span className="text-sm text-muted">Carregando…</span>}>
                  <AccountMenu />
                </Suspense>
                <ThemeToggle />
              </div>
            </div>
          </header>
          <main className="mx-auto w-full max-w-5xl flex-1 px-4 py-8">{children}</main>
          <footer className="border-t border-border px-4 py-4 text-center text-xs text-muted">
            Projeto não afiliado à Valve. Dota 2 é marca registrada da Valve Corporation. Imagens de heróis, itens e
            medalhas © Valve Corporation. Imagens do DotA original © Blizzard Entertainment. Dados de partidas da
            OpenDota.{" "}
            <Link href="/privacidade" className="underline hover:text-foreground">
              Privacidade
            </Link>{" "}
            ·{" "}
            <Link href="/termos" className="underline hover:text-foreground">
              Termos de uso
            </Link>{" "}
            ·{" "}
            <Link href="/fale-conosco" className="underline hover:text-foreground">
              Fale conosco
            </Link>
            <VendedorRodape />
          </footer>
          <Medicao />
        </Providers>
      </body>
    </html>
  );
}
