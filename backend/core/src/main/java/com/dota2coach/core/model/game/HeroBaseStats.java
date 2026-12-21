package com.dota2coach.core.model.game;

/** Atributos do herói no nível 1 e quanto cada atributo cresce por nível. */
public record HeroBaseStats(
        double strBase, double strGain, double agiBase, double agiGain, double intBase, double intGain,
        double damageMin, double damageMax, double attackRate, double attackRange, double projectileSpeed,
        double armor, double magicResistance, double moveSpeed, double turnRate, double visionDay,
        double visionNight, double maxHealth, double healthRegen, double maxMana, double manaRegen) {}
