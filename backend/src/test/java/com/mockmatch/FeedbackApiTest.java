package com.mockmatch;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Written feedback on the seeded completed Kevin -> Murphy session. */
class FeedbackApiTest extends ApiTestSupport {

    private JsonNode completedFor(String token, String box) throws Exception {
        for (JsonNode inv : body(get(token, "/api/invitations?box=" + box).andExpect(status().isOk()))) {
            if (inv.get("status").asText().equals("COMPLETED")) {
                return inv;
            }
        }
        throw new AssertionError("no completed session in " + box);
    }

    @Test
    void seededCompletedSessionInvitesFeedback() throws Exception {
        String murphy = login("murphy");
        JsonNode session = completedFor(murphy, "received");
        assertEquals("Kevin", session.get("sender").get("displayName").asText());
        assertTrue(session.get("allowedActions").toString().contains("LEAVE_FEEDBACK"));
        assertTrue(notificationTexts(murphy).contains("Your session with Kevin is complete. Leave feedback"));
    }

    @Test
    void seededCompletedSessionMatchesTheDemoProfiles() throws Exception {
        String murphy = login("murphy");
        JsonNode session = completedFor(murphy, "received");
        String topic = session.get("topic").asText();
        JsonNode kevinProfile = body(get(login("kevin"), "/api/me").andExpect(status().isOk()));
        JsonNode murphyProfile = body(get(murphy, "/api/me").andExpect(status().isOk()));
        assertTrue(kevinProfile.get("wantsToPractice").toString().contains(topic), "sender practises " + topic);
        assertTrue(murphyProfile.get("canCoach").toString().contains(topic), "receiver coaches " + topic);
        assertTrue(notificationTexts(murphy).contains("Kevin invited you to practise Algorithm"));
    }

    @Test
    void participantLeavesFeedbackOnceAndPartnerSeesIt() throws Exception {
        String murphy = login("murphy");
        String kevin = login("kevin");
        long id = completedFor(murphy, "received").get("id").asLong();
        String text = "Clear explanations; talk through complexity earlier";

        JsonNode mine = body(send(murphy, "POST", "/api/invitations/" + id + "/feedback", Map.of("text", "  " + text + " "))
                .andExpect(status().isOk()));
        assertEquals(text, mine.get("myFeedback").get("text").asText());
        assertTrue(mine.get("partnerFeedback").isNull());
        assertFalse(mine.get("allowedActions").toString().contains("LEAVE_FEEDBACK"));

        JsonNode theirs = completedFor(kevin, "sent");
        assertEquals(text, theirs.get("partnerFeedback").get("text").asText());
        assertTrue(theirs.get("myFeedback").isNull());
        assertTrue(notificationTexts(kevin).contains("Murphy left feedback on your session"));

        send(murphy, "POST", "/api/invitations/" + id + "/feedback", Map.of("text", "again"))
                .andExpect(status().isConflict());
    }

    @Test
    void feedbackIsValidatedAndPrivate() throws Exception {
        String murphy = login("murphy");
        long id = completedFor(murphy, "received").get("id").asLong();
        String url = "/api/invitations/" + id + "/feedback";

        send(murphy, "POST", url, Map.of("text", "   ")).andExpect(status().isBadRequest());
        send(murphy, "POST", url, Map.of("text", "x".repeat(1001))).andExpect(status().isBadRequest());
        send(login("ben"), "POST", url, Map.of("text", "Not my session")).andExpect(status().isForbidden());
    }

    @Test
    void feedbackIsRejectedBeforeTheSessionIsCompleted() throws Exception {
        String murphy = login("murphy");
        String slot = recommend(murphy, "OOD", "earliest").get("partners").get(0).get("earliestSlot").asText();
        long id = invite(murphy, "ben", "OOD", slot).get("id").asLong();
        send(murphy, "POST", "/api/invitations/" + id + "/feedback", Map.of("text", "Too early"))
                .andExpect(status().isConflict());
    }
}
