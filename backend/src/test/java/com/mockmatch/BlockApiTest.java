package com.mockmatch;

import com.fasterxml.jackson.databind.JsonNode;
import com.mockmatch.invitation.InvitationStatus;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Blocking removes a pair from each other's recommendations and invitations, in both directions. */
class BlockApiTest extends ApiTestSupport {

    private List<String> partnerNames(String token, String topic) throws Exception {
        List<String> names = new ArrayList<>();
        recommend(token, topic, "earliest").get("partners").forEach(p -> names.add(p.get("displayName").asText()));
        return names;
    }

    @Test
    void blockHidesBothWaysAndStopsDirectInvites() throws Exception {
        String murphy = login("murphy");
        String ben = login("ben");
        String tonight = recommend(murphy, "OOD", "earliest").get("partners").get(0).get("earliestSlot").asText();

        JsonNode blocked = body(send(murphy, "POST", "/api/me/blocks", Map.of("userId", userId("ben")))
                .andExpect(status().isCreated()));
        assertEquals("Ben", blocked.get("displayName").asText());
        assertEquals(1, body(get(murphy, "/api/me/blocks")).size());

        assertEquals(List.of("Kevin"), partnerNames(murphy, "OOD"));
        assertFalse(partnerNames(ben, "ALGORITHM").contains("Murphy"));
        send(ben, "POST", "/api/invitations", Map.of("receiverId", userId("murphy"), "topic", "ALGORITHM", "start", tonight))
                .andExpect(status().isConflict());
        send(murphy, "POST", "/api/invitations", Map.of("receiverId", userId("ben"), "topic", "OOD", "start", tonight))
                .andExpect(status().isConflict());

        send(murphy, "DELETE", "/api/me/blocks/" + userId("ben"), null).andExpect(status().isNoContent());
        assertTrue(partnerNames(murphy, "OOD").contains("Ben"));
        assertEquals(0, body(get(murphy, "/api/me/blocks")).size());
    }

    @Test
    void blockingCancelsPendingInvitationsAndNotifiesBoth() throws Exception {
        String murphy = login("murphy");
        String ben = login("ben");
        String tonight = recommend(murphy, "OOD", "earliest").get("partners").get(0).get("earliestSlot").asText();
        long id = invite(murphy, "ben", "OOD", tonight).get("id").asLong();

        send(ben, "POST", "/api/me/blocks", Map.of("userId", userId("murphy"))).andExpect(status().isCreated());

        var inv = invitationRepo.findById(id).orElseThrow();
        assertEquals(InvitationStatus.CANCELLED, inv.getStatus());
        assertEquals("One of you is no longer available to practise together", inv.getStatusNote());
        String note = "Your OOD invitation with %s was cancelled: One of you is no longer available to practise together";
        assertTrue(notificationTexts(murphy).contains(note.formatted("Ben")));
        assertTrue(notificationTexts(ben).contains(note.formatted("Murphy")));
    }

    @Test
    void cannotBlockSelfOrAdmin() throws Exception {
        String murphy = login("murphy");
        send(murphy, "POST", "/api/me/blocks", Map.of("userId", userId("murphy"))).andExpect(status().isBadRequest());
        send(murphy, "POST", "/api/me/blocks", Map.of("userId", userId("admin"))).andExpect(status().isBadRequest());
        send(murphy, "POST", "/api/me/blocks", Map.of("userId", 99999)).andExpect(status().isNotFound());
    }
}
