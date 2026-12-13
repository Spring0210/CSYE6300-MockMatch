package com.mockmatch;

import com.fasterxml.jackson.databind.JsonNode;
import com.mockmatch.invitation.Invitation;
import com.mockmatch.user.Topic;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Ranking strategies on the seeded data (Ben is in Los Angeles, Murphy and Kevin in New York). */
class StrategyApiTest extends ApiTestSupport {

    @Test
    void similarTimezonePutsKevinFirstAndReportsBensGap() throws Exception {
        JsonNode result = recommend(login("murphy"), "OOD", "timezone");
        assertEquals("timezone", result.get("strategy").asText());
        JsonNode partners = result.get("partners");
        assertEquals("Kevin", partners.get(0).get("displayName").asText());
        assertEquals(0, partners.get(0).get("timezoneGapMinutes").asInt());
        assertEquals("Ben", partners.get(1).get("displayName").asText());
        assertEquals(180, partners.get(1).get("timezoneGapMinutes").asInt());
        assertEquals("America/Los_Angeles", partners.get(1).get("timezone").asText());
    }

    @Test
    void fourStrategiesAreOfferedInOrder() throws Exception {
        List<String> keys = new ArrayList<>();
        recommend(login("murphy"), "OOD", "earliest").get("strategies").forEach(s -> keys.add(s.get("key").asText()));
        assertEquals(List.of("earliest", "most-slots", "timezone", "best-rated"), keys);
    }

    @Test
    void bestRatedAveragesOnlyScoredFeedbackAndKeepsAllEligiblePartners() throws Exception {
        String murphy = login("murphy");
        assertEquals("Ben", recommend(murphy, "OOD", "best-rated").at("/partners/0/displayName").asText());
        rate("ben", 4, 2);
        rate("kevin", 4, 3);
        rate("kevin", 5, 4);
        rate("kevin", null, 5);
        JsonNode partners = recommend(murphy, "OOD", "best-rated").get("partners");
        assertEquals(2, partners.size());
        assertEquals("Kevin", partners.get(0).get("displayName").asText());
        assertEquals(4.5, partners.get(0).get("averageRating").asDouble());
        assertEquals(2, partners.get(0).get("ratingCount").asInt());
        assertEquals(4.0, partners.get(1).get("averageRating").asDouble());
        assertEquals("Ben", recommend(murphy, "OOD", "earliest").at("/partners/0/displayName").asText());
    }

    private void rate(String recipient, Integer score, int daysAgo) {
        tx.executeWithoutResult(s -> {
            var murphy = userRepo.findById(userId("murphy")).orElseThrow();
            var partner = userRepo.findById(userId(recipient)).orElseThrow();
            Instant start = Instant.now().minus(Duration.ofDays(daysAgo));
            Invitation session = Invitation.builder().from(murphy).to(partner).topic(Topic.OOD)
                    .startingAt(start).createdAt(start.minusSeconds(3600)).build();
            session.accept(partner.getId(), start.minusSeconds(1800));
            session.advanceClock(session.getEndTime());
            session.leaveFeedback(murphy.getId(), "Thanks for the practice.", score, session.getEndTime());
            invitationRepo.save(session);
        });
    }
}
