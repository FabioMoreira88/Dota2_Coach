package com.dota2coach.analysis.report;

import com.dota2coach.analysis.evolution.AreaTrend;
import com.dota2coach.analysis.evolution.FocusGoalCheck;
import com.dota2coach.analysis.evolution.XRayEvolution;
import com.dota2coach.analysis.metric.ProfileXRay;
import com.dota2coach.analysis.metric.ProfileXRay.DeathPhase;
import com.dota2coach.analysis.metric.ProfileXRay.HeroBenchmarkLine;
import com.dota2coach.analysis.metric.ProfileXRay.HeroLaning;
import com.dota2coach.analysis.metric.ProfileXRay.ItemTiming;
import com.dota2coach.analysis.metric.ProfileXRay.MatchDetails;
import com.dota2coach.analysis.metric.ProfileXRay.HeroItems;
import com.dota2coach.analysis.metric.ProfileXRay.MetricComparison;
import com.dota2coach.analysis.metric.ProfileXRay.HeroLine;
import com.dota2coach.analysis.metric.ProfileXRay.ItemUse;
import com.dota2coach.analysis.metric.ProfileXRay.LaneLine;
import com.dota2coach.analysis.metric.ProfileXRay.StatBlock;
import com.dota2coach.analysis.metric.WinLoss;
import com.dota2coach.analysis.metric.XRayCalculator;
import com.dota2coach.core.enums.BenchmarkMetric;
import com.dota2coach.core.enums.RankBracket;
import java.text.NumberFormat;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.ToDoubleFunction;
import java.util.stream.Collectors;

/** Gera o relatório do Raio-X em Markdown, em português. */
public class XRayMarkdownRenderer {

    private static final Locale PT_BR = Locale.of("pt", "BR");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final ZoneId zone;

    public XRayMarkdownRenderer(ZoneId zone) {
        this.zone = zone;
    }

    public String render(ProfileXRay x) {
        return render(x, null);
    }

    /**
     * @param evolution comparação com o Raio-X anterior da conta, ou nulo no primeiro Raio-X
     */
    public String render(ProfileXRay x, XRayEvolution evolution) {
        return render(x, evolution, List.of());
    }

    /**
     * @param goals metas do diagnóstico anterior conferidas com este Raio-X; vazio quando não há
     */
    public String render(ProfileXRay x, XRayEvolution evolution, List<FocusGoalCheck> goals) {
        return render(x, evolution, goals, List.of());
    }

    /**
     * @param areaTrends notas por área das partidas comentadas; vazio quando não há
     */
    public String render(ProfileXRay x, XRayEvolution evolution, List<FocusGoalCheck> goals,
            List<AreaTrend> areaTrends) {
        StringBuilder md = new StringBuilder();
        header(md, x);
        evolution(md, x, evolution);
        FocusGoalMarkdown.xRay(md, goals);
        AreaTrendMarkdown.render(md, "Notas por área das partidas revisadas",
                "Notas de 0 a 10 que o coach deu nas partidas que você revisou (5 é uma partida comum para você).",
                areaTrends);
        overview(md, x);
        heroes(md, x);
        lanes(md, x);
        fundamentals(md, x);
        benchmarks(md, x);
        items(md, x);
        details(md, x);
        patterns(md, x);
        meta(md, x);
        dotabuffCheck(md, x);
        return md.toString();
    }

    private void header(StringBuilder md, ProfileXRay x) {
        md.append("# Raio-X de ").append(escape(x.playerName())).append("\n\n");
        md.append("- **Gerado em:** ").append(dateTime(x.collectedAt())).append('\n');
        md.append("- **Medalha:** ").append(medal(x.rankTier())).append('\n');
        md.append("- **Posição principal (informada pelo jogador):** ")
                .append(x.mainPosition() == null ? "não informada" : x.mainPosition().label()).append('\n');
        md.append("- **Fonte:** OpenDota, partidas \"significativas\" (sem Turbo e modos de evento)\n");
        md.append("- **Recorte recente:** últimas ").append(x.recentWindow()).append(" partidas\n\n");
    }

