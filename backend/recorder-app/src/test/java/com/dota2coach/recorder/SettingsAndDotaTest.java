package com.dota2coach.recorder;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SettingsAndDotaTest {

    @TempDir
    Path dir;

    @Test
    void primeiraVezCriaAConfiguracaoComTokenDoGsi() throws IOException {
        SettingsStore store = new SettingsStore(dir.resolve("gravador.json"));

        AppSettings first = store.load();

        assertThat(first.gsiToken()).hasSizeGreaterThan(20);
        assertThat(first.port()).isEqualTo(4000);
        assertThat(first.paired()).isFalse();
        assertThat(first.startWithWindows()).isTrue();
        assertThat(store.load()).as("o token não muda a cada abertura").isEqualTo(first);

        store.save(first.withPairing("tok", 34839344L));
        assertThat(store.load().paired()).isTrue();
        assertThat(store.load().accountId()).isEqualTo(34839344L);
    }

    @Test
    void enderecosDeFabricaNaoFicamNoArquivo() throws IOException {
        Path file = dir.resolve("gravador.json");
        SettingsStore store = new SettingsStore(file);

        AppSettings settings = store.load();

        assertThat(settings.serverUrl()).isEqualTo(AppSettings.DEFAULT_SERVER);
        assertThat(AppSettings.DEFAULT_SERVER).as("o Maven grava o endereço no jar").isEqualTo("http://localhost:8080");
        assertThat(Files.readString(file)).as("um instalador novo com outro endereço vale para quem já tinha o app")
                .contains("\"serverUrl\" : null").contains("\"siteUrl\" : null");
        store.save(settings.withPairing("tok", 1L));
        assertThat(Files.readString(file)).contains("\"serverUrl\" : null");
    }

    @Test
    void configuracaoEditadaAMaoECompletada() throws IOException {
        Path file = dir.resolve("gravador.json");
        Files.writeString(file, "{\"serverUrl\":\"https://api.exemplo.com/\",\"campoNovo\":1}");

        AppSettings settings = new SettingsStore(file).load();

        assertThat(settings.serverUrl()).isEqualTo("https://api.exemplo.com");
        assertThat(settings.siteUrl()).isEqualTo(AppSettings.DEFAULT_SITE);
        assertThat(settings.gsiToken()).isNotBlank();
        assertThat(settings.port()).isEqualTo(4000);
    }

    @Test
    void leAsBibliotecasDaSteam() {
        String vdf = """
                "libraryfolders"
                {
                    "0"
                    {
                        "path"		"C:\\\\Program Files (x86)\\\\Steam"
                        "apps" { "228980" "1" }
                    }
                    "1"
                    {
                        "path"		"D:\\\\SteamLibrary"
                        "apps" { "570" "1" }
                    }
                }
                """;

        assertThat(DotaLocator.libraries(vdf)).containsExactly(Path.of("C:\\Program Files (x86)\\Steam"),
                Path.of("D:\\SteamLibrary"));
    }

    @Test
    void leAPastaDaSteamNoRegistro() {
        String out = """

                HKEY_CURRENT_USER\\Software\\Valve\\Steam
                    SteamPath    REG_SZ    c:/program files (x86)/steam

                """;

        assertThat(DotaLocator.parseRegistry(out)).contains(Path.of("c:/program files (x86)/steam"));
        assertThat(DotaLocator.parseRegistry("ERRO")).isEmpty();
    }

    @Test
    void achaODotaEmOutraBiblioteca() throws IOException {
        Path steam = dir.resolve("Steam");
        Path library = dir.resolve("SteamLibrary");
        Files.createDirectories(steam.resolve("steamapps"));
        Files.writeString(steam.resolve("steamapps/libraryfolders.vdf"),
                "\"libraryfolders\" { \"1\" { \"path\" \"" + library.toString().replace("\\", "\\\\") + "\" } }",
                StandardCharsets.UTF_8);
        Path dota = Files.createDirectories(library.resolve(DotaLocator.DOTA_DIR));

        assertThat(DotaLocator.find(List.of(steam))).contains(dota);
        assertThat(DotaLocator.find(List.of(dir.resolve("nada")))).isEmpty();
    }

    @Test
    void instalaOArquivoDoGsiNaPastaDoDota() throws IOException {
        Path dota = Files.createDirectories(dir.resolve("dota"));

        Path file = GsiConfigInstaller.install(dota, 4000, "segredo");

        assertThat(file).isEqualTo(dota.resolve("cfg/gamestate_integration/gamestate_integration_dota2coach.cfg"));
        assertThat(Files.readString(file)).contains("\"uri\"           \"http://127.0.0.1:4000/gsi\"")
                .contains("\"token\"         \"segredo\"");
        GsiConfigInstaller.install(dota, 4001, "outro");
        assertThat(Files.readString(file)).contains("127.0.0.1:4001").contains("\"outro\"");
    }
}
