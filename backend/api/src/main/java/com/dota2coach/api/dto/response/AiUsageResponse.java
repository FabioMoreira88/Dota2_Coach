package com.dota2coach.api.dto.response;

/** Quantas vezes o coach (IA paga) foi usado hoje e quantas ainda restam. */
public record AiUsageResponse(int dailyLimit, long usedToday, long remaining) {}
