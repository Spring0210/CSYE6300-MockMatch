package com.mockmatch.block;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface UserBlockRepository extends JpaRepository<UserBlock, Long> {

    List<UserBlock> findByBlockerIdOrderByCreatedAtDesc(Long blockerId);

    Optional<UserBlock> findByBlockerIdAndBlockedId(Long blockerId, Long blockedId);

    @Query("select b.blocked.id from UserBlock b where b.blocker.id = :userId")
    List<Long> idsBlockedBy(@Param("userId") Long userId);

    @Query("select b.blocker.id from UserBlock b where b.blocked.id = :userId")
    List<Long> idsWhoBlocked(@Param("userId") Long userId);

    /** Everyone the user may not be matched with: people they blocked and people who blocked them. */
    default Set<Long> partnerIdsBlockedWith(Long userId) {
        Set<Long> ids = new HashSet<>(idsBlockedBy(userId));
        ids.addAll(idsWhoBlocked(userId));
        return ids;
    }
}