    private void evolution(StringBuilder md, ProfileXRay x, XRayEvolution e) {
        if (e == null) {
            return;
        }
        if (e.sinceDiagnosis()) {
            md.append("## Evolução desde o último Raio-X com diagnóstico\n\n");
            md.append("Comparação com o Raio-X de ").append(date(e.previousAt()))
                    .append(", o último que teve diagnóstico do coach, para medir o que mudou desde os focos dele. ");
        } else {
            md.append("## Evolução desde o último Raio-X\n\n");
            md.append("Comparação com o Raio-X de ").append(date(e.previousAt())).append(". ");
        }
        if (e.newMatches() == 0) {
            md.append("Nenhuma partida nova desde então, então os números quase não mudam.\n\n");
        } else {
            md.append(matches(e.newMatches())).append(e.newMatches() == 1 ? " nova" : " novas").append(" desde então");
            if (e.newMatches() < e.recentWindow()) {
                md.append("; as outras ").append(e.recentWindow() - e.newMatches())
                        .append(" do recorte recente já estavam no Raio-X anterior, então a mudança aparece aos poucos");
            }
            md.append(".\n\n");
        }
        if (e.previousPosition() != x.mainPosition()) {
            md.append("A posição informada mudou de ")
                    .append(e.previousPosition() == null ? "não informada" : e.previousPosition().label())
                    .append(" para ").append(x.mainPosition() == null ? "não informada" : x.mainPosition().label())
                    .append(", então parte da diferença vem da troca de posição.\n\n");
        }
        md.append("Uma métrica conta como igual quando a diferença fica dentro de 5% do valor anterior.\n\n");
        String group = null;
        for (XRayEvolution.Change c : e.changes()) {
            if (!c.group().equals(group)) {
                if (group != null) {
                    md.append('\n');
                }
                group = c.group();
                md.append("**").append(escape(group)).append("**\n\n");
                md.append("| Métrica | Antes | Agora | Variação | Resultado |\n|---|---:|---:|---:|---|\n");
            }
            md.append("| ").append(escape(c.label()))
                    .append(" | ").append(evolutionValue(c.before(), c.format()))
                    .append(" | ").append(evolutionValue(c.after(), c.format()))
                    .append(" | ").append(c.before() == null || c.after() == null ? "—"
                            : evolutionDelta(c.after() - c.before(), c.format()))
                    .append(" | ").append(c.trend().label()).append(" |\n");
        }
        md.append('\n');
    }

    private static String evolutionValue(Double value, XRayEvolution.Format format) {
        if (value == null) {
            return "—";
        }
        return switch (format) {
            case PERCENT -> pct(value);
            case SECONDS -> minutesSeconds(value);
            case DECIMAL -> small(value);
        };
    }

    /** Uma casa decimal, ou duas abaixo de 1 (ex.: mortes por minuto), para a diferença não sumir no arredondamento. */
    private static String small(double value) {
        if (Math.abs(value) >= 1) {
            return dec(value);
        }
        NumberFormat f = NumberFormat.getNumberInstance(PT_BR);
        f.setMinimumFractionDigits(2);
        f.setMaximumFractionDigits(2);
        return f.format(value);
    }

    private static String evolutionDelta(double delta, XRayEvolution.Format format) {
        return switch (format) {
            case PERCENT -> signedPoints(delta);
            case SECONDS -> (delta < 0 ? "-" : "+") + minutesSeconds(Math.abs(delta));
            case DECIMAL -> (delta > 0 ? "+" : "") + small(delta);
        };
    }

    private static String minutesSeconds(double seconds) {
        long s = Math.round(seconds);
        return s / 60 + ":" + String.format("%02d", s % 60);
    }

    /** Mínimo de partidas contra um herói para ele entrar em "contra quem você mais perde/vence". */
    static final int MIN_VERSUS_GAMES = 5;
    static final int VERSUS_LINES = 5;

