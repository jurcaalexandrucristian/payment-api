package com.service.web.payment;

import java.time.Instant;
import java.util.Objects;
import java.util.regex.Pattern;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.service.web.handler.BusinessRuleException;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "payments")
public class Payment {
    private static final Pattern CURRENCY = Pattern.compile("^[A-Z]{3}$");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "booking_id", nullable = false, unique = true, updatable = false)
    private Long bookingId;

    @Column(name = "customer_email", nullable = false)
    private String customerEmail;

    @Column(name = "customer_name", nullable = false, length = 150)
    private String customerName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 2)
    private Language language;

    @Column(nullable = false)
    private String description;

    @Column(name = "amount_cents", length = 3, updatable = false)
    private long amountCents;

    @Column(nullable = false, length = 3, updatable = false)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus status = PaymentStatus.CREATED;

    @Column(name = "stripe_session_id", unique = true)
    private String stripeSessionId;

    @Column(name = "checkout_url", columnDefinition = "TEXT")
    private String checkoutUrl;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "paid_at")
    private Instant paidAt;

    @Version
    private long version;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updateAt;

    protected Payment() {}

    private Payment(Long bookingId, String customerEmail, String customerName, Language language,
                String description, long amountCents, String currency) {
        this.bookingId = bookingId;
        this.customerEmail = customerEmail;
        this.customerName = customerName;
        this.language = language;
        this.description = description;
        this.amountCents = amountCents;
        this.currency = currency;
    }

    public static Payment create(Long bookingId, String customerEmail, String customerName, Language language,
                            String description, long amountCents, String currency) {
        if (bookingId == null)
            throw new BusinessRuleException("bookingId is required");
        if (customerEmail == null || customerEmail.isBlank())
            throw new BusinessRuleException("customerEmail is required");
        if (amountCents <= 0)
            throw new BusinessRuleException("Ammount must be greater than zero");
        String normalizeCurrency = currency == null ? "" : currency.trim().toUpperCase();
        if (!CURRENCY.matcher(normalizeCurrency).matches())
            throw new BusinessRuleException("Currency must be a 3-letter ISO code, e.g. EUR");
        return new Payment(bookingId, customerEmail.trim().toLowerCase(), customerName.trim(),
                    language == null ? Language.EN : language, description, amountCents, normalizeCurrency);
    }

    public boolean attachCheckoutSession(String sessionId, String url, Instant sessionExpiresAt) {
        if (status != PaymentStatus.CREATED) {
            if (Objects.equals(stripeSessionId, sessionId))
                return false;
            throw new BusinessRuleException("Payment " + id + " already has a checkout session (" + status + ")");
        }
        this.stripeSessionId = Objects.requireNonNull(sessionId, "sessionId");
        this.checkoutUrl = Objects.requireNonNull(url, "url");
        this.expiresAt = sessionExpiresAt;
        this.status = PaymentStatus.AWAITING_PAYMENT;
        return true;
    } 

    public boolean markPaid(Instant at) {
        if (status == PaymentStatus.PAID)
            return false;
        if (status != PaymentStatus.AWAITING_PAYMENT && status != PaymentStatus.EXPIRED)
            throw new BusinessRuleException("Payment " + id + " cannot be paid in status " + status);
        this.status = PaymentStatus.PAID;
        this.paidAt = Objects.requireNonNull(at, "at");
        return true;
    }

    public boolean markExpired() {
        if (status == PaymentStatus.EXPIRED || status == PaymentStatus.PAID)
            return false;
        if (status != PaymentStatus.AWAITING_PAYMENT)
            throw new BusinessRuleException("Payment " + id + " cannot expire in status " + status);
        this.status = PaymentStatus.EXPIRED;
        return true;
    }

    public boolean markCheckoutFailed() {
        if (status != PaymentStatus.CREATED)
            return false;
        this.status = PaymentStatus.FAILED;
        return true;
    }

    public Long getId() {
        return id;
    }

    public Long getBookingId() {
        return bookingId;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public String getCustomerName() {
        return customerName;
    }

    public Language getLanguage() {
        return language;
    }

    public String getDescription() {
        return description;
    }

    public long getAmountCents() {
        return amountCents;
    }

    public String getCurrency() {
        return currency;
    }

    public PaymentStatus getPaymentStatus() {
        return status;
    }

    public String getStripeSessionId() {
        return stripeSessionId;
    }

    public String getCheckoutUrl() {
        return checkoutUrl;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getPaidAt() {
        return paidAt;
    }

    public long getVersion() {
        return version;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updateAt;
    }
}
