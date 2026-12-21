package com.dota2coach.collector.support;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Limpa os textos do datafeed da Valve: troca as variáveis ({@code %duration%}, {@code {s:bonus_damage}}) pelos
 * valores, quebra de linha no lugar de {@code <br>} e tira o resto da marcação.
 */
public final class DatafeedText {

    private static final Pattern PERCENT_VAR = Pattern.compile("%([A-Za-z0-9_]+)%");
    private static final Pattern BRACE_VAR = Pattern.compile("\\{s:([A-Za-z0-9_]+)}");
    private static final Pattern BREAK = Pattern.compile("(?i)<br\\s*/?>");
    private static final Pattern TAG = Pattern.compile("<[^>]+>");
    private static final Pattern H1 = Pattern.compile("(?is)<h1>(.*?)</h1>");
    private static final Pattern BLANK_LINES = Pattern.compile("\\n{3,}");

    private DatafeedText() {}

    /** Um trecho do texto de um item: título (ex.: "Ativa: Avatar") e o texto dele. */
    public record Section(String title, String text) {}

    /** Valores por nível no formato do jogo: "9 / 8 / 7", ou um só quando todos são iguais. */
    public static String levels(List<Double> values) {
        if (values == null || values.isEmpty()) {
            return "";
        }
        if (values.stream().distinct().count() == 1) {
            return number(values.get(0));
        }
        return String.join(" / ", values.stream().map(DatafeedText::number).toList());
    }

    /** Número sem casas sobrando: 9.0 vira "9", 0.30000001 vira "0.3". */
    public static String number(double value) {
        BigDecimal rounded = BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros();
        return rounded.scale() < 0 ? rounded.setScale(0).toPlainString() : rounded.toPlainString();
    }

    /** Texto limpo, com as variáveis trocadas pelos valores; nulo vira vazio. */
    public static String clean(String raw, Map<String, String> values) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        String text = replace(BRACE_VAR, raw, values);
        text = replace(PERCENT_VAR, text, values);
        text = text.replace("%%", "%");
        text = BREAK.matcher(text).replaceAll("\n");
        text = TAG.matcher(text).replaceAll("");
        text = text.replace("&nbsp;", " ").replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">");
        text = BLANK_LINES.matcher(text).replaceAll("\n\n");
        return text.lines().map(String::strip).reduce((a, b) -> a + "\n" + b).orElse("").strip();
    }

    /**
     * Separa o texto pelos títulos {@code <h1>} (como "Ativa: Avatar" e "Passiva: ..."). O que vem antes do
     * primeiro título fica num trecho sem título.
     */
    public static List<Section> sections(String raw, Map<String, String> values) {
        List<Section> sections = new ArrayList<>();
        if (raw == null || raw.isBlank()) {
            return sections;
        }
        Matcher m = H1.matcher(raw);
        int last = 0;
        String title = null;
        while (m.find()) {
            add(sections, title, raw.substring(last, m.start()), values);
            title = clean(m.group(1), values);
            last = m.end();
        }
        add(sections, title, raw.substring(last), values);
        return sections;
    }

    private static void add(List<Section> sections, String title, String raw, Map<String, String> values) {
        String text = clean(raw, values);
        if (!text.isEmpty() || title != null) {
            sections.add(new Section(title, text));
        }
    }

    private static String replace(Pattern pattern, String text, Map<String, String> values) {
        Matcher m = pattern.matcher(text);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            String value = values.get(m.group(1));
            if (value == null) {
                value = values.get(m.group(1).toLowerCase(java.util.Locale.ROOT));
            }
            m.appendReplacement(out, Matcher.quoteReplacement(value == null ? m.group() : value));
        }
        m.appendTail(out);
        return out.toString();
    }
}