    private void patterns(StringBuilder md, ProfileXRay x) {
        ProfileXRay.Patterns p = x.patterns();
        if (p == null || p.matches() == 0) {
            return;
        }
        md.append("## Seus padrões (últimas ").append(p.matches()).append(" partidas)\n\n");
        md.append("Recortes das mesmas partidas recentes. Com poucas partidas num recorte, a diferença pode ser ")
                .append("acaso: olhe a coluna de partidas antes de concluir.\n\n");

        List<ProfileXRay.VersusLine> eligible = p.versus().stream()
                .filter(v -> v.games() >= MIN_VERSUS_GAMES).toList();
        if (!eligible.isEmpty()) {
            md.append("### Contra quais heróis\n\n");
            md.append("Sua vitória quando o herói estava no time adversário, jogando você qualquer herói (")
                    .append(MIN_VERSUS_GAMES).append(" partidas ou mais contra ele). Sua média no recorte: ")
                    .append(pct(x.overview().recent().winRate())).append(".\n\n");
            md.append("| Herói adversário | Partidas contra | Sua vitória | |\n|---|---:|---:|---|\n");
            List<ProfileXRay.VersusLine> worst = eligible.stream()
                    .sorted(java.util.Comparator.comparingDouble(ProfileXRay.VersusLine::winRate)
                            .thenComparing(java.util.Comparator.comparingInt(ProfileXRay.VersusLine::games)
                                    .reversed()))
                    .limit(VERSUS_LINES).toList();
            List<ProfileXRay.VersusLine> best = eligible.stream()
                    .filter(v -> !worst.contains(v))
                    .sorted(java.util.Comparator.comparingDouble(ProfileXRay.VersusLine::winRate).reversed()
                            .thenComparing(java.util.Comparator.comparingInt(ProfileXRay.VersusLine::games)
                                    .reversed()))
                    .limit(3).toList();
            for (ProfileXRay.VersusLine v : worst) {
                versusRow(md, v, "mais perde");
            }
            for (ProfileXRay.VersusLine v : best) {
                versusRow(md, v, "mais vence");
            }
            md.append('\n');
        }

        bucketTable(md, "Por duração da partida", "Duração", p.byDuration());

        md.append("### Depois de vencer ou perder\n\n");
        md.append("Partidas começadas até ").append(SESSION_GAP_MINUTES)
                .append(" min depois do fim da anterior contam como a mesma sessão.\n\n");
        md.append("| Partida anterior na sessão | Partidas | Vitória |\n|---|---:|---:|\n");
        md.append("| vitória | ").append(p.afterWin().games()).append(" | ")
                .append(p.afterWin().games() == 0 ? "—" : pct(p.afterWin().winRate())).append(" |\n");
        md.append("| derrota | ").append(p.afterLoss().games()).append(" | ")
                .append(p.afterLoss().games() == 0 ? "—" : pct(p.afterLoss().winRate())).append(" |\n\n");

        bucketTable(md, "Ordem na sessão", "Partida", p.bySessionGame());
        bucketTable(md, "Horário de início", "Horário", p.byPeriod());
    }

    /** Igual a PatternCalculator.SESSION_GAP. */
    private static final int SESSION_GAP_MINUTES = 60;

    private static void versusRow(StringBuilder md, ProfileXRay.VersusLine v, String note) {
        md.append("| ").append(escape(v.heroName())).append(" | ").append(v.games()).append(" | ")
                .append(pct(v.winRate())).append(" | ").append(note).append(" |\n");
    }

    private static void bucketTable(StringBuilder md, String title, String column,
            List<ProfileXRay.PatternBucket> buckets) {
        if (buckets.stream().allMatch(b -> b.result().games() == 0)) {
            return;
        }
        md.append("### ").append(title).append("\n\n");
        md.append("| ").append(column).append(" | Partidas | Vitória | Mortes por partida |\n|---|---:|---:|---:|\n");
        for (ProfileXRay.PatternBucket b : buckets) {
            md.append("| ").append(b.label()).append(" | ").append(b.result().games()).append(" | ")
                    .append(b.result().games() == 0 ? "—" : pct(b.result().winRate())).append(" | ")
                    .append(b.result().games() == 0 ? "—" : dec(b.deathsPerMatch())).append(" |\n");
        }
        md.append('\n');
    }

