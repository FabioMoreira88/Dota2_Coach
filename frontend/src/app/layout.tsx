import type { Metadata } from "next";
import Link from "next/link";
import { AccountMenu } from "@/components/AccountMenu";
import "./globals.css";
import { Providers } from "./providers";

export const metadata: Metadata = {
  title: "Dota 2 Coach",
  description: "Análise do seu histórico de Dota 2 depois do jogo, com focos de melhoria e evolução.",
};

export default function RootLayout({ children }: LayoutProps<"/">) {
  return (
    <html lang="pt-BR" className="h-full antialiased">
      <body className="flex min-h-full flex-col">
        <Providers>
          <header className="border-b border-border">
            <div className="mx-auto flex max-w-5xl items-center justify-between px-4 py-3">
              <Link href="/" className="font-semibold">
                Dota 2 Coach
              </Link>
              <AccountMenu />
            </div>
          </header>
          <main className="mx-auto w-full max-w-5xl flex-1 px-4 py-8">{children}</main>
          <footer className="border-t border-border px-4 py-4 text-center text-xs text-muted">
            Projeto não afiliado à Valve. Dota 2 é marca registrada da Valve Corporation.
          </footer>
        </Providers>
      </body>
    </html>
  );
}
