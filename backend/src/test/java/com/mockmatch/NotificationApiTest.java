package com.mockmatch;

import com.fasterxml.jackson.databind.JsonNode;
import com.mockmatch.invitation.Invitation;
import com.mockmatch.invitation.InvitationStatus;
import com.mockmatch.profile.AvailabilityRepository;
import com.mockmatch.user.Topic;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Observer pattern end to end: every invitation change reaches the right inboxes and the audit log. */
class NotificationApiTest extends ApiTestSupport {

    @Autowired AvailabilityRepository slots;

    private String tonight(String murphy) throws Exception {
        return recommend(murphy, "OOD", "earliest").get("partners").get(0).get("earliestSlot").asText();
    }

    @Test
    void invitingNotifiesReceiverOnlyAndAuditsIt() throws Exception {
        String murphy = login("murphy");
        String ben = login("ben");
        String slot = tonight(murphy);
        int murphyBefore = notifications(murphy).size(); // seeded history
        long id = invite(murphy, "ben", "OOD", slot).get("id").asLong();

        JsonNode inbox = notifications(ben);
        assertEquals(1, inbox.size());
        assertEquals("Murphy invited you to practise OOD", inbox.get(0).get("text").asText());
        assertFalse(inbox.get(0).get("read").asBoolean());
        assertEquals(slot, inbox.get(0).get("sessionStart").asText());
        assertEquals(id, inbox.get(0).get("invitationId").asLong());
        assertEquals(murphyBefore, notifications(murphy).size());
        assertEquals(1, body(get(ben, "/api/notifications/unread-count")).get("count").asLong());

        JsonNode audit = body(get(login("admin"), "/api/admin/audit-log").andExpect(status().isOk()));
        boolean found = false;
        for (JsonNode row : audit) {
            found |= row.get("type").asText().equals("CREATED") && row.get("invitationId").asLong() == id;
        }
        assertTrue(found, "audit log should contain the CREATED event: " + audit);
    }

    @Test
    void acceptAutoCancelsAndNotifiesEveryone() throws Exception {
        String murphy = login("murphy");
        String ben = login("ben");
        String kevin = login("kevin");
        String t19 = recommend(murphy, "OOD", "most-slots").get("partners").get(0).get("earliestSlot").asText();
        send(ben, "POST", "/api/me/availability", Map.of("start", t19)).andExpect(status().isCreated());

        long toKevin = invite(murphy, "kevin", "OOD", t19).get("id").asLong();
        long fromBen = invite(ben, "murphy", "ALGORITHM", t19).get("id").asLong();
        send(murphy, "POST", "/api/invitations/" + fromBen + "/accept", null).andExpect(status().isOk());

        assertTrue(notificationTexts(ben).contains("Murphy accepted your invitation"));
        assertEquals(InvitationStatus.CANCELLED, invitationRepo.findById(toKevin).orElseThrow().getStatus());
        assertTrue(notificationTexts(kevin).contains(
                "Your OOD invitation with Murphy was cancelled: Time slot taken by another confirmed session"));
    }

    @Test
    void schedulerExpiryAndCompletionNotifyBothParticipants() throws Exception {
        tx.executeWithoutResult(s -> {
            var m = userRepo.findById(userId("murphy")).orElseThrow();
            var b = userRepo.findById(userId("ben")).orElseThrow();
            Instant past = Instant.now().minus(Duration.ofHours(3));
            Invitation stale = Invitation.builder().from(m).to(b).topic(Topic.OOD).startingAt(past)
                    .createdAt(past.minus(Duration.ofDays(1))).build();
            Invitation done = Invitation.builder().from(b).to(m).topic(Topic.ALGORITHM).startingAt(past)
                    .createdAt(past.minus(Duration.ofDays(1))).build();
            done.accept(m.getId(), past.minus(Duration.ofHours(1)));
            invitationRepo.save(stale);
            invitationRepo.save(done);
        });
        assertEquals(2, invitationService.refreshTimeBasedStatuses());

        List<String> murphy = notificationTexts(login("murphy"));
        List<String> ben = notificationTexts(login("ben"));
        assertTrue(murphy.contains("Your invitation with Ben expired without a response"), murphy::toString);
        assertTrue(murphy.contains("Your session with Ben is complete. Leave feedback"), murphy::toString);
        assertTrue(ben.contains("Your invitation with Murphy expired without a response"), ben::toString);
        assertTrue(ben.contains("Your session with Murphy is complete. Leave feedback"), ben::toString);
    }

