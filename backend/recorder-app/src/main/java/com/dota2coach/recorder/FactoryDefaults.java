package com.dota2coach.recorder;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/** Endereços de fábrica, gravados no jar ao empacotar ({@code gravador-padrao.properties}). */
final class FactoryDefaults {

    private static final Properties VALUES = load();

    private FactoryDefaults() {}

    static String get(String key, String fallback) {
        String value = VALUES.getProperty(key, "").strip();
        // Sem filtro do Maven (ex.: rodando pela IDE), o valor fica como @...@.
        if (value.isEmpty() || value.startsWith("@")) {
            return fallback;
        }
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }

    private static Properties load() {
        Properties props = new Properties();
        try (InputStream in = FactoryDefaults.class.getResourceAsStream("/gravador-padrao.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException e) {
            // Sem o arquivo, valem os endereços locais.
        }
        return props;
    }
}
