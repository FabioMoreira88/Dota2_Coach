package com.dota2coach.gsi;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.function.BiConsumer;
import java.util.function.LongSupplier;
import java.util.regex.Pattern;
import java.util.zip.GZIPOutputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Grava em disco o que o Dota manda pelo Game State Integration (GSI) durante as partidas do jogador, para a
 * análise depois do jogo. Só grava: nada é mostrado nem calculado durante a partida.
 *
 * <p>Cada partida vira um arquivo {@code <match_id>.jsonl.gz} com um JSON por linha, na ordem em que chegaram. O
 * token, que vem em toda mensagem, não é gravado; os campos {@code previously} e {@code added} (diferenças em
 * relação à mensagem anterior) e as mensagens do chat também ficam de fora. Depois da primeira mensagem do
 * pós-jogo, as seguintes da mesma partida são ignoradas. Mensagens do menu, de partidas assistidas ou de outra conta
 * são ignoradas.
 */
public class GsiRecorder implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(GsiRecorder.class);
    private static final Pattern MATCH_ID = Pattern.compile("\\d{1,20}");
    static final String POST_GAME = "DOTA_GAMERULES_STATE_POST_GAME";

    /** O que aconteceu com uma mensagem do GSI. */
    public enum Result { RECORDED, IGNORED, UNAUTHORIZED }

    private final ObjectMapper objectMapper;
    private final Path directory;
    private final byte[] token;
    /** Conta do jogador; negativa enquanto não há conta (o app antes de conectar): nada é gravado. */
    private final LongSupplier accountId;
    private final Clock clock;
    private final Duration idleTimeout;

    private Session session;
    /** Partida cujo fim já foi gravado: as mensagens seguintes do pós-jogo são ignoradas. */
    private String finishedMatchId;
    /** Última mensagem válida do Dota, até do menu: mostra que a integração está ligada. */
    private volatile Instant lastMessageAt;
    /** Avisado quando o arquivo de uma partida é fechado (fim, outra partida ou inatividade). */
    private volatile BiConsumer<String, Path> onClosed = (matchId, file) -> {};

    /**
     * @param directory pasta das gravações (criada se não existir)
     * @param token o mesmo valor do bloco {@code auth} do arquivo de configuração do GSI no Dota
     * @param accountId conta do jogador: só as partidas dele são gravadas
     * @param idleTimeout sem mensagens por esse tempo, o arquivo da partida é fechado
     */
    public GsiRecorder(ObjectMapper objectMapper, Path directory, String token, long accountId, Clock clock,
            Duration idleTimeout) {
        this(objectMapper, directory, token, () -> accountId, clock, idleTimeout);
    }

    /**
     * Para o app de gravação, em que a conta só é conhecida depois de conectar.
     *
     * @param accountId conta atual do jogador; negativa enquanto não há conta (nada é gravado)
     */
    public GsiRecorder(ObjectMapper objectMapper, Path directory, String token, LongSupplier accountId, Clock clock,
            Duration idleTimeout) {
        if (token == null || token.isBlank()) {
            throw new IllegalStateException("Defina GSI_TOKEN no .env e o mesmo valor no arquivo de configuração "
                    + "do GSI no Dota (bloco auth).");
        }
        this.objectMapper = objectMapper;
        this.directory = directory;
        this.token = token.getBytes(StandardCharsets.UTF_8);
        this.accountId = accountId;
        this.clock = clock;
        this.idleTimeout = idleTimeout;
    }

    /** Recebe o corpo de uma mensagem do GSI. */
    public synchronized Result receive(String body) {
        JsonNode root;
        try {
            root = objectMapper.readTree(body);
        } catch (JsonProcessingException e) {
            return Result.IGNORED;
        }
        if (root == null || !authorized(root.path("auth").path("token").asText(""))) {
            return Result.UNAUTHORIZED;
        }
        Instant now = Instant.now(clock);
        lastMessageAt = now;
        closeIfIdle(now);
        String matchId = root.path("map").path("matchid").asText("");
        if (!MATCH_ID.matcher(matchId).matches() || matchId.chars().allMatch(c -> c == '0')
                || !accountMatches(root.path("player").path("accountid").asText(""))) {
            return Result.IGNORED;
        }
        boolean postGame = POST_GAME.equals(root.path("map").path("game_state").asText(""));
        if (postGame && matchId.equals(finishedMatchId)) {
            return Result.IGNORED;
        }
        ObjectNode line = root.deepCopy();
        line.remove("auth");
        line.remove("previously");
        line.remove("added");
        dropChat(line);
        line.put("received_at", now.toString());
        try {
            sessionFor(matchId, now).write(objectMapper.writeValueAsString(line), now);
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível gravar a partida " + matchId, e);
        }
        if (postGame) {
            finishedMatchId = matchId;
            closeSession("fim da partida");
        }
        return Result.RECORDED;
    }

    /** Quem deve ser avisado quando uma partida termina de gravar (o app envia o arquivo ao servidor). */
    public void onClosed(BiConsumer<String, Path> listener) {
        this.onClosed = listener;
    }

    /** Última mensagem válida do Dota (com o token certo), ou null se nenhuma chegou. */
    public Instant lastMessageAt() {
        return lastMessageAt;
    }

    /** Partida sendo gravada agora, ou null. */
    public synchronized String recordingMatchId() {
        return session == null ? null : session.matchId;
    }

    /** Fecha a partida se o Dota parou de mandar mensagens (chamado de tempos em tempos pelo app). */
    public synchronized void closeIfIdle() {
        closeIfIdle(Instant.now(clock));
    }

    /** Arquivo de gravação de uma partida. */
    public Path file(String matchId) {
        return directory.resolve(matchId + ".jsonl.gz");
    }

    @Override
    public synchronized void close() {
        closeSession("aplicação encerrada", false);
    }

    /** Mensagens do chat são dos outros jogadores e não servem à análise: não são gravadas. */
    private static void dropChat(ObjectNode line) {
        if (line.get("events") instanceof ArrayNode events) {
            for (int i = events.size() - 1; i >= 0; i--) {
                if ("chat_message".equals(events.get(i).path("event_type").asText(""))) {
                    events.remove(i);
                }
            }
        }
    }

    private boolean accountMatches(String received) {
        long account = accountId.getAsLong();
        return account >= 0 && String.valueOf(account).equals(received);
    }

    private boolean authorized(String received) {
        return MessageDigest.isEqual(token, received.getBytes(StandardCharsets.UTF_8));
    }

    private void closeIfIdle(Instant now) {
        if (session != null && session.lastWrite.plus(idleTimeout).isBefore(now)) {
            closeSession("sem mensagens há " + idleTimeout.toMinutes() + " min");
        }
    }

    private Session sessionFor(String matchId, Instant now) throws IOException {
        if (session != null && !session.matchId.equals(matchId)) {
            closeSession("começou outra partida");
        }
        if (session == null) {
            Files.createDirectories(directory);
            // Reabrir a mesma partida acrescenta outro bloco gzip; a leitura junta os blocos.
            GZIPOutputStream gzip = new GZIPOutputStream(Files.newOutputStream(file(matchId),
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND), true);
            session = new Session(matchId, new BufferedWriter(new OutputStreamWriter(gzip, StandardCharsets.UTF_8)),
                    now);
            log.info("GSI: gravando a partida {} em {}", matchId, file(matchId));
        }
        return session;
    }

    private void closeSession(String reason) {
        closeSession(reason, true);
    }

    /** Ao fechar o app no meio da partida não avisa: a partida pode continuar e reabrir o mesmo arquivo. */
    private void closeSession(String reason, boolean notify) {
        if (session == null) {
            return;
        }
        String matchId = session.matchId;
        boolean closed = false;
        try {
            session.writer.close();
            closed = true;
            log.info("GSI: partida {} fechada ({}), {} mensagens gravadas.", matchId, reason, session.lines);
        } catch (IOException e) {
            log.warn("GSI: erro ao fechar a gravação da partida {}: {}", matchId, e.getMessage());
        } finally {
            session = null;
        }
        if (closed && notify) {
            try {
                onClosed.accept(matchId, file(matchId));
            } catch (RuntimeException e) {
                log.warn("GSI: erro ao avisar o fim da partida {}: {}", matchId, e.getMessage());
            }
        }
    }

    private static final class Session {

        private final String matchId;
        private final BufferedWriter writer;
        private Instant lastWrite;
        private int lines;

        Session(String matchId, BufferedWriter writer, Instant now) {
            this.matchId = matchId;
            this.writer = writer;
            this.lastWrite = now;
        }

        void write(String json, Instant now) throws IOException {
            writer.write(json);
            writer.newLine();
            // Flush a cada mensagem: se o PC ou a aplicação cair, o que já chegou fica legível.
            writer.flush();
            lastWrite = now;
            lines++;
        }
    }
}
