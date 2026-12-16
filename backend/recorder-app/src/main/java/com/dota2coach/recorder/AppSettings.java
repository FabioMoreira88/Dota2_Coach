package com.dota2coach.recorder;

/**
 * Configuração do app, guardada em {@code gravador.json}.
 *
 * @param serverUrl endereço da API do Dota 2 Coach
 * @param siteUrl endereço do site, para abrir a página de gravação
 * @param port porta local onde o Dota manda o GSI (só neste computador)
 * @param gsiToken segredo entre o Dota e o app, gerado na instalação; vai no arquivo de configuração do Dota
 * @param deviceToken token do app no servidor, recebido no pareamento; null antes de conectar a conta
 * @param accountId conta conectada; null antes de conectar
 * @param startWithWindows se o app abre junto com o Windows
 */
public record AppSettings(
        String serverUrl,
        String siteUrl,
        int port,
        String gsiToken,
        String deviceToken,
        Long accountId,
        boolean startWithWindows) {

    /** Endereço da API que veio no instalador (definido ao empacotar). */
    public static final String DEFAULT_SERVER = FactoryDefaults.get("servidor", "http://localhost:8080");
    /** Endereço do site que veio no instalador. */
    public static final String DEFAULT_SITE = FactoryDefaults.get("site", "http://localhost:3000");
    public static final int DEFAULT_PORT = 4000;

    public boolean paired() {
        return deviceToken != null && !deviceToken.isBlank() && accountId != null;
    }

    public AppSettings withPairing(String token, Long account) {
        return new AppSettings(serverUrl, siteUrl, port, gsiToken, token, account, startWithWindows);
    }

    public AppSettings withStartWithWindows(boolean start) {
        return new AppSettings(serverUrl, siteUrl, port, gsiToken, deviceToken, accountId, start);
    }
}