    private void overview(StringBuilder md, ProfileXRay x) {
        var o = x.overview();
        md.append("## Visão geral\n\n");
        md.append("| | Todas | Últimas ").append(x.recentWindow()).append(" |\n|---|---:|---:|\n");
        md.append("| Partidas | ").append(o.allTime().games()).append(" | ").append(o.recent().games()).append(" |\n");
        md.append("| Vitórias | ").append(o.allTime().wins()).append(" | ").append(o.recent().wins()).append(" |\n");
        md.append("| Taxa de vitória | ").append(pct(o.allTime().winRate())).append(" | ")
                .append(pct(o.recent().winRate())).append(" |\n\n");
        md.append("Nas últimas ").append(o.recent().games()).append(" partidas: ")
                .append(o.rankedRecent()).append(" ranqueadas, ")
                .append(o.partyRecent()).append(" em grupo e ")
                .append(o.abandonedRecent()).append(o.abandonedRecent() == 1 ? " abandono. " : " abandonos. ")
                .append(matches(o.last30Days())).append(" nos últimos 30 dias.");
        if (o.firstMatch() != null) {
            md.append(" Histórico de ").append(date(o.firstMatch())).append(" a ").append(date(o.lastMatch()))
                    .append('.');
        }
        md.append("\n\n");
    }

    private void heroes(StringBuilder md, ProfileXRay x) {
        md.append("## Heróis (últimas ").append(x.recentWindow()).append(")\n\n");
        md.append("Pool: **").append(x.heroPoolSize()).append(" heróis** com ")
                .append(XRayCalculator.POOL_MIN_GAMES).append(" ou mais partidas no recorte.\n\n");
        if (x.heroes().isEmpty()) {
            md.append("_Sem partidas no recorte._\n\n");
            return;
        }
        md.append("| Herói | Partidas | Vitória | KDA | GPM | XPM | Histórico | Vitória do herói na faixa | Presença na faixa |\n");
        md.append("|---|---:|---:|---:|---:|---:|---:|---:|---:|\n");
        for (HeroLine h : x.heroes()) {
            md.append("| ").append(escape(h.name()))
                    .append(" | ").append(h.recent().games())
                    .append(" | ").append(pct(h.recent().winRate()))
                    .append(" | ").append(dec(h.kda()))
                    .append(" | ").append(whole(h.goldPerMin()))
                    .append(" | ").append(whole(h.xpPerMin()))
                    .append(" | ").append(h.allTime().games()).append(" (").append(pct(h.allTime().winRate())).append(')')
                    .append(" | ").append(h.bracketWinRate() == null ? "—" : pct(h.bracketWinRate()))
                    .append(" | ").append(h.bracketPickRate() == null ? "—" : pct(h.bracketPickRate()))
                    .append(" |\n");
        }
        md.append('\n');
    }

    private void lanes(StringBuilder md, ProfileXRay x) {
        md.append("## Rotas\n\n");
        md.append("Rota conhecida em ").append(pct(x.laneCoverage()))
                .append(" das partidas recentes (só aparece quando o replay foi analisado).\n\n");
        if (x.lanes().isEmpty()) {
            md.append("_Nenhuma partida recente com replay analisado. Rode de novo depois que a OpenDota terminar as análises pedidas._\n\n");
            return;
        }
        md.append("| Rota | Partidas | Vitória |\n|---|---:|---:|\n");
        for (LaneLine l : x.lanes()) {
            md.append("| ").append(l.lane().label()).append(" | ").append(l.result().games())
                    .append(" | ").append(pct(l.result().winRate())).append(" |\n");
        }
        md.append('\n');
    }

