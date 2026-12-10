package com.mockmatch;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The third ranking strategy, on the seeded data (Ben is in Los Angeles; Murphy and Kevin in New York). */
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
    void threeStrategiesAreOfferedInOrder() throws Exception {
        List<String> keys = new ArrayList<>();
        recommend(login("murphy"), "OOD", "earliest").get("strategies").forEach(s -> keys.add(s.get("key").asText()));
        assertEquals(List.of("earliest", "most-slots", "timezone"), keys);
    }
}
