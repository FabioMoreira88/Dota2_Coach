package com.dota2coach.core.enums;

/** Andamento de um job. */
public enum JobStatus {
    QUEUED,
    RUNNING,
    DONE,
    FAILED;

    public boolean active() {
        return this == QUEUED || this == RUNNING;
    }
}