    private void fundamentals(StringBuilder md, ProfileXRay x) {
        StatBlock latest = x.fundamentals().latest();
        StatBlock previous = x.fundamentals().previous();
        md.append("## Fundamentos\n\n");
        md.append("| Métrica | Últimas ").append(latest.matches()).append(" | ")
                .append(previous.matches()).append(" anteriores | Variação |\n|---|---:|---:|---:|\n");
        row(md, "Taxa de vitória", latest, previous, StatBlock::winRate, true);
        row(md, "Ouro por minuto", latest, previous, StatBlock::goldPerMin, false);
        row(md, "XP por minuto", latest, previous, StatBlock::xpPerMin, false);
        row(md, "Last hits por minuto", latest, previous, StatBlock::lastHitsPerMin, false);
        row(md, "Mortes por partida", latest, previous, StatBlock::deaths, false);
        row(md, "KDA", latest, previous, StatBlock::kda, false);
        row(md, "Dano em heróis por minuto", latest, previous, StatBlock::heroDamagePerMin, false);
        row(md, "Duração média (min)", latest, previous, StatBlock::durationMinutes, false);
        md.append('\n');
    }

    private void row(StringBuilder md, String label, StatBlock latest, StatBlock previous,
            ToDoubleFunction<StatBlock> value, boolean percent) {
        double a = value.applyAsDouble(latest);
        double b = value.applyAsDouble(previous);
        md.append("| ").append(label)
                .append(" | ").append(percent ? pct(a) : dec(a))
                .append(" | ").append(previous.matches() == 0 ? "—" : percent ? pct(b) : dec(b))
                .append(" | ").append(previous.matches() == 0 || latest.matches() == 0 ? "—"
                        : percent ? signedPoints(a - b) : signed(a - b))
                .append(" |\n");
    }

    private void benchmarks(StringBuilder md, ProfileXRay x) {
        md.append("## Comparação com outros jogadores do herói\n\n");
        if (x.benchmarks().isEmpty()) {
            md.append("_Sem dados de comparação para os heróis mais jogados._\n\n");
            return;
        }
        md.append("Sua média nas partidas recentes com o herói e, entre parênteses, o percentil dela entre as partidas ")
                .append("públicas desse herói na OpenDota (todas as faixas e posições). p50 é a mediana; p80 quer dizer ")
                .append("acima de 80% das partidas. Em mortes, percentil alto é ruim: você morre mais que a maioria.\n\n");
        md.append("| Herói | Partidas |");
        for (BenchmarkMetric metric : BenchmarkMetric.values()) {
            md.append(' ').append(metric.label()).append(" |");
        }
        md.append("\n|---|---:|");
        md.append("---:|".repeat(BenchmarkMetric.values().length)).append('\n');
        for (HeroBenchmarkLine line : x.benchmarks()) {
            md.append("| ").append(escape(line.name())).append(" | ").append(line.games()).append(" |");
            for (BenchmarkMetric metric : BenchmarkMetric.values()) {
                MetricComparison c = line.metrics().get(metric);
                md.append(' ').append(c == null ? "—" : metricValue(metric, c.playerValue()) + " ("
                        + percentile(c.percentile()) + ")").append(" |");
            }
            md.append('\n');
        }
        md.append('\n');
    }

    private static String metricValue(BenchmarkMetric metric, double value) {
        return switch (metric) {
            case GOLD_PER_MIN, XP_PER_MIN, HERO_DAMAGE_PER_MIN -> whole(value);
            case LAST_HITS_PER_MIN -> dec(value);
            case DEATHS_PER_MIN -> twoDecimals(value);
        };
    }

    static String percentile(double fraction) {
        if (fraction <= 0.0) {
            return "abaixo de p10";
        }
        if (fraction >= 1.0) {
            return "acima de p99";
        }
        return "p" + Math.round(fraction * 100);
    }

    private static String twoDecimals(double value) {
        NumberFormat f = NumberFormat.getNumberInstance(PT_BR);
        f.setMinimumFractionDigits(2);
        f.setMaximumFractionDigits(2);
        return f.format(value);
    }

