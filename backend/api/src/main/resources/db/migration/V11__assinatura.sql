-- Assinatura paga de cada conta (uma linha por conta). Sem linha, a conta está no plano Grátis.

create table assinatura (
    account_id            bigint                   primary key,
    plano                 varchar(20)              not null,
    status                varchar(30)              not null,
    provedor              varchar(20)              not null,
    id_externo            varchar(100),
    inicio                timestamp with time zone not null,
    fim_periodo           timestamp with time zone,
    renovacao_automatica  boolean                  not null,
    cancelada_em          timestamp with time zone,
    atualizada_em         timestamp with time zone not null
);

create index ix_assinatura_id_externo on assinatura (id_externo);
