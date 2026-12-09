package com.dota2coach.collector.gsi;

import com.dota2coach.core.enums.Side;
import com.dota2coach.core.model.GsiTimeline;
import com.dota2coach.core.model.GsiTimeline.Sample;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.BufferedReader;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.TreeMap;
import java.util.zip.GZIPInputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Lê uma gravação do GSI ({@code <match_id>.jsonl.gz}) e monta a linha do tempo da partida: um ponto por segundo
 * do relógio, do pré-jogo ao fim. Mensagens da escolha de heróis ficam de fora, e quando chegam duas mensagens no
 * mesmo segundo vale a última.
 */
public class GsiRecordingReader {

    private static final Logger log = LoggerFactory.getLogger(GsiRecordingReader.class);
    private static final List<String> PLAYING = List.of(
            "DOTA_GAMERULES_STATE_PRE_GAME", "DOTA_GAMERULES_STATE_GAME_IN_PROGRESS");
    private static final int INVENTORY_SLOTS = 9;
    private static final int STASH_SLOTS = 6;

    private final ObjectMapper objectMapper;

    public GsiRecordingReader(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /** Linha do tempo da gravação, ou vazio se o arquivo não existe ou não tem a partida em andamento. */
    public Optional<GsiTimeline> read(Path file) throws IOException {
        if (!Files.isRegularFile(file)) {
            return Optional.empty();
        }
        TreeMap<Integer, Sample> byClock = new TreeMap<>();
        long matchId = 0;
        int heroId = 0;
        Side side = null;
        String winTeam = null;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new GZIPInputStream(Files.newInputStream(file)), StandardCharsets.UTF_8))) {
            String line;
            while ((line = readLine(reader)) != null) {
                JsonNode m;
                try {
                    m = objectMapper.readTree(line);
                } catch (JsonProcessingException e) {
                    // A última linha pode ficar cortada se o PC desligou no meio da gravação.
                    continue;
                }
                JsonNode map = m.path("map");
                String win = map.path("win_team").asText("none");
                if (!"none".equals(win) && !win.isBlank()) {
                    winTeam = win;
                }
                if (!PLAYING.contains(map.path("game_state").asText("")) || !m.path("hero").has("alive")) {
                    continue;
                }
                matchId = map.path("matchid").asLong(matchId);
                heroId = m.path("hero").path("id").asInt(heroId);
                side = side(m.path("player").path("team_name").asText(""), side);
                byClock.put(map.path("clock_time").asInt(), sample(map.path("clock_time").asInt(), m));
            }
        }
        if (byClock.isEmpty()) {
            return Optional.empty();
        }
        Boolean won = winTeam == null || side == null ? null : side.name().equalsIgnoreCase(winTeam);
        return Optional.of(new GsiTimeline(matchId, heroId, side, won, new ArrayList<>(byClock.values())));
    }

    /** Uma gravação interrompida termina sem o rodapé do gzip: o que já foi lido vale. */
    private static String readLine(BufferedReader reader) throws IOException {
        try {
            return reader.readLine();
        } catch (EOFException e) {
            log.warn("GSI: a gravação termina cortada; usando o que foi gravado até ali.");
            return null;
        }
    }

    private static Side side(String team, Side current) {
        return switch (team) {
            case "radiant" -> Side.RADIANT;
            case "dire" -> Side.DIRE;
            default -> current;
        };
    }

    private static Sample sample(int clock, JsonNode m) {
        JsonNode p = m.path("player");
        JsonNode h = m.path("hero");
        JsonNode items = m.path("items");
        List<String> inventory = new ArrayList<>();
        for (int i = 0; i < INVENTORY_SLOTS; i++) {
            item(items.path("slot" + i)).ifPresent(inventory::add);
        }
        List<String> stash = new ArrayList<>();
        for (int i = 0; i < STASH_SLOTS; i++) {
            item(items.path("stash" + i)).ifPresent(stash::add);
        }
        return new Sample(clock,
                p.path("gold").asInt(), p.path("gold_reliable").asInt(),
                p.path("last_hits").asInt(), p.path("denies").asInt(),
                p.path("kills").asInt(), p.path("deaths").asInt(), p.path("assists").asInt(),
                h.path("level").asInt(), h.path("alive").asBoolean(true),
                h.path("health").asInt(), h.path("max_health").asInt(),
                h.path("mana").asInt(), h.path("max_mana").asInt(),
                h.path("xpos").asInt(), h.path("ypos").asInt(),
                h.path("buyback_cost").asInt(), h.path("buyback_cooldown").asInt(),
                h.path("respawn_seconds").asInt(), h.path("smoked").asBoolean(false),
                inventory, stash, item(items.path("neutral0")).orElse(null));
    }

    private static Optional<String> item(JsonNode slot) {
        String name = slot.path("name").asText("empty");
        if (name.isBlank() || "empty".equals(name)) {
            return Optional.empty();
        }
        return Optional.of(name.startsWith("item_") ? name.substring("item_".length()) : name);
    }
}