    @Test
    void deletingASlotNotifiesBothAboutTheCancelledInvitation() throws Exception {
        String murphy = login("murphy");
        String ben = login("ben");
        String slot = tonight(murphy);
        invite(murphy, "ben", "OOD", slot);
        long slotId = -1;
        for (JsonNode s : body(get(ben, "/api/me/availability"))) {
            if (s.get("start").asText().equals(slot)) {
                slotId = s.get("id").asLong();
            }
        }
        send(ben, "DELETE", "/api/me/availability/" + slotId, null).andExpect(status().isNoContent());

        String expected = "Your OOD invitation with Ben was cancelled: " + Invitation.AVAILABILITY_REMOVED;
        assertTrue(notificationTexts(murphy).contains(expected), () -> "murphy: " + expected);
        assertTrue(notificationTexts(ben).contains(
                "Your OOD invitation with Murphy was cancelled: " + Invitation.AVAILABILITY_REMOVED));
    }

    @Test
    void notificationsArePrivateAndCanBeMarkedRead() throws Exception {
        String murphy = login("murphy");
        String ben = login("ben");
        invite(murphy, "ben", "OOD", tonight(murphy));
        long id = notifications(ben).get(0).get("id").asLong();

        send(murphy, "POST", "/api/notifications/" + id + "/read", null).andExpect(status().isNotFound());
        assertEquals(1, body(get(ben, "/api/notifications/unread-count")).get("count").asLong());

        send(ben, "POST", "/api/notifications/" + id + "/read", null).andExpect(status().isNoContent());
        assertEquals(0, body(get(ben, "/api/notifications/unread-count")).get("count").asLong());
        assertTrue(notifications(ben).get(0).get("read").asBoolean());
        send(ben, "POST", "/api/notifications/read-all", null).andExpect(status().isNoContent());
    }

    @Test
    void acceptingAnExpiredInvitationNotifiesBothPeople() throws Exception {
        String murphy = login("murphy");
        String ben = login("ben");
        long id = invite(murphy, "ben", "OOD", tonight(murphy)).get("id").asLong();
        tx.executeWithoutResult(s -> {
            Invitation inv = invitationRepo.findById(id).orElseThrow();
            Instant past = Instant.now().minus(Duration.ofMinutes(5));
            ReflectionTestUtils.setField(inv, "startTime", past);
            ReflectionTestUtils.setField(inv, "endTime", past.plus(Invitation.SESSION_LENGTH));
        });

        send(ben, "POST", "/api/invitations/" + id + "/accept", null).andExpect(status().isConflict());

        assertTrue(notificationTexts(murphy).contains("Your invitation with Ben expired without a response"));
        assertTrue(notificationTexts(ben).contains("Your invitation with Murphy expired without a response"));
    }

    @Test
    void acceptingAfterASlotWasRemovedNotifiesBothPeople() throws Exception {
        String murphy = login("murphy");
        String ben = login("ben");
        String start = tonight(murphy);
        long id = invite(murphy, "ben", "OOD", start).get("id").asLong();
        // Data written by older versions could lose a slot while its invitation stayed pending.
        long benId = userRepo.findByEmailIgnoreCase("ben@mockmatch.dev").orElseThrow().getId();
        slots.findByUserIdOrderByStartTimeAsc(benId).stream()
                .filter(slot -> slot.getStartTime().equals(Instant.parse(start)))
                .forEach(slot -> slots.deleteById(slot.getId()));

        send(ben, "POST", "/api/invitations/" + id + "/accept", null).andExpect(status().isConflict());

        String note = "Your OOD invitation with %s was cancelled: " + Invitation.AVAILABILITY_REMOVED;
        assertTrue(notificationTexts(murphy).contains(note.formatted("Ben")));
        assertTrue(notificationTexts(ben).contains(note.formatted("Murphy")));
    }

    @Test
    void failedActionLeavesNoNotification() throws Exception {
        String murphy = login("murphy");
        String ben = login("ben");
        List<String> murphyBefore = notificationTexts(murphy); // seeded history
        long id = invite(murphy, "ben", "OOD", tonight(murphy)).get("id").asLong();
        tx.executeWithoutResult(s -> {
            Invitation inv = invitationRepo.findById(id).orElseThrow();
            Instant past = Instant.now().minus(Duration.ofMinutes(5));
            ReflectionTestUtils.setField(inv, "startTime", past);
            ReflectionTestUtils.setField(inv, "endTime", past.plus(Invitation.SESSION_LENGTH));
        });

        send(ben, "POST", "/api/invitations/" + id + "/decline", null).andExpect(status().isConflict());

        assertEquals(murphyBefore, notificationTexts(murphy));
        assertEquals(List.of("Murphy invited you to practise OOD"), notificationTexts(ben));
    }

    @Test
    void auditLogIsAdminOnly() throws Exception {
        get(login("murphy"), "/api/admin/audit-log").andExpect(status().isForbidden());
    }
}
