package com.service.web.outbox;

public enum OutboxStatus {
    PENDING,
    SENT,
    FAILED
}
