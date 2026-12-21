package com.dota2coach.collector.dto.valve;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** Envelope das respostas do datafeed da Valve: {@code {"result": {"data": ..., "status": 1}}}. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ValveResponse<T>(@JsonProperty("result") Result<T> result) {

    /** Conteúdo da resposta, ou nulo quando ela veio vazia. */
    public T data() {
        return result == null ? null : result.data();
    }

    /** Parte {@code result} do envelope. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Result<T>(@JsonProperty("data") T data) {}
}
