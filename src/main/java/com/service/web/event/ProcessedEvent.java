package com.service.web.event;

import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

@Entity
@Table(name = "processed_events")
public class ProcessedEvent {
    @EmbeddedId
    private Key key;

    @Column(name = "event_type", nullable = false, length = 100)
    private String eventType;

    @Column(name = "processed_at", nullable = false, insertable = false, updatable = false)
    private Instant processedAt;

    protected ProcessedEvent() {}

    public Key getKey() {
        return key;
    }

    public String getEventType() {
        return eventType;
    }

    public Instant getProcessedAt() {
        return processedAt;
    }

    @Embeddable
    public static class Key implements Serializable {
        @Enumerated(EnumType.STRING)
        @Column(name = "source", nullable = false, length = 20)
        private EventSource source;

        @Column(name = "event_id", nullable = false)
        private String eventId;

        protected Key() {}

        public Key(EventSource source, String eventId) {
            this.source = source;
            this.eventId = eventId;
        }

        public EventSource getSource() {
            return source;
        }

        public String getEventId() {
            return eventId;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Key other && source == other.source && Objects.equals(eventId, other.eventId);
        }

        public int hashCode() {
            return Objects.hash(source, eventId);
        }
    }
}
