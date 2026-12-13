package com.mockmatch.invitation;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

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

    interface Participants {
        Long getSenderId();
        Long getReceiverId();
    }

    @Query("select i.sender.id as senderId, i.receiver.id as receiverId from Invitation i where i.id = :id")
    Optional<Participants> findParticipants(@Param("id") Long id);

    @Query("""
            select count(i) > 0 from Invitation i where i.status = :status and i.startTime = :start
            and ((i.sender.id = :a and i.receiver.id = :b) or (i.sender.id = :b and i.receiver.id = :a))
            """)
    boolean existsBetweenAt(@Param("a") Long a, @Param("b") Long b, @Param("start") Instant start,
                            @Param("status") InvitationStatus status);

    @Query("""
            select i from Invitation i where i.status = :status and i.startTime = :start
            and (i.sender.id = :userId or i.receiver.id = :userId) order by i.id
            """)
    List<Invitation> findForUserAt(@Param("userId") Long userId, @Param("start") Instant start,
                                   @Param("status") InvitationStatus status);

    @Query("""
            select i from Invitation i where i.status = com.mockmatch.invitation.InvitationStatus.PENDING
            and ((i.sender.id = :a and i.receiver.id = :b) or (i.sender.id = :b and i.receiver.id = :a))
            """)
    List<Invitation> findPendingBetween(@Param("a") Long a, @Param("b") Long b);

    List<Invitation> findBySenderIdOrderByCreatedAtDesc(Long senderId);

    List<Invitation> findByReceiverIdOrderByCreatedAtDesc(Long receiverId);

    List<Invitation> findAllByOrderByCreatedAtDesc();

    List<Invitation> findByStatusAndStartTimeLessThanEqual(InvitationStatus status, Instant time);

    List<Invitation> findByStatusAndEndTimeLessThanEqual(InvitationStatus status, Instant time);

    /** Lock due sessions until the observers and reminder timestamp commit together. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select i from Invitation i where i.status = com.mockmatch.invitation.InvitationStatus.CONFIRMED
            and i.startTime > :now and i.startTime <= :until and i.reminderSentAt is null
            order by i.id
            """)
    List<Invitation> findDueReminders(@Param("now") Instant now, @Param("until") Instant until);
}
