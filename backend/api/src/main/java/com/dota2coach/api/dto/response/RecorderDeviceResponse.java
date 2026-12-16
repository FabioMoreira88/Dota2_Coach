package com.dota2coach.api.dto.response;

import com.dota2coach.core.model.RecorderDevice;
import java.time.Instant;

/** Aparelho com o app de gravação conectado à conta. */
public record RecorderDeviceResponse(long id, String name, Instant createdAt, Instant lastSeenAt) {

    public static RecorderDeviceResponse of(RecorderDevice d) {
        return new RecorderDeviceResponse(d.getId(), d.getName(), d.getCreatedAt(), d.getLastSeenAt());
    }
}
