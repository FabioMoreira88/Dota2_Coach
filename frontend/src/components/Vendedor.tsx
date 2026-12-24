"use client";

import { useVendedor } from "@/lib/vendedor";

function Email({ email }: { email: string }) {
  return (
    <a href={`mailto:${email}`} className="text-gold hover:underline">
      {email}
    </a>
  );
}

/** Linha do rodapé com quem vende: nome, CPF ou CNPJ e e-mail. Nada enquanto não estiver configurado. */
export function VendedorRodape() {
  const { data: v } = useVendedor();
  if (!v?.nome) {
    return null;
  }
  return (
    <p className="mt-1">
      Serviço oferecido por {v.nome}
      {v.documento ? `, ${v.documento.length > 14 ? "CNPJ" : "CPF"} ${v.documento}` : ""}
      {v.email ? (
        <>
          {" "}
          · <Email email={v.email} />
        </>
      ) : null}
    </p>
  );
}

/**
 * Fim de frase com o e-mail de contato, para as páginas de termos e privacidade. Sem e-mail configurado, mostra só
 * {@code semEmail} (o ponto final da frase, por exemplo).
 */
export function EmailContato({ antes, semEmail = "" }: { antes: string; semEmail?: string }) {
  const { data: v } = useVendedor();
  if (!v?.email) {
    return <>{semEmail}</>;
  }
  return (
    <>
      {" "}
      {antes} <Email email={v.email} />.
    </>
  );
}

/** Identificação de quem vende, para os termos de uso. */
export function VendedorTermos() {
  const { data: v } = useVendedor();
  if (!v?.nome) {
    return null;
  }
  return (
    <li>
      <strong>Quem oferece o serviço:</strong> {v.nome}
      {v.documento ? `, ${v.documento.length > 14 ? "CNPJ" : "CPF"} ${v.documento}` : ""}
      {v.email ? (
        <>
          , e-mail <Email email={v.email} />
        </>
      ) : null}
      .
    </li>
  );
}
