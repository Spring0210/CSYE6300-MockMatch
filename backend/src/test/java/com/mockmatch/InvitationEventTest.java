package com.mockmatch;

import com.mockmatch.invitation.Invitation;
import com.mockmatch.invitation.InvitationStatus;
import com.mockmatch.notification.InvitationEvent;
import com.mockmatch.notification.InvitationEventPublisher;
import com.mockmatch.notification.InvitationEventType;
import com.mockmatch.notification.InvitationObserver;
import com.mockmatch.user.Topic;
import com.mockmatch.user.User;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Invitation records what happened; the publisher (Observer subject) fans events out to observers. */
class InvitationEventTest {
    private final User murphy = TestUsers.student(1, "Murphy", Set.of(Topic.OOD), Set.of(Topic.ALGORITHM));
    private final User ben = TestUsers.student(2, "Ben", Set.of(Topic.ALGORITHM), Set.of(Topic.OOD));
    private final Instant now = Instant.parse("2026-12-01T12:00:00Z");
    private final Instant start = now.plus(Duration.ofHours(8));

    private Invitation saved() {
        Invitation inv = Invitation.builder().from(murphy).to(ben).topic(Topic.OOD).startingAt(start)
                .createdAt(now).build();
        ReflectionTestUtils.setField(inv, "id", 10L);
        return inv;
    }

    @Test
    void builderRecordsCreatedBySender() {
        List<InvitationEvent> events = saved().drainEvents();
        assertEquals(1, events.size());
        InvitationEvent e = events.get(0);
        assertEquals(InvitationEventType.CREATED, e.type());
        assertEquals(1L, e.actorId());
        assertNull(e.previousStatus());
        assertEquals(10L, e.invitationId());
        assertEquals("Murphy", e.actorName());
        assertEquals(Topic.OOD, e.topic());
        assertEquals(start, e.startTime());
    }

    @Test
    void eachTransitionRecordsOneEventWithActorAndPreviousStatus() {
        Invitation inv = saved();
        inv.drainEvents();

        inv.accept(2L, now);
        InvitationEvent accepted = single(inv);
        assertEquals(InvitationEventType.ACCEPTED, accepted.type());
        assertEquals(2L, accepted.actorId());
        assertEquals(InvitationStatus.PENDING, accepted.previousStatus());

        inv.updateMeetingLink(1L, "https://zoom.us/j/1", now);
        InvitationEvent link = single(inv);
        assertEquals(InvitationEventType.MEETING_LINK_CHANGED, link.type());
        assertEquals(1L, link.actorId());
        assertEquals(2L, link.otherParticipant(1L));

        inv.advanceClock(inv.getEndTime());
        InvitationEvent completed = single(inv);
        assertEquals(InvitationEventType.COMPLETED, completed.type());
        assertNull(completed.actorId());
        assertTrue(completed.bySystem());
        assertEquals(InvitationStatus.CONFIRMED, completed.previousStatus());
    }

    @Test
    void reminderWindowIncludesExactlyOneHourButExcludesTheStartTime() {
        Invitation inv = saved();
        inv.accept(2L, now);
        inv.drainEvents();
        Instant due = start.minus(Duration.ofHours(1));
        inv.remindIfDue(due.minusSeconds(1));
        assertTrue(inv.drainEvents().isEmpty());

        inv.remindIfDue(due);
        InvitationEvent reminder = single(inv);
        assertEquals(InvitationEventType.REMINDER, reminder.type());
        assertTrue(reminder.bySystem());
        assertEquals(InvitationStatus.CONFIRMED, inv.getStatus());
        inv.remindIfDue(start.minusSeconds(1));
        assertTrue(inv.drainEvents().isEmpty());

        Invitation missed = saved();
        missed.accept(2L, now);
        missed.drainEvents();
        missed.remindIfDue(start);
        assertTrue(missed.drainEvents().isEmpty());
    }

    @Test
    void systemCancelHasNoActor() {
        Invitation inv = saved();
        inv.drainEvents();
        inv.cancel(null, "Time slot taken by another confirmed session", now);
        InvitationEvent e = single(inv);
        assertEquals(InvitationEventType.CANCELLED, e.type());
        assertTrue(e.bySystem());
        assertNull(e.actorName());
        assertEquals("Time slot taken by another confirmed session", e.note());
    }

    @Test
    void drainClearsEvents() {
        Invitation inv = saved();
        assertEquals(1, inv.drainEvents().size());
        assertTrue(inv.drainEvents().isEmpty());
    }

    @Test
    void publisherNotifiesAttachedObserversInOrderAndDetachStops() {
        List<String> calls = new ArrayList<>();
        InvitationObserver first = e -> calls.add("first:" + e.type());
        InvitationObserver second = e -> calls.add("second:" + e.type());
        InvitationEventPublisher publisher = new InvitationEventPublisher(List.of(first, second));

        publisher.publishAll(saved());
        assertEquals(List.of("first:CREATED", "second:CREATED"), calls);

        calls.clear();
        publisher.detach(first);
        Invitation inv = saved();
        inv.drainEvents();
        inv.decline(2L, "busy", now);
        publisher.publishAll(inv);
        assertEquals(List.of("second:DECLINED"), calls);
    }

    private static InvitationEvent single(Invitation inv) {
        List<InvitationEvent> events = inv.drainEvents();
        assertEquals(1, events.size(), "expected exactly one event but got " + events);
        return events.get(0);
    }
}
