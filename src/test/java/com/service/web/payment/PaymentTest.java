package com.service.web.payment;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.service.web.handler.BusinessRuleException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class PaymentTest {
    private static final Instant NOW = Instant.parse("2027-01-15T10:00:00Z");
    private static final Instant EXPIRES = NOW.plusSeconds(3600);

    private static Payment newPayment() {
        return Payment.create(42L, " Bob@Mail.DE ", "Bob", Language.DE, "Haircut, 15 Jan 2027 10:00", 2500, "eur");
    }

    private static Payment awaitingPayment() {
        Payment payment = newPayment();
        payment.attachCheckoutSession("cs_test_123", "https://checkout.stripe.com/c/pay/cs_test_123", EXPIRES);
        return payment;
    }

    @Test
    void createNormalizesInput() {
        Payment payment = newPayment();

        assertThat(payment.getPaymentStatus()).isEqualTo(PaymentStatus.CREATED);
        assertThat(payment.getCustomerEmail()).isEqualTo("bob@mail.de");
        assertThat(payment.getCurrency()).isEqualTo("EUR");
        assertThat(payment.getAmountCents()).isEqualTo(2500);
    }

    @Test
    void createRejectsInvalidAmountAndCurrency() {
        assertThatThrownBy(() -> Payment.create(1L, "a@b.de", "A", Language.EN, "x", 0, "EUR"))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> Payment.create(1L, "a@b.de", "A", Language.EN, "x", 100, "EURO"))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void attachingTheSameSessionTwiceIsANoOp() {
        Payment payment = newPayment();

        assertThat(payment.attachCheckoutSession("cs_1", "https://pay/1", EXPIRES)).isTrue();
        assertThat(payment.attachCheckoutSession("cs_1", "https://pay/1", EXPIRES)).isFalse();
        assertThat(payment.getPaymentStatus()).isEqualTo(PaymentStatus.AWAITING_PAYMENT);
    }

    @Test
    void aDifferentSessionCannotOverwriteTheFirst() {
        Payment payment = awaitingPayment();

        assertThatThrownBy(() -> payment.attachCheckoutSession("cs_other", "https://pay/other", EXPIRES))
                .isInstanceOf(BusinessRuleException.class);
        assertThat(payment.getStripeSessionId()).isEqualTo("cs_test_123");
    }

    @Test
    void markPaidIsIdempotent() {
        Payment payment = awaitingPayment();

        assertThat(payment.markPaid(NOW)).isTrue();
        assertThat(payment.markPaid(NOW.plusSeconds(5))).isFalse();
        assertThat(payment.getPaymentStatus()).isEqualTo(PaymentStatus.PAID);
        assertThat(payment.getPaidAt()).isEqualTo(NOW); // the first time wins
    }

    @Test
    void cannotBePaidBeforeACheckoutSessionExists() {
        assertThatThrownBy(() -> newPayment().markPaid(NOW)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void stripeIsTheSourceOfTruthEvenAfterExpiry() {
        Payment payment = awaitingPayment();
        payment.markExpired();

        assertThat(payment.markPaid(NOW)).isTrue();
        assertThat(payment.getPaymentStatus()).isEqualTo(PaymentStatus.PAID);
    }

    @Test
    void lateExpiryEventDoesNotUndoAPayment() {
        Payment payment = awaitingPayment();
        payment.markPaid(NOW);

        assertThat(payment.markExpired()).isFalse();
        assertThat(payment.getPaymentStatus()).isEqualTo(PaymentStatus.PAID);
    }

    @Test
    void checkoutFailureOnlyAppliesBeforeASessionExists() {
        Payment fresh = newPayment();
        assertThat(fresh.markCheckoutFailed()).isTrue();
        assertThat(fresh.getPaymentStatus()).isEqualTo(PaymentStatus.FAILED);

        Payment withSession = awaitingPayment();
        assertThat(withSession.markCheckoutFailed()).isFalse();
        assertThat(withSession.getPaymentStatus()).isEqualTo(PaymentStatus.AWAITING_PAYMENT);
    }

    @Test
    void languageParsingIsLenient() {
        assertThat(Language.fromTag("de-AT")).isEqualTo(Language.DE);
        assertThat(Language.fromTag("ro")).isEqualTo(Language.RO);
        assertThat(Language.fromTag("fr")).isEqualTo(Language.EN);
        assertThat(Language.fromTag(null)).isEqualTo(Language.EN);
    }
}
