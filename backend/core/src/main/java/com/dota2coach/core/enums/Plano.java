package com.dota2coach.core.enums;

/** Plano da conta. Quem não tem assinatura válida fica no Grátis. */
public enum Plano {
    GRATIS("Grátis"),
    PRO("Pro"),
    /** Os primeiros assinantes, com preço menor; libera o mesmo que o Pro. */
    FUNDADOR("Fundador");

    private final String nome;

    Plano(String nome) {
        this.nome = nome;
    }

    /** Nome para mostrar ao jogador. */
    public String nome() {
        return nome;
    }
}
