package com.service.web.repository;

import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.service.web.outbox.OutboxMessage;
import com.service.web.outbox.OutboxStatus;

public interface OutboxRepository extends JpaRepository<OutboxMessage, Long> {
    @Query(value = """
       SELECT * FROM outbox_messages
       WHERE status = 'PENDING' AND next_attempt_at <= :now
       ORDER BY next_attempt_at, id
       FOR UPDATE SKIP LOCKED """, nativeQuery = true)
    List<OutboxMessage> lockDue(@Param("now") Instant now, @Param("limit") int limit);

    long countByStatus(OutboxStatus status);
}
