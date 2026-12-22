-- De onde veio quem assinou: o código do link de indicação ou da campanha (?ref= ou utm_source).

alter table assinatura add column origem varchar(40);
