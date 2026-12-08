package com.dota2coach.api.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dota2coach.api.config.SecurityConfig;
import com.dota2coach.collector.gsi.GsiRecorder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(GsiController.class)
@Import(SecurityConfig.class)
@TestPropertySource(properties = "dota2coach.gsi.enabled=true")
class GsiControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private GsiRecorder recorder;

    @Test
    void semSessaoNemCsrfOTokenDoCorpoDecide() throws Exception {
        when(recorder.receive("{\"ok\":1}")).thenReturn(GsiRecorder.Result.RECORDED);
        when(recorder.receive("{\"ruim\":1}")).thenReturn(GsiRecorder.Result.UNAUTHORIZED);

        mvc.perform(post("/gsi").contentType(MediaType.APPLICATION_JSON).content("{\"ok\":1}"))
                .andExpect(status().isOk());
        mvc.perform(post("/gsi").contentType(MediaType.APPLICATION_JSON).content("{\"ruim\":1}"))
                .andExpect(status().isUnauthorized());
    }
}
