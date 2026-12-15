package com.onlinestore.auth.service.event;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OutboxEventRepository extends JpaRepository<OutboxEventEntity, Long> {

    List<OutboxEventEntity> findTop100ByAttemptsLessThanOrderByIdAsc(int maxAttempts);
}
