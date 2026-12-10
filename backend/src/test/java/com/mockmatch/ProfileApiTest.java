package com.mockmatch;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Bio, experience level and target roles on the profile and on recommendation cards. */
class ProfileApiTest extends ApiTestSupport {

    @Test
    void aboutFieldsRoundTripAndBlankClearsOnlyThatField() throws Exception {
        String ben = login("ben");
        JsonNode saved = body(send(ben, "PUT", "/api/me/profile",
                Map.of("bio", "Hi", "experienceLevel", "INTERMEDIATE", "targetRoles", "SRE"))
                .andExpect(status().isOk()));
        assertEquals("Hi", saved.get("bio").asText());
        assertEquals("INTERMEDIATE", saved.get("experienceLevel").asText());
        assertEquals("SRE", saved.get("targetRoles").asText());

        JsonNode cleared = body(send(ben, "PUT", "/api/me/profile", Map.of("bio", "")).andExpect(status().isOk()));
        assertTrue(cleared.get("bio").isNull());
        assertEquals("INTERMEDIATE", cleared.get("experienceLevel").asText());
        assertEquals("SRE", cleared.get("targetRoles").asText());

        JsonNode me = body(get(ben, "/api/me").andExpect(status().isOk()));
        assertTrue(me.get("bio").isNull());
        assertEquals("SRE", me.get("targetRoles").asText());
    }

    @Test
    void overlongAboutFieldsAreRejected() throws Exception {
        String ben = login("ben");
        send(ben, "PUT", "/api/me/profile", Map.of("bio", "x".repeat(501))).andExpect(status().isBadRequest());
        send(ben, "PUT", "/api/me/profile", Map.of("targetRoles", "x".repeat(121))).andExpect(status().isBadRequest());
    }

    @Test
    void recommendationCardsShowThePartnersAboutFields() throws Exception {
        JsonNode partners = recommend(login("murphy"), "OOD", "earliest").get("partners");
        JsonNode ben = partners.get(0);
        assertEquals("Ben", ben.get("displayName").asText());
        assertEquals("ADVANCED", ben.get("experienceLevel").asText());
        assertEquals("Full-stack SWE", ben.get("targetRoles").asText());
        assertFalse(ben.get("bio").asText().isBlank());
    }

    @Test
    void newAccountsStartWithoutAboutFields() throws Exception {
        Map<String, Object> req = new HashMap<>(Map.of("email", "ada@test.dev", "displayName", "Ada",
                "password", "password123", "timezone", "UTC", "wantsToPractice", List.of("BQ"), "canCoach", List.of()));
        JsonNode user = body(mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(req))).andExpect(status().is2xxSuccessful())).get("user");
        assertTrue(user.get("bio").isNull());
        assertTrue(user.get("experienceLevel").isNull());
        assertTrue(user.get("targetRoles").isNull());
    }
}
