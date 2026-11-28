package com.mockmatch.profile;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface AvailabilityRepository extends JpaRepository<AvailabilitySlot, Long> {

    List<AvailabilitySlot> findByUserIdOrderByStartTimeAsc(Long userId);

    List<AvailabilitySlot> findByUserIdAndStartTimeAfterOrderByStartTimeAsc(Long userId, Instant after);

    List<AvailabilitySlot> findByUserIdInAndStartTimeAfter(Collection<Long> userIds, Instant after);

    boolean existsByUserIdAndStartTime(Long userId, Instant start);
}
