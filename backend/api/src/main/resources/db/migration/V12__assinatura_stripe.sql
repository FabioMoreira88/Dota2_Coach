-- Cobrança pela Stripe: o cliente na Stripe (para abrir o portal de gerenciamento) e se a assinatura é mensal ou anual.

alter table assinatura add column cliente_externo varchar(100);
alter table assinatura add column periodicidade varchar(10);

create index ix_assinatura_cliente_externo on assinatura (cliente_externo);
