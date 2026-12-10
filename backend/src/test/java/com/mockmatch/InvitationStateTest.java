package com.mockmatch;

import com.mockmatch.common.ApiException;
import com.mockmatch.invitation.Invitation;
import com.mockmatch.invitation.InvitationAction;
import com.mockmatch.invitation.InvitationStatus;
import com.mockmatch.invitation.state.IllegalTransitionException;
import com.mockmatch.user.Topic;
import com.mockmatch.user.User;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class InvitationStateTest {
    private final User murphy = TestUsers.student(1, "Murphy", Set.of(Topic.OOD), Set.of(Topic.ALGORITHM));
    private final User ben = TestUsers.student(2, "Ben", Set.of(Topic.ALGORITHM), Set.of(Topic.OOD));
    private final Instant now = Instant.parse("2026-12-01T12:00:00Z");
    private final Instant start = now.plus(Duration.ofHours(8));

    private Invitation pending() {
        return Invitation.builder().from(murphy).to(ben).topic(Topic.OOD).startingAt(start)
                .message("OOD parking lot?").createdAt(now).build();
    }

    @Test
    void builderCreatesPendingSixtyMinuteInvitation() {
        Invitation inv = pending();
        assertEquals(InvitationStatus.PENDING, inv.getStatus());
        assertEquals(start.plus(Duration.ofMinutes(60)), inv.getEndTime());
        assertThrows(IllegalArgumentException.class,
                () -> Invitation.builder().from(murphy).to(murphy).topic(Topic.OOD).startingAt(start).createdAt(now).build());
        assertThrows(NullPointerException.class,
                () -> Invitation.builder().from(murphy).to(ben).startingAt(start).createdAt(now).build());
    }

    @Test
    void receiverAcceptsThenBothCanSetLink() {
        Invitation inv = pending();
        assertEquals(Set.of(InvitationAction.ACCEPT, InvitationAction.DECLINE), inv.allowedActions(2L));
        assertEquals(Set.of(InvitationAction.CANCEL), inv.allowedActions(1L));

        inv.accept(2L, now);
        assertEquals(InvitationStatus.CONFIRMED, inv.getStatus());
        inv.updateMeetingLink(2L, "https://zoom.us/j/1", now);
        inv.updateMeetingLink(1L, "https://meet.google.com/abc-defg-hij", now);
        assertEquals("https://meet.google.com/abc-defg-hij", inv.getMeetingLink());
        assertEquals(Set.of(InvitationAction.UPDATE_LINK, InvitationAction.CANCEL), inv.allowedActions(1L));
    }

    @Test
    void onlyReceiverMayRespondAndOnlySenderMayWithdraw() {
        Invitation inv = pending();
        assertThrows(ApiException.class, () -> inv.accept(1L, now));
        assertThrows(ApiException.class, () -> inv.decline(3L, null, now));
        assertThrows(ApiException.class, () -> inv.cancel(2L, null, now));
        assertEquals(InvitationStatus.PENDING, inv.getStatus());
        inv.cancel(1L, "found someone else", now);
        assertEquals(InvitationStatus.CANCELLED, inv.getStatus());
        assertEquals("Withdrawn by sender: found someone else", inv.getStatusNote());
    }

    @Test
    void declinedIsTerminal() {
        Invitation inv = pending();
        inv.decline(2L, "busy", now);
        assertEquals(InvitationStatus.DECLINED, inv.getStatus());
        assertTrue(inv.allowedActions(1L).isEmpty());
        assertTrue(inv.allowedActions(2L).isEmpty());
        assertThrows(IllegalTransitionException.class, () -> inv.accept(2L, now));
        assertThrows(IllegalTransitionException.class, () -> inv.updateMeetingLink(2L, "https://zoom.us/j/1", now));
    }

    @Test
    void pendingCannotHaveMeetingLink() {
        assertThrows(IllegalTransitionException.class, () -> pending().updateMeetingLink(1L, "https://zoom.us/j/1", now));
    }

    @Test
    void pendingExpiresAtStartTime() {
        Invitation inv = pending();
        assertFalse(inv.advanceClock(start.minusSeconds(1)));
        assertTrue(inv.advanceClock(start));
        assertEquals(InvitationStatus.EXPIRED, inv.getStatus());
        assertThrows(IllegalTransitionException.class, () -> inv.accept(2L, start));
    }

    @Test
    void confirmedCompletesAtEndTimeAndCannotBeCancelledOnceStarted() {
        Invitation inv = pending();
        inv.accept(2L, now);
        assertThrows(ApiException.class, () -> inv.cancel(1L, "late", start.plusSeconds(60)));
        assertFalse(inv.advanceClock(inv.getEndTime().minusSeconds(1)));
        assertTrue(inv.advanceClock(inv.getEndTime()));
        assertEquals(InvitationStatus.COMPLETED, inv.getStatus());
        assertThrows(IllegalTransitionException.class, () -> inv.cancel(1L, null, inv.getEndTime()));
    }

    @Test
    void confirmedCanBeCancelledByEitherParticipantBeforeStart() {
        Invitation inv = pending();
        inv.accept(2L, now);
        inv.cancel(2L, "sick", now);
        assertEquals(InvitationStatus.CANCELLED, inv.getStatus());
        assertEquals("Cancelled by Ben: sick", inv.getStatusNote());
    }

    @Test
    void feedbackOnlyInCompletedOncePerParticipant() {
        Invitation inv = pending();
        assertThrows(IllegalTransitionException.class, () -> inv.leaveFeedback(1L, "Great session", now));
        inv.accept(2L, now);
        assertThrows(IllegalTransitionException.class, () -> inv.leaveFeedback(1L, "Great session", now));
        inv.advanceClock(inv.getEndTime());

        assertEquals(Set.of(InvitationAction.LEAVE_FEEDBACK), inv.allowedActions(1L));
        assertEquals(Set.of(InvitationAction.LEAVE_FEEDBACK), inv.allowedActions(2L));
        assertTrue(inv.allowedActions(3L).isEmpty());

        inv.leaveFeedback(1L, "Clear OOD walkthrough", inv.getEndTime());
        assertTrue(inv.hasFeedbackFrom(1L));
        assertEquals("Clear OOD walkthrough", inv.feedbackFrom(1L).orElseThrow().getText());
        assertTrue(inv.allowedActions(1L).isEmpty());
        assertEquals(Set.of(InvitationAction.LEAVE_FEEDBACK), inv.allowedActions(2L));

        ApiException twice = assertThrows(ApiException.class, () -> inv.leaveFeedback(1L, "again", inv.getEndTime()));
        assertEquals(409, twice.getStatus().value());
        ApiException stranger = assertThrows(ApiException.class, () -> inv.leaveFeedback(3L, "hi", inv.getEndTime()));
        assertEquals(403, stranger.getStatus().value());
    }
}
