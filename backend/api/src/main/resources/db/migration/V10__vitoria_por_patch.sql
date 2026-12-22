-- Escolhas e vitórias públicas de cada herói, guardadas por patch, para mostrar quem subiu e quem caiu quando o
-- patch muda. Cada linha é sobrescrita com os números mais recentes enquanto o patch está em vigor.

create table hero_patch_stats (
    patch       varchar(16)              not null,
    hero_id     integer                  not null,
    picks       bigint                   not null,
    wins        bigint                   not null,
    updated_at  timestamp with time zone not null,
    primary key (patch, hero_id)
);