    private void items(StringBuilder md, ProfileXRay x) {
        md.append("## Itens\n\n");
        if (x.items().isEmpty()) {
            md.append("_Sem partidas com itens suficientes nos heróis mais jogados._\n\n");
            return;
        }
        md.append("Itens do inventário final que custam ").append(XRayCalculator.CORE_ITEM_MIN_COST)
                .append(" de ouro ou mais, comparados com os mais comprados no herói por todos os jogadores.\n\n");
        for (HeroItems hi : x.items()) {
            md.append("### ").append(escape(hi.heroName())).append("\n\n");
            md.append("- **Partidas analisadas:** ").append(hi.matchesWithItems()).append('\n');
            md.append("- **Aderência:** ").append(pct(hi.adherence()))
                    .append(" dos seus itens principais estão entre os populares do herói\n");
            md.append("- **Seus itens mais frequentes:** ").append(hi.playerTop().stream()
                    .map(XRayMarkdownRenderer::itemUse).collect(Collectors.joining(", "))).append('\n');
            md.append("- **Populares no herói:** ").append(hi.metaTop().isEmpty() ? "—"
                    : String.join(", ", hi.metaTop())).append('\n');
            md.append("- **Populares que você quase não termina com:** ")
                    .append(hi.missingMeta().isEmpty() ? "nenhum" : String.join(", ", hi.missingMeta()))
                    .append("\n\n");
        }
    }

    private void details(StringBuilder md, ProfileXRay x) {
        MatchDetails d = x.details();
        md.append("## Partidas com replay analisado\n\n");
        if (d.analyzedMatches() == 0) {
            md.append("_Nenhuma partida recente com replay analisado. Rode de novo uns 15 minutos depois do primeiro Raio-X._\n\n");
            return;
        }
        md.append("Detalhes de ").append(matches(d.analyzedMatches())).append(" recentes que a OpenDota analisou.\n\n");

        md.append("### Fase de rotas\n\n");
        md.append("- **Last hits aos 10 min:** ").append(d.lastHitsAt10() == null ? "—" : dec(d.lastHitsAt10()))
                .append(" em média\n");
        md.append("- **Denies aos 10 min:** ").append(d.deniesAt10() == null ? "—" : dec(d.deniesAt10()))
                .append(" em média\n\n");
        if (!d.laningByHero().isEmpty()) {
            md.append("| Herói | Partidas | Last hits aos 10 min |\n|---|---:|---:|\n");
            for (HeroLaning h : d.laningByHero()) {
                md.append("| ").append(escape(h.heroName())).append(" | ").append(h.matches()).append(" | ")
                        .append(dec(h.lastHitsAt10())).append(" |\n");
            }
            md.append('\n');
        }

        md.append("### Quando você morre\n\n");
        md.append("Tempo morto: ").append(dec(d.secondsDeadPerMatch() / 60.0)).append(" min por partida, em média.\n\n");
        md.append("| Fase | Mortes por partida | % das mortes |\n|---|---:|---:|\n");
        for (DeathPhase p : d.deathsByPhase()) {
            md.append("| ").append(p.label()).append(" | ").append(dec(p.deathsPerMatch())).append(" | ")
                    .append(pct(p.share())).append(" |\n");
        }
        md.append('\n');

        md.append("### Tempo dos itens principais\n\n");
        if (d.itemTimings().isEmpty()) {
            md.append("_Poucas partidas analisadas por herói (mínimo de 3)._\n\n");
            return;
        }
        md.append("Mediana do minuto da primeira compra, por herói.\n\n");
        md.append("| Herói | Item | Partidas | Minuto (mediana) |\n|---|---|---:|---:|\n");
        for (ItemTiming t : d.itemTimings()) {
            md.append("| ").append(escape(t.heroName())).append(" | ").append(escape(t.itemName())).append(" | ")
                    .append(t.matches()).append(" | ").append(dec(t.medianMinute())).append(" |\n");
        }
        md.append('\n');
    }

