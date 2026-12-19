package com.service.web.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.service.web.event.EventSource;
import com.service.web.event.ProcessedEvent;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, ProcessedEvent.Key> {
    @Modifying
    @Query(value = """
        INSERT INTO processed_events (source, event_id, event_type)
        VALUES (:source, :eventId, :eventType)
        ON CONFLICT (source, event_id) DO NOTHING""", nativeQuery = true)
    int insertIfAbsent(@Param("source") String source, @Param("eventId") String eventId, @Param("eventType") String eventType);

    default boolean markProcessed(EventSource source, String eventId, String eventType) {
        return insertIfAbsent(source.name(), eventId, eventType) == 1;
    }
}
