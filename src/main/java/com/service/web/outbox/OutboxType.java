package com.service.web.outbox;

public enum OutboxType {
    CREATE_CHECKOUT_SESSION,
    SEND_PAYMENT_LINK_EMAIL,
    NOTIFY_BOOKING,
    SEND_PAYMENT_CONFIRMATION_EMAIL
}