    private static String itemUse(ItemUse use) {
        return escape(use.name()) + " (" + use.matches() + (use.meta() ? ", popular" : "") + ")";
    }

    private void meta(StringBuilder md, ProfileXRay x) {
        ProfileXRay.PatchMetaView pm = x.patchMeta();
        md.append(pm == null || pm.patch() == null ? "## Meta\n\n" : "## Meta do patch " + escape(pm.patch())
                + (pm.patchSince() == null ? "" : " (desde " + date(pm.patchSince()) + ")") + "\n\n");
        String faixa = x.bracket() == null ? "em todas as faixas (você está sem medalha)"
                : "na faixa " + x.bracket().label();
        md.append(pct(x.shareOnWinningMetaHeroes()))
                .append(" das suas partidas recentes foram com heróis que vencem 50% ou mais ")
                .append(faixa).append(".\n\n");
        if (pm == null) {
            return;
        }
        String faixaCurta = x.bracket() == null ? "todas as faixas" : "faixa " + x.bracket().label();
        boolean laneColumn = pm.lane() != null && pm.laneData();
        String laneName = pm.lane() == null ? "" : switch (pm.lane()) {
            case SAFE_LANE -> "rota segura";
            case MID_LANE -> "rota do meio";
            case OFF_LANE -> "rota difícil";
            default -> pm.lane().label().toLowerCase(PT_BR);
        };
        if (!pm.topForPosition().isEmpty()) {
            md.append("### Heróis mais fortes ")
                    .append(x.mainPosition() == null ? "no patch" : "para a sua posição (" + x.mainPosition().label() + ")")
                    .append(" na ").append(faixaCurta).append("\n\n");
            md.append("Vitória e presença (fração das partidas em que o herói aparece) em partidas públicas recentes")
                    .append(" da sua faixa; só heróis em 3% ou mais das partidas.");
            if (laneColumn) {
                md.append(" A vitória na rota vem de partidas públicas com replay analisado em que o herói jogou na ")
                        .append(laneName).append('.');
            } else if (x.mainPosition() != null && !x.mainPosition().core()) {
                md.append(" Para suportes, entram os heróis com a função oficial Support.");
            }
            md.append("\n\n");
            md.append(laneColumn ? "| Herói | Vitória na faixa | Presença | Vitória na rota |\n|---|---:|---:|---:|\n"
                    : "| Herói | Vitória na faixa | Presença |\n|---|---:|---:|\n");
            for (ProfileXRay.MetaHero h : pm.topForPosition()) {
                md.append("| ").append(escape(h.name())).append(" | ").append(pct(h.bracketWinRate())).append(" | ")
                        .append(pct(h.bracketPickRate())).append(" |");
                if (laneColumn) {
                    md.append(' ').append(h.laneWinRate() == null ? "-" : pct(h.laneWinRate())).append(" |");
                }
                md.append('\n');
            }
            md.append('\n');
        }
        if (!pm.yourHeroes().isEmpty()) {
            md.append("### Seus heróis neste patch\n\n");
            if (pm.lane() != null) {
                md.append("Nas posições 1 a 3 ficam de fora os heróis que você costuma jogar em outra rota.\n\n");
            }
            md.append("| Herói | Suas partidas recentes | Sua vitória | Vitória na faixa | No patch |\n")
                    .append("|---|---:|---:|---:|---|\n");
            for (ProfileXRay.MetaHero h : pm.yourHeroes()) {
                md.append("| ").append(escape(h.name())).append(" | ").append(h.yourRecent().games()).append(" | ")
                        .append(pct(h.yourRecent().winRate())).append(" | ").append(pct(h.bracketWinRate()))
                        .append(" | ").append(metaStatus(h.bracketWinRate())).append(" |\n");
            }
            md.append('\n');
        }
        md.append("### Heróis para treinar no seu pool\n\n");
        if (x.mainPosition() == null) {
            md.append("Informe a sua posição principal para ver heróis sugeridos para ela.\n\n");
            return;
        }
        if (pm.suggestions().isEmpty()) {
            md.append("Nenhum herói da sua posição fora do seu pool vence 50% ou mais na sua faixa neste patch.\n\n");
            return;
        }
        md.append("Heróis da sua posição que você quase não jogou e que vão bem neste patch. São para treinar fora ")
                .append("das ranqueadas (partidas normais, bots ou demo) e ampliar o pool, não picks para o draft.\n\n");
        for (ProfileXRay.PoolSuggestion sg : pm.suggestions()) {
            md.append("- **").append(escape(sg.name())).append("**: vence ").append(pct(sg.bracketWinRate()))
                    .append(" na ").append(faixaCurta);
            if (laneColumn && sg.laneWinRate() != null) {
                md.append(" e ").append(pct(sg.laneWinRate())).append(" na rota");
            }
            if (sg.similarTo() != null) {
                md.append("; funções parecidas com ").append(escape(sg.similarTo()))
                        .append(", em que você vai bem");
            }
            for (ProfileXRay.CounterLine c : sg.counters()) {
                md.append("; bom contra ").append(escape(c.enemyName())).append(", que você enfrenta mal (")
                        .append(escape(c.enemyName())).append(" vence ").append(pct(c.enemyWinRate()))
                        .append(" em ").append(c.games()).append(" partidas contra ele)");
            }
            md.append(".\n");
        }
        md.append('\n');
    }

