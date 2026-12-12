package com.dota2coach.analysis.metric;

import com.dota2coach.core.enums.BenchmarkMetric;
import com.dota2coach.core.enums.Lane;
import com.dota2coach.core.enums.Position;
import com.dota2coach.core.enums.RankBracket;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Resultado do Raio-X do perfil: números calculados, sem texto de recomendação.
 *
 * @param recentWindow quantas partidas recentes entram nos recortes "recentes"
 * @param heroPoolSize heróis com pelo menos {@link XRayCalculator#POOL_MIN_GAMES} partidas no recorte recente
 * @param mainPosition posição que o jogador informou, ou nulo se não informou
 * @param laneCoverage fração das partidas recentes com rota conhecida (replay analisado)
 * @param patterns padrões das partidas recentes; nulo em Raio-X salvos antes de existir
 */
public record ProfileXRay(
        String playerName,
        Integer rankTier,
        RankBracket bracket,
        Instant collectedAt,
        Position mainPosition,
        int recentWindow,
        Overview overview,
        List<HeroLine> heroes,
        int heroPoolSize,
        List<LaneLine> lanes,
        double laneCoverage,
        Fundamentals fundamentals,
        List<HeroBenchmarkLine> benchmarks,
        List<HeroItems> items,
        MatchDetails details,
        double shareOnWinningMetaHeroes,
        Patterns patterns,
        PatchMetaView patchMeta) {

    public ProfileXRay {
        heroes = List.copyOf(heroes);
        lanes = List.copyOf(lanes);
        benchmarks = List.copyOf(benchmarks);
        items = List.copyOf(items);
    }

    /**
     * Visão geral.
     *
     * @param allTime todas as partidas significativas que a OpenDota conhece
     * @param recent partidas do recorte recente
     * @param last30Days partidas nos últimos 30 dias
     */
    public record Overview(
            WinLoss allTime,
            WinLoss recent,
            int rankedRecent,
            int abandonedRecent,
            int partyRecent,
            int last30Days,
            Instant firstMatch,
            Instant lastMatch) {}

    /**
     * Desempenho com um herói.
     *
     * @param bracketWinRate taxa de vitória do herói na faixa do jogador (meta), ou nulo sem dados
     * @param bracketPickRate fração das partidas da faixa em que o herói aparece, ou nulo sem dados
     * @param mainLane rota em que o jogador mais jogou com o herói nas partidas recentes com replay analisado, ou
     *     nulo quando nenhuma tem a rota (e nos Raio-X antigos)
     */
    public record HeroLine(
            int heroId,
            String name,
            WinLoss recent,
            WinLoss allTime,
            double kda,
            double goldPerMin,
            double xpPerMin,
            Double bracketWinRate,
            Double bracketPickRate,
            Lane mainLane) {

        /** Se o herói conta no pool da posição; veja {@link PatchMetaCalculator#playedIn}. */
        public boolean playedIn(Position position) {
            return PatchMetaCalculator.playedIn(this, position);
        }
    }

    public record LaneLine(Lane lane, WinLoss result) {}


    /**
     * Médias do jogador com um herói nas partidas recentes, comparadas com todas as partidas públicas do herói.
     *
     * @param metrics só as métricas para as quais a OpenDota tem dados
     */
    public record HeroBenchmarkLine(int heroId, String name, int games, Map<BenchmarkMetric, MetricComparison> metrics) {

        public HeroBenchmarkLine {
            metrics = Map.copyOf(metrics);
        }
    }

    /**
     * @param playerValue média do jogador
     * @param percentile fração (0 a 1) das partidas públicas do herói com valor menor ou igual; 0 e 1 indicam fora
     *     da faixa publicada (abaixo de 10% ou acima de 99%)
     */
    public record MetricComparison(double playerValue, double percentile) {}

    /**
     * Números das partidas recentes com replay analisado.
     *
     * @param analyzedMatches partidas detalhadas
     * @param lastHitsAt10 média de last hits aos 10 minutos, ou nulo sem partidas que passaram dos 10 minutos
     * @param deniesAt10 média de denies aos 10 minutos, ou nulo
     * @param deathsByPhase mortes por fase da partida
     * @param secondsDeadPerMatch tempo morto médio por partida
     * @param itemTimings minuto da primeira compra dos itens principais, por herói
     */
    public record MatchDetails(
            int analyzedMatches,
            Double lastHitsAt10,
            Double deniesAt10,
            List<HeroLaning> laningByHero,
            List<DeathPhase> deathsByPhase,
            double secondsDeadPerMatch,
            List<ItemTiming> itemTimings) {

        public static final MatchDetails EMPTY = new MatchDetails(0, null, null, List.of(), List.of(), 0, List.of());

        public MatchDetails {
            laningByHero = List.copyOf(laningByHero);
            deathsByPhase = List.copyOf(deathsByPhase);
            itemTimings = List.copyOf(itemTimings);
        }
    }

    public record HeroLaning(String heroName, int matches, double lastHitsAt10) {}

    /**
     * @param label fase, ex.: "0 a 10 min"
     * @param deathsPerMatch mortes na fase divididas pelas partidas analisadas
     * @param share fração de todas as mortes que aconteceu nessa fase
     */
    public record DeathPhase(String label, double deathsPerMatch, double share) {}

    /**
     * @param matches partidas do herói em que o item foi comprado
     * @param medianMinute mediana do minuto da primeira compra
     */
    public record ItemTiming(String heroName, String itemName, int matches, double medianMinute) {}

    /** Médias das últimas partidas comparadas com as anteriores do recorte recente. */
    public record Fundamentals(StatBlock latest, StatBlock previous) {}

    public record StatBlock(
            int matches,
            double winRate,
            double goldPerMin,
            double xpPerMin,
            double lastHitsPerMin,
            double deaths,
            double kda,
            double heroDamagePerMin,
            double durationMinutes) {

        public static final StatBlock EMPTY = new StatBlock(0, 0, 0, 0, 0, 0, 0, 0, 0);
    }

    /**
     * Itens de um herói comparados com os mais comprados por todos (meta).
     *
     * @param adherence fração dos itens principais do jogador que estão entre os itens populares do herói
     * @param missingMeta itens populares do herói que o jogador quase nunca termina a partida com
     */
    public record HeroItems(
            int heroId,
            String heroName,
            int matchesWithItems,
            List<ItemUse> playerTop,
            List<String> metaTop,
            double adherence,
            List<String> missingMeta) {

        public HeroItems {
            playerTop = List.copyOf(playerTop);
            metaTop = List.copyOf(metaTop);
            missingMeta = List.copyOf(missingMeta);
        }
    }

    /** Item no inventário final: em quantas partidas apareceu e se está entre os populares do herói. */
    public record ItemUse(int itemId, String name, int matches, boolean meta) {}

    /**
     * Padrões das partidas recentes: contra quais heróis, em que duração, em que momento da sessão e em que horário
     * o jogador vence mais ou menos.
     *
     * @param matches partidas recentes consideradas
     * @param versus heróis enfrentados nas partidas recentes, do mais enfrentado para o menos
     * @param byDuration resultado por duração da partida
     * @param afterWin partidas jogadas logo depois de uma vitória, na mesma sessão
     * @param afterLoss partidas jogadas logo depois de uma derrota, na mesma sessão
     * @param bySessionGame resultado pela ordem da partida na sessão (1ª, 2ª, 3ª, 4ª ou mais)
     * @param byPeriod resultado pelo horário de início, no fuso do relatório
     */
    public record Patterns(
            int matches,
            List<VersusLine> versus,
            List<PatternBucket> byDuration,
            WinLoss afterWin,
            WinLoss afterLoss,
            List<PatternBucket> bySessionGame,
            List<PatternBucket> byPeriod) {

        public Patterns {
            versus = List.copyOf(versus);
            byDuration = List.copyOf(byDuration);
            bySessionGame = List.copyOf(bySessionGame);
            byPeriod = List.copyOf(byPeriod);
        }
    }

    /** Partidas recentes com o herói no time adversário e as vitórias do jogador nelas. */
    public record VersusLine(int heroId, String heroName, int games, int wins) {

        public double winRate() {
            return games == 0 ? 0 : wins / (double) games;
        }
    }

    /** Um recorte das partidas recentes, com o resultado e as mortes por partida. */
    public record PatternBucket(String label, WinLoss result, double deathsPerMatch) {}

    /**
     * Meta do patch para a posição informada e heróis para treinar no pool, fora da partida.
     *
     * @param patch nome do patch atual, ou nulo
     * @param lane rota da posição (nula para suportes ou sem posição)
     * @param laneData se a OpenDota mandou o meta da rota
     * @param topForPosition heróis da posição com maior vitória na faixa do jogador
     * @param yourHeroes heróis do seu pool recente e como estão no patch
     * @param suggestions heróis fora do seu pool para treinar; vazio sem posição informada
     */
    public record PatchMetaView(
            String patch,
            Instant patchSince,
            Lane lane,
            boolean laneData,
            List<MetaHero> topForPosition,
            List<MetaHero> yourHeroes,
            List<PoolSuggestion> suggestions) {

        public PatchMetaView {
            topForPosition = List.copyOf(topForPosition);
            yourHeroes = List.copyOf(yourHeroes);
            suggestions = List.copyOf(suggestions);
        }
    }

    /**
     * Um herói no meta.
     *
     * @param bracketPickRate fração das partidas da faixa em que o herói aparece
     * @param laneWinRate vitória do herói na rota da posição, ou nulo sem dados
     * @param yourRecent suas partidas recentes com o herói, ou nulo quando não é do seu pool
     */
    public record MetaHero(
            int heroId,
            String name,
            double bracketWinRate,
            double bracketPickRate,
            Double laneWinRate,
            int laneGames,
            WinLoss yourRecent) {}

    /**
     * Herói sugerido para treinar.
     *
     * @param similarTo herói do seu pool com funções parecidas em que você vai bem, ou nulo
     * @param counters inimigos que mais vencem você e que vão mal contra este herói
     */
    public record PoolSuggestion(
            int heroId,
            String name,
            double bracketWinRate,
            Double laneWinRate,
            String similarTo,
            List<CounterLine> counters) {

        public PoolSuggestion {
            counters = List.copyOf(counters);
        }
    }

    /** Vitória de um inimigo contra o herói sugerido, em partidas públicas recentes. */
    public record CounterLine(String enemyName, int games, double enemyWinRate) {}
}
