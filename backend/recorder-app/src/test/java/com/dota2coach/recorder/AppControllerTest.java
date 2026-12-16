package com.dota2coach.recorder;

import static org.assertj.core.api.Assertions.assertThat;

import com.dota2coach.gsi.GsiRecorder;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** O app inteiro, sem a bandeja: o Dota manda o GSI, o app grava, conecta a conta e envia a um servidor falso. */
class AppControllerTest {

    private static final long ACCOUNT = 34839344L;

    @TempDir
    Path dir;

    private HttpServer api;
    private final List<String> signals = new CopyOnWriteArrayList<>();
    private final Map<String, byte[]> uploads = new ConcurrentHashMap<>();
    private final List<String> disconnects = new CopyOnWriteArrayList<>();
    private final HttpClient http = HttpClient.newHttpClient();
    private AppController app;
    private LocalGsiServer gsi;
    private String gsiToken;

    @BeforeEach
    void setUp() throws IOException {
        api = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        api.createContext("/api/v1/gravador/pareamento", ex -> {
            if ("POST".equals(ex.getRequestMethod())) {
                respond(ex, 201, "{\"pairingId\":\"p1\",\"code\":\"K7M2QX\"}");
            } else {
                respond(ex, 200, "{\"status\":\"PAIRED\",\"token\":\"tok\",\"accountId\":" + ACCOUNT + "}");
            }
        });
        api.createContext("/api/v1/gravador/sinal", ex -> {
            if (!"Bearer tok".equals(ex.getRequestHeaders().getFirst("Authorization"))) {
                respond(ex, 401, "");
                return;
            }
            signals.add(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            respond(ex, 204, null);
        });
        api.createContext("/api/v1/gravador/eu", ex -> {
            disconnects.add(ex.getRequestMethod() + " " + ex.getRequestHeaders().getFirst("Authorization"));
            respond(ex, 204, null);
        });
        api.createContext("/api/v1/gravador/partidas/", ex -> {
            String id = ex.getRequestURI().getPath().replaceAll(".*/", "");
            uploads.put(id, ex.getRequestBody().readAllBytes());
            respond(ex, 204, null);
        });
        api.start();

        AppPaths paths = AppPaths.of(dir.resolve("app"));
        Files.createDirectories(paths.recordings());
        SettingsStore store = new SettingsStore(paths.settingsFile());
        AppSettings loaded = store.load();
        AppSettings settings = new AppSettings("http://127.0.0.1:" + api.getAddress().getPort(),
                AppSettings.DEFAULT_SITE, 0, loaded.gsiToken(), null, null, false);
        store.save(settings);
        gsiToken = settings.gsiToken();
        AppController[] holder = new AppController[1];
        GsiRecorder recorder = new GsiRecorder(new ObjectMapper(), paths.recordings(), gsiToken, () -> {
            Long account = holder[0].settings().accountId();
            return account == null ? -1 : account;
        }, Clock.systemUTC(), Duration.ofMinutes(10));
        Path dota = Files.createDirectories(dir.resolve("dota"));
        app = new AppController(paths, store, settings, recorder, new ServerClient(settings.serverUrl()),
                Clock.systemUTC(), () -> Optional.of(dota));
        holder[0] = app;
        gsi = LocalGsiServer.start(0, recorder);
    }

    @AfterEach
    void tearDown() {
        gsi.close();
        api.stop(0);
    }

    private static void respond(HttpExchange ex, int status, String body) throws IOException {
        try (ex) {
            if (body == null) {
                ex.sendResponseHeaders(status, -1);
            } else {
                byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                ex.getResponseHeaders().add("Content-Type", "application/json");
                ex.sendResponseHeaders(status, bytes.length);
                ex.getResponseBody().write(bytes);
            }
        }
    }

    private int dota(String matchId, String state) throws Exception {
        String body = """
                {"auth":{"token":"%s"},"map":{"matchid":"%s","game_state":"%s","clock_time":10},
                 "player":{"accountid":"%d","gold":600}}
                """.formatted(gsiToken, matchId, state, ACCOUNT);
        return http.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + gsi.port() + "/gsi"))
                .POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.discarding())
                .statusCode();
    }

    @Test
    void antesDeConectarNadaEGravado() throws Exception {
        dota("8100000002", "DOTA_GAMERULES_STATE_GAME_IN_PROGRESS");

        assertThat(app.status().recordingMatchId()).isNull();
        assertThat(app.status().dotaConnected()).as("mas o Dota aparece conectado").isTrue();
    }

    @Test
    void conectaGravaEEnviaDepoisDaPartida() throws Exception {
        assertThat(app.installDotaConfig()).isTrue();
        assertThat(dir.resolve("dota/cfg/gamestate_integration/gamestate_integration_dota2coach.cfg")).exists();

        ServerClient.PairingStarted started = app.startPairing();
        assertThat(started.code()).isEqualTo("K7M2QX");
        assertThat(app.pollPairing(started.pairingId()).status()).isEqualTo("PAIRED");
        assertThat(app.status().paired()).isTrue();
        assertThat(new SettingsStore(app.paths().settingsFile()).load().deviceToken()).isEqualTo("tok");

        assertThat(dota("0", "DOTA_GAMERULES_STATE_INIT")).isEqualTo(200);
        assertThat(dota("8100000002", "DOTA_GAMERULES_STATE_GAME_IN_PROGRESS")).isEqualTo(200);
        assertThat(app.status().recordingMatchId()).isEqualTo("8100000002");

        app.tick();
        assertThat(signals).last().asString().contains("\"dotaConnected\":true")
                .contains("\"recordingMatchId\":8100000002");
        assertThat(uploads).as("não envia a partida em andamento").isEmpty();

        dota("8100000002", GsiRecorderStates.POST_GAME);
        app.tick();

        assertThat(uploads).containsKey("8100000002");
        assertThat(app.status().pending()).isZero();
        assertThat(app.paths().sent().resolve("8100000002.jsonl.gz")).exists();
    }

    @Test
    void avisaAoFecharEDesconectaNoServidor() throws Exception {
        app.notifyClosing();
        assertThat(signals).as("sem conta não avisa").isEmpty();

        ServerClient.PairingStarted started = app.startPairing();
        app.pollPairing(started.pairingId());
        app.notifyClosing();
        assertThat(signals).last().asString().contains("\"closing\":true");

        app.disconnect();
        assertThat(disconnects).containsExactly("DELETE Bearer tok");
        assertThat(app.status().paired()).isFalse();
        assertThat(new SettingsStore(app.paths().settingsFile()).load().deviceToken()).isNull();
    }

    @Test
    void tokenDoGsiErradoDa401() throws Exception {
        String body = "{\"auth\":{\"token\":\"errado\"}}";
        int status = http.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + gsi.port() + "/gsi"))
                .POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.discarding())
                .statusCode();

        assertThat(status).isEqualTo(401);
    }

    /** O estado de fim de partida que o Dota manda. */
    private static final class GsiRecorderStates {
        static final String POST_GAME = "DOTA_GAMERULES_STATE_POST_GAME";
    }
}