    static String metaStatus(double bracketWinRate) {
        if (bracketWinRate >= 0.52) {
            return "forte";
        }
        return bracketWinRate < 0.48 ? "fraco" : "na média";
    }

    private void dotabuffCheck(StringBuilder md, ProfileXRay x) {
        md.append("## Conferência com o Dotabuff\n\n");
        md.append("Compare com o seu perfil no Dotabuff. Pequenas diferenças são esperadas porque aqui ficam de fora Turbo e modos de evento.\n\n");
        WinLoss all = x.overview().allTime();
        md.append("- [ ] Total de partidas: ").append(all.games()).append(", taxa de vitória ")
                .append(pct(all.winRate())).append('\n');
        x.heroes().stream().limit(3).forEach(h -> md.append("- [ ] ").append(escape(h.name())).append(": ")
                .append(matches(h.allTime().games())).append(" no histórico, vitória ")
                .append(pct(h.allTime().winRate())).append('\n'));
        md.append('\n');
    }

    static String matches(int count) {
        return count + (count == 1 ? " partida" : " partidas");
    }

    static String medal(Integer rankTier) {
        return RankBracket.fromRankTier(rankTier)
                .map(b -> b == RankBracket.IMMORTAL ? b.label() : b.label() + " " + (rankTier % 10))
                .orElse("sem medalha");
    }

    private String date(Instant instant) {
        return DATE.format(instant.atZone(zone));
    }

    private String dateTime(Instant instant) {
        return DATE_TIME.format(instant.atZone(zone));
    }

    static String pct(double fraction) {
        NumberFormat f = NumberFormat.getNumberInstance(PT_BR);
        f.setMinimumFractionDigits(1);
        f.setMaximumFractionDigits(1);
        return f.format(fraction * 100) + "%";
    }

    static String dec(double value) {
        NumberFormat f = NumberFormat.getNumberInstance(PT_BR);
        f.setMinimumFractionDigits(1);
        f.setMaximumFractionDigits(1);
        return f.format(value);
    }

    private static String whole(double value) {
        return String.valueOf(Math.round(value));
    }

    private static String signed(double value) {
        return (value > 0 ? "+" : "") + dec(value);
    }

    private static String signedPoints(double fractionDelta) {
        return (fractionDelta > 0 ? "+" : "") + dec(fractionDelta * 100) + " p.p.";
    }

    /** Evita que nomes com | ou caracteres de Markdown quebrem as tabelas. */
    static String escape(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("\\", "\\\\").replace("|", "\\|").replace("*", "\\*").replace("_", "\\_")
                .replace("<", "&lt;").replace(">", "&gt;");
    }
}
