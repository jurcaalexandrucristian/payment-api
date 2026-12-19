package com.service.web.outbox;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.service.web.payment.Language;
import com.service.web.payment.Payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OutboxMessageTest {

    private static final Instant NOW = Instant.parse("2027-01-15T10:00:00Z");

    private static OutboxMessage newMessage() {
        Payment payment = Payment.create(1L, "a@b.de", "A", Language.EN, "Test", 1000, "EUR");
        return OutboxMessage.create(payment, OutboxType.NOTIFY_BOOKING, NOW);
    }

    @Test
    void newMessageIsDueImmediately() {
        OutboxMessage message = newMessage();

        assertThat(message.getStatus()).isEqualTo(OutboxStatus.PENDING);
        assertThat(message.getNextAttemptAt()).isEqualTo(NOW);
        assertThat(message.getAttempts()).isZero();
    }

    @Test
    void failuresBackOffWithGrowingDelays() {
        OutboxMessage message = newMessage();

        message.recordFailure("Booking API returned 503", NOW);
        assertThat(message.getNextAttemptAt()).isEqualTo(NOW.plus(Duration.ofMinutes(1)));

        message.recordFailure("timeout", NOW);
        assertThat(message.getNextAttemptAt()).isEqualTo(NOW.plus(Duration.ofMinutes(5)));

        message.recordFailure("timeout", NOW);
        assertThat(message.getNextAttemptAt()).isEqualTo(NOW.plus(Duration.ofMinutes(30)));
        assertThat(message.getAttempts()).isEqualTo(3);
        assertThat(message.getLastError()).isEqualTo("timeout");
    }

    @Test
    void givesUpAfterMaxAttempts() {
        OutboxMessage message = newMessage();

        for (int i = 1; i < OutboxMessage.MAX_ATTEMPTS; i++) {
            assertThat(message.recordFailure("down", NOW)).isFalse();
        }
        assertThat(message.recordFailure("still down", NOW)).isTrue();

        assertThat(message.getStatus()).isEqualTo(OutboxStatus.FAILED);
        assertThat(message.getAttempts()).isEqualTo(OutboxMessage.MAX_ATTEMPTS);
        assertThatThrownBy(() -> message.recordFailure("again", NOW)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void successAfterAFailureClearsTheError() {
        OutboxMessage message = newMessage();
        message.recordFailure("timeout", NOW);

        message.markSent(NOW.plus(Duration.ofMinutes(1)));

        assertThat(message.getStatus()).isEqualTo(OutboxStatus.SENT);
        assertThat(message.getLastError()).isNull();
        assertThatThrownBy(() -> message.markSent(NOW)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void veryLongErrorsAreTruncated() {
        OutboxMessage message = newMessage();

        message.recordFailure("x".repeat(10_000), NOW);

        assertThat(message.getLastError()).hasSize(2001); // 2000 chars + "…"
    }
}
