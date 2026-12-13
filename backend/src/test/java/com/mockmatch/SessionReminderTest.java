package com.mockmatch;

import com.fasterxml.jackson.databind.JsonNode;
import com.mockmatch.invitation.Invitation;
import com.mockmatch.user.Topic;
import com.mockmatch.user.User;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SessionReminderTest extends ApiTestSupport {

    @Test
    void repeatedTicksNotifyEachParticipantOnceAndAuditOnlyTheDueSession() throws Exception {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MINUTES);
        Instant start = now.plus(30, ChronoUnit.MINUTES);
        long id = tx.execute(s -> {
            User m = userRepo.findById(userId("murphy")).orElseThrow();
            User b = userRepo.findById(userId("ben")).orElseThrow();
            Instant earlier = now.minus(3, ChronoUnit.HOURS);
            Invitation due = session(m, b, start);
            due.accept(b.getId(), earlier);
            Invitation cancelled = session(m, b, start);
            cancelled.accept(b.getId(), earlier);
            cancelled.cancel(m.getId(), "Cannot attend", earlier.plusSeconds(1));
            Invitation later = session(m, b, now.plus(2, ChronoUnit.HOURS));
            later.accept(b.getId(), earlier);
            Invitation underway = session(m, b, now.minus(30, ChronoUnit.MINUTES));
            underway.accept(b.getId(), earlier);
            invitationRepo.saveAll(List.of(due, cancelled, later, underway, session(m, b, start)));
            return due.getId();
        });

        invitationService.sendDueReminders();
        invitationService.sendDueReminders(); // distinct transactions, including a fresh read

        for (String who : List.of("murphy", "ben")) {
            List<JsonNode> messages = reminders(notifications(login(who)));
            assertEquals(1, messages.size());
            JsonNode msg = messages.get(0);
            assertEquals(id, msg.get("invitationId").asLong());
            assertEquals(start, Instant.parse(msg.get("sessionStart").asText()));
            assertFalse(msg.get("read").asBoolean());
            assertTrue(msg.get("text").asText().contains(who.equals("ben") ? "Murphy" : "Ben"));
        }
        assertTrue(reminders(notifications(login("kevin"))).isEmpty());
        List<JsonNode> audit = reminders(body(get(login("admin"), "/api/admin/audit-log")
                .andExpect(status().isOk())));
        assertEquals(1, audit.size());
        assertEquals(id, audit.get(0).get("invitationId").asLong());
        assertTrue(audit.get(0).get("actorId").isNull());
    }

    @Test
    void confirmingInsideTheWindowSendsTheReminderImmediatelyAndSkipsTheNextTick() throws Exception {
        String murphy = login("murphy");
        String ben = login("ben");
        String start = Instant.now().plus(20, ChronoUnit.MINUTES).truncatedTo(ChronoUnit.MINUTES).toString();
        for (String token : List.of(murphy, ben)) {
            send(token, "POST", "/api/me/availability", Map.of("start", start))
                    .andExpect(status().isCreated());
        }
        long id = invite(murphy, "ben", "OOD", start).get("id").asLong();
        send(ben, "POST", "/api/invitations/" + id + "/accept", null).andExpect(status().isOk());
        assertEquals(1, reminders(notifications(ben)).size());
        invitationService.sendDueReminders();
        assertEquals(1, reminders(notifications(ben)).size());
        assertEquals(1, reminders(notifications(murphy)).size());
    }

    private static Invitation session(User m, User b, Instant start) {
        return Invitation.builder().from(m).to(b).topic(Topic.OOD).startingAt(start)
                .createdAt(start.minus(1, ChronoUnit.DAYS)).build();
    }

    private static List<JsonNode> reminders(JsonNode rows) {
        List<JsonNode> result = new ArrayList<>();
        for (JsonNode row : rows) {
            if ("REMINDER".equals(row.get("type").asText())) {
                result.add(row);
            }
        }
        return result;
    }
}
