package com.service.web.outbox;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

import org.hibernate.annotations.CreationTimestamp;

import com.service.web.payment.Payment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "outbox_messages")
public class OutboxMessage {
    static final List<Duration> BACKOFF = List.of(
        Duration.ofMinutes(1),
        Duration.ofMinutes(5),
        Duration.ofMinutes(30),
        Duration.ofHours(2),
        Duration.ofHours(6)); 

    public static final int MAX_ATTEMPTS = BACKOFF.size() + 1;
    private static final int MAX_ERROR_LENGTH = 2000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payment_id", nullable = false, updatable = false)
    private Payment payment;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50, updatable = false)
    private OutboxType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OutboxStatus status = OutboxStatus.PENDING;

    @Column(nullable = false)
    private int attempts;

    @Column(name = "next_attempt_at", nullable = false)
    private Instant nextAttemptAt;

    @Column(name = "last_error", columnDefinition = "TEXT")
    private String lastError;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "sent_at")
    private Instant sentAt;

    protected OutboxMessage() {}

    private OutboxMessage(Payment payment, OutboxType type, Instant now) {
        this.payment = Objects.requireNonNull(payment, "payment");
        this.type = Objects.requireNonNull(type, "type");
        this.nextAttemptAt = Objects.requireNonNull(now, "now");
    }

    public static OutboxMessage create(Payment payment, OutboxType type, Instant now) {
        return new OutboxMessage(payment, type, now);
    }

    public void markSent(Instant now) {
        if (status != OutboxStatus.PENDING)
            throw new IllegalStateException("Outbox message " + id + " is " + status + ", not PENDING");
        this.status = OutboxStatus.SENT;
        this.sentAt = now;
        this.lastError = null;
    }

    public boolean recordFailure(String error, Instant now) {
        if (status != OutboxStatus.PENDING)
            throw new IllegalStateException("Outbox message " + id + " is " + status + ", not PENDING");
        attempts++;
        lastError = truncate(error);
        if (attempts >= MAX_ATTEMPTS) {
            status = OutboxStatus.FAILED;
            return true;
        }
        nextAttemptAt = now.plus(BACKOFF.get(attempts - 1));
        return false;
    }

    private static String truncate(String error) {
        if (error == null)
            return "unknown error";
        return error.length() <= MAX_ERROR_LENGTH ? error : error.substring(0, MAX_ERROR_LENGTH) + "...";
    }

    public Long getId() {
        return id;
    }

    public Payment getPayment() {
        return payment;
    }

    public OutboxType getType() {
        return type;
    }

    public OutboxStatus getStatus() {
        return status;
    }

    public int getAttempts() {
        return attempts;
    }

    public Instant getNextAttemptAt() {
        return nextAttemptAt;
    }

    public String getLastError() {
        return lastError;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getSentAt() {
        return sentAt;
    }
}
