package com.dota2coach.recorder;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.Duration;

/** Fala com a API do Raio-X Coach ({@code /api/v1/gravador}). */
public final class ServerClient implements Uploader {

    /** Código para o jogador digitar no site. */
    public record PairingStarted(String pairingId, String code) {}

    /** PENDING, PAIRED (com token e conta) ou EXPIRED. */
    public record PairingResult(String status, String token, Long accountId) {}

    private final String baseUrl;
    private final HttpClient http;
    private final ObjectMapper mapper = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    public ServerClient(String serverUrl) {
        this.baseUrl = serverUrl + "/api/v1/gravador";
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    public PairingStarted startPairing(String deviceName) throws IOException, InterruptedException {
        ObjectNode body = mapper.createObjectNode().put("deviceName", deviceName);
        JsonNode json = send(json(HttpRequest.newBuilder(uri("/pareamento")))
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body))).build(), 201);
        return new PairingStarted(json.path("pairingId").asText(), json.path("code").asText());
    }

    public PairingResult poll(String pairingId) throws IOException, InterruptedException {
        JsonNode json = send(HttpRequest.newBuilder(uri("/pareamento/" + pairingId)).GET()
                .timeout(Duration.ofSeconds(15)).build(), 200);
        return new PairingResult(json.path("status").asText(),
                json.hasNonNull("token") ? json.get("token").asText() : null,
                json.hasNonNull("accountId") ? json.get("accountId").asLong() : null);
    }

    /** Sinal de vida. Devolve false se o token não vale mais (o app precisa conectar de novo). */
    public boolean signal(String token, boolean dotaConnected, Long recordingMatchId)
            throws IOException, InterruptedException {
        return signal(token, dotaConnected, recordingMatchId, false);
    }

    /** Último sinal, quando o app é fechado: o site mostra na hora que nada está sendo gravado. */
    public void closing(String token) throws IOException, InterruptedException {
        signal(token, false, null, true);
    }

    /** O app desconecta a própria conta no servidor (o token deixa de valer). */
    public void disconnect(String token) throws IOException, InterruptedException {
        HttpResponse<String> response = http.send(authorized(HttpRequest.newBuilder(uri("/eu")), token)
                .timeout(Duration.ofSeconds(10)).DELETE().build(), HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 204 && response.statusCode() != 401) {
            throw new IOException("O servidor respondeu " + response.statusCode() + ".");
        }
    }

    private boolean signal(String token, boolean dotaConnected, Long recordingMatchId, boolean closing)
            throws IOException, InterruptedException {
        ObjectNode body = mapper.createObjectNode().put("dotaConnected", dotaConnected).put("closing", closing);
        if (recordingMatchId != null) {
            body.put("recordingMatchId", recordingMatchId);
        }
        HttpResponse<String> response = http.send(json(authorized(HttpRequest.newBuilder(uri("/sinal")), token))
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body))).build(),
                HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 401) {
            return false;
        }
        check(response, 204);
        return true;
    }

    @Override
    public UploadResult upload(String token, long matchId, Path file) throws IOException, InterruptedException {
        HttpResponse<String> response = http.send(authorized(HttpRequest.newBuilder(uri("/partidas/" + matchId)), token)
                .header("Content-Type", "application/gzip")
                .timeout(Duration.ofMinutes(5))
                .PUT(HttpRequest.BodyPublishers.ofFile(file)).build(), HttpResponse.BodyHandlers.ofString());
        return switch (response.statusCode()) {
            case 204, 200 -> UploadResult.SENT;
            case 401 -> UploadResult.UNAUTHORIZED;
            case 400 -> UploadResult.REJECTED;
            default -> UploadResult.RETRY;
        };
    }

    private URI uri(String path) {
        return URI.create(baseUrl + path);
    }

    private static HttpRequest.Builder json(HttpRequest.Builder builder) {
        return builder.header("Content-Type", "application/json").timeout(Duration.ofSeconds(15));
    }

    private static HttpRequest.Builder authorized(HttpRequest.Builder builder, String token) {
        return builder.header("Authorization", "Bearer " + token);
    }

    private JsonNode send(HttpRequest request, int expected) throws IOException, InterruptedException {
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        check(response, expected);
        return mapper.readTree(response.body());
    }

    private static void check(HttpResponse<String> response, int expected) throws IOException {
        if (response.statusCode() != expected) {
            throw new IOException("O servidor respondeu " + response.statusCode() + ".");
        }
    }
}
