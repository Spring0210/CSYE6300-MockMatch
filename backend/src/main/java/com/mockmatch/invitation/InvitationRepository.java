package com.mockmatch.invitation;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface InvitationRepository extends JpaRepository<Invitation, Long> {

    /** Invitations in the given status that involve any of the users and overlap [start, end). */
    @Query("""
            select i from Invitation i
            where i.status = :status
              and (i.sender.id in :userIds or i.receiver.id in :userIds)
              and i.startTime < :end and i.endTime > :start
            """)
    List<Invitation> findOverlapping(@Param("status") InvitationStatus status,
                                     @Param("userIds") Collection<Long> userIds,
                                     @Param("start") Instant start, @Param("end") Instant end);

    @Query("""
            select i from Invitation i
            where i.status = :status and (i.sender.id in :userIds or i.receiver.id in :userIds)
              and i.endTime > :after
            """)
    List<Invitation> findActiveFor(@Param("status") InvitationStatus status,
                                   @Param("userIds") Collection<Long> userIds,
                                   @Param("after") Instant after);

    boolean existsBySenderIdAndReceiverIdAndStartTimeAndStatus(Long senderId, Long receiverId, Instant start,
                                                               InvitationStatus status);

    List<Invitation> findBySenderIdOrderByCreatedAtDesc(Long senderId);

    List<Invitation> findByReceiverIdOrderByCreatedAtDesc(Long receiverId);

    List<Invitation> findAllByOrderByCreatedAtDesc();

    List<Invitation> findByStatusAndStartTimeLessThanEqual(InvitationStatus status, Instant time);

    List<Invitation> findByStatusAndEndTimeLessThanEqual(InvitationStatus status, Instant time);
}
