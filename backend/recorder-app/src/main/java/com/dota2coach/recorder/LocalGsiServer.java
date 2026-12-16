package com.dota2coach.recorder;

import com.dota2coach.gsi.GsiRecorder;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Recebe o GSI do Dota em {@code http://127.0.0.1:<porta>/gsi}. Só escuta neste computador. */
public final class LocalGsiServer implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(LocalGsiServer.class);
    /** Uma mensagem do GSI tem poucos KB; acima disso é recusada. */
    private static final int MAX_BODY = 1024 * 1024;

    private final HttpServer server;

    private LocalGsiServer(HttpServer server) {
        this.server = server;
    }

    /**
     * Abre a porta. Falha com {@link java.net.BindException} se a porta está ocupada (outro gravador aberto).
     */
    public static LocalGsiServer start(int port, GsiRecorder recorder) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0);
        server.createContext("/gsi", exchange -> handle(exchange, recorder));
        server.setExecutor(Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "gsi");
            t.setDaemon(true);
            return t;
        }));
        server.start();
        log.info("Esperando o Dota em http://127.0.0.1:{}/gsi", port);
        return new LocalGsiServer(server);
    }

    private static void handle(HttpExchange exchange, GsiRecorder recorder) throws IOException {
        try (exchange) {
            if (!"POST".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(405, -1);
                return;
            }
            byte[] body;
            try (InputStream in = exchange.getRequestBody()) {
                body = in.readNBytes(MAX_BODY + 1);
            }
            if (body.length > MAX_BODY) {
                exchange.sendResponseHeaders(413, -1);
                return;
            }
            int status = switch (recorder.receive(new String(body, StandardCharsets.UTF_8))) {
                case UNAUTHORIZED -> 401;
                case RECORDED, IGNORED -> 200;
            };
            exchange.sendResponseHeaders(status, -1);
        } catch (RuntimeException e) {
            log.warn("Erro ao gravar uma mensagem do Dota: {}", e.getMessage());
        }
    }

    /** Porta em uso (útil quando aberta com 0, nos testes). */
    public int port() {
        return server.getAddress().getPort();
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
