-- Direito de arrependimento: quando a assinatura foi reembolsada (cancelada nos 7 primeiros dias).

alter table assinatura add column reembolsada_em timestamp with time zone;
