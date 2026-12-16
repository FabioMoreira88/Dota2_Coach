package com.dota2coach.api.dto.response;

/** O app confere se o token ainda vale e de qual conta é. */
public record RecorderMeResponse(long accountId, String deviceName) {}
