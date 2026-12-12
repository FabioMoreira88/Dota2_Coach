package com.dota2coach.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

/** O front gera os tipos a partir deste contrato: ele precisa abrir sem login e listar as rotas do jogador. */
@SpringBootTest
@AutoConfigureMockMvc
class OpenApiContractTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void contratoAbreSemLoginComAsRotasDoJogador() throws Exception {
        String spec = mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/me/painel'].get").exists())
                .andExpect(jsonPath("$.paths['/api/v1/me/raio-x/{id}'].get").exists())
                .andExpect(jsonPath("$.paths['/api/v1/me/partidas/{matchId}/analise'].get").exists())
                .andExpect(jsonPath("$.paths['/api/v1/me/posicao'].put").exists())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        // Cópia do contrato para quem quiser gerar os tipos do front sem subir a API (npm run api:types:file).
        Files.writeString(Path.of("target/openapi.json"), spec, StandardCharsets.UTF_8);
    }
}
