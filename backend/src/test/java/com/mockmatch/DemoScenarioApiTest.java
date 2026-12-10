package com.mockmatch;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mockmatch.invitation.Invitation;
import com.mockmatch.invitation.InvitationRepository;
import com.mockmatch.invitation.InvitationService;
import com.mockmatch.invitation.InvitationStatus;
import com.mockmatch.profile.AvailabilityRepository;
import com.mockmatch.user.Topic;
import com.mockmatch.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** End-to-end API test of the team's acceptance scenario, on an in-memory H2 database. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class DemoScenarioApiTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired InvitationRepository invitationRepo;
    @Autowired AvailabilityRepository slots;
    @Autowired UserRepository userRepo;
    @Autowired InvitationService invitationService;
    @Autowired TransactionTemplate tx;

    // ------------------------------------------------------------------ helpers

    private String login(String who) throws Exception {
        return body(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("email", who + "@mockmatch.dev", "password", "password123"))))
                .andExpect(status().isOk())).get("token").asText();
    }

    private JsonNode body(ResultActions r) throws Exception {
        return json.readTree(r.andReturn().getResponse().getContentAsString());
    }

    private ResultActions get(String token, String url) throws Exception {
        return mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(url)
                .header("Authorization", "Bearer " + token));
    }

    private ResultActions send(String token, String method, String url, Object payload) throws Exception {
        var req = request(org.springframework.http.HttpMethod.valueOf(method), url)
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON);
        if (payload != null) {
            req.content(json.writeValueAsString(payload));
        }
        return mvc.perform(req);
    }

    private JsonNode recommend(String token, String strategy) throws Exception {
        return body(get(token, "/api/recommendations?topic=OOD&strategy=" + strategy).andExpect(status().isOk()));
    }

    private long userId(String name) {
        return userRepo.findByEmailIgnoreCase(name + "@mockmatch.dev").orElseThrow().getId();
    }

    private JsonNode invite(String token, String receiver, String start) throws Exception {
        return body(send(token, "POST", "/api/invitations",
                Map.of("receiverId", userId(receiver), "topic", "OOD", "start", start, "message", "Let's practise OOD"))
                .andExpect(status().isCreated()));
    }

    // ------------------------------------------------------------------ tests

    @Test
    void simultaneousReciprocalInvitesExposeTheSinglePendingInvitationOnBothProfiles() throws Exception {
        String murphy = login("murphy");
        String ben = login("ben");
        String start = recommend(murphy, "earliest").get("partners").get(0).get("earliestSlot").asText();
        Map<String, Object> toBen = Map.of("receiverId", userId("ben"), "topic", "OOD", "start", start);
        Map<String, Object> toMurphy = Map.of("receiverId", userId("murphy"), "topic", "ALGORITHM", "start", start);
        List<Integer> results = race(
                () -> send(murphy, "POST", "/api/invitations", toBen).andReturn().getResponse().getStatus(),
                () -> send(ben, "POST", "/api/invitations", toMurphy).andReturn().getResponse().getStatus());
        assertEquals(List.of(201, 409), results.stream().sorted().toList());

        boolean murphySent = results.get(0) == 201;
        String sender = murphySent ? murphy : ben;
        String receiver = murphySent ? ben : murphy;
        String senderTopic = murphySent ? "OOD" : "ALGORITHM";
        String receiverTopic = murphySent ? "ALGORITHM" : "OOD";
        JsonNode sentHistory = body(get(sender, "/api/invitations?box=sent").andExpect(status().isOk()));
        assertEquals(1, sentHistory.size());
        long id = sentHistory.get(0).get("id").asLong();
        String recPath = "/api/recommendations?strategy=earliest&topic=";
        JsonNode senderCard = body(get(sender, recPath + senderTopic)).get("partners").get(0);
        JsonNode receiverCard = body(get(receiver, recPath + receiverTopic)).get("partners").get(0);
        assertEquals(start, senderCard.get("invitedSlots").get(0).asText());
        assertEquals(0, senderCard.get("receivedInvitations").size());
        assertEquals(0, receiverCard.get("invitedSlots").size());
        assertEquals(1, receiverCard.get("receivedInvitations").size());
        assertEquals(start, receiverCard.get("receivedInvitations").get(0).get("start").asText());
        assertEquals(id, receiverCard.get("receivedInvitations").get(0).get("invitationId").asLong());

        send(receiver, "POST", "/api/invitations/" + id + "/decline", null).andExpect(status().isOk());
        assertTrue(body(get(receiver, recPath + receiverTopic)).get("partners").get(0).get("receivedInvitations").isEmpty());
        send(receiver, "POST", "/api/invitations", murphySent ? toMurphy : toBen).andExpect(status().isCreated());
    }

    @Test
    void removingAvailabilityCancelsIncomingAndOutgoingOnlyAtTheRemovedStart() throws Exception {
        String murphy = login("murphy");
        String ben = login("ben");
        JsonNode slot = body(get(murphy, "/api/me/availability")).get(0);
        String start = slot.get("start").asText();
        String offsetStart = Instant.parse(start).plusSeconds(1800).toString();
        send(login("kevin"), "POST", "/api/me/availability", Map.of("start", start)).andExpect(status().isCreated());
        for (String token : List.of(ben, murphy)) {
            send(token, "POST", "/api/me/availability", Map.of("start", offsetStart)).andExpect(status().isCreated());
        }
        long incoming = body(send(ben, "POST", "/api/invitations", Map.of("receiverId", userId("murphy"),
                "topic", "ALGORITHM", "start", start)).andExpect(status().isCreated())).get("id").asLong();
        long outgoing = invite(murphy, "kevin", start).get("id").asLong();
        long other = invite(murphy, "ben", offsetStart).get("id").asLong();

        send(murphy, "DELETE", "/api/me/availability/" + slot.get("id").asLong(), null).andExpect(status().isNoContent());
        send(murphy, "POST", "/api/me/availability", Map.of("start", start)).andExpect(status().isCreated());
        JsonNode history = body(get(murphy, "/api/invitations"));
        for (long id : List.of(incoming, outgoing)) {
            assertEquals("CANCELLED", findById(history, id).get("status").asText());
            assertEquals(Invitation.AVAILABILITY_REMOVED, findById(history, id).get("statusNote").asText());
        }
        assertEquals("PENDING", findById(history, other).get("status").asText());
        String accept = "/api/invitations/" + incoming + "/accept";
        JsonNode closed = body(send(murphy, "POST", accept, null).andExpect(status().isConflict()));
        assertTrue(closed.get("error").asText().contains(Invitation.AVAILABILITY_REMOVED));
        JsonNode unrelated = body(send(login("kevin"), "POST", accept, null).andExpect(status().isForbidden()));
        assertFalse(unrelated.get("error").asText().contains(Invitation.AVAILABILITY_REMOVED));
    }

    @ParameterizedTest
    @ValueSource(strings = {"murphy", "ben"})
    void acceptingALegacyPendingInvitationWithAMissingSlotPersistsItsCancellation(String removedBy) throws Exception {
        String murphy = login("murphy");
        String ben = login("ben");
        String start = recommend(murphy, "earliest").get("partners").get(0).get("earliestSlot").asText();
        long id = invite(murphy, "ben", start).get("id").asLong();
        // Data written by older versions could lose a slot while its invitation stayed pending.
        var slot = slots.findByUserIdOrderByStartTimeAsc(userId(removedBy)).get(0);
        slots.deleteById(slot.getId());
        send(murphy, "POST", "/api/invitations/" + id + "/accept", null).andExpect(status().isForbidden());
        assertEquals(InvitationStatus.PENDING, invitationRepo.findById(id).orElseThrow().getStatus());
        send(ben, "POST", "/api/invitations/" + id + "/accept", null).andExpect(status().isConflict());
        JsonNode saved = findById(body(get(murphy, "/api/invitations?box=sent")), id);
        assertEquals("CANCELLED", saved.get("status").asText());
        assertEquals(Invitation.AVAILABILITY_REMOVED, saved.get("statusNote").asText());
        assertTrue(saved.get("allowedActions").isEmpty());
    }

    @Test
    void acceptingAndRemovingTheSameSlotCannotBothSucceed() throws Exception {
        String murphy = login("murphy");
        String ben = login("ben");
        JsonNode slot = body(get(murphy, "/api/me/availability")).get(0);
        String start = slot.get("start").asText();
        long id = invite(murphy, "ben", start).get("id").asLong();
        List<Integer> results = race(
                () -> send(ben, "POST", "/api/invitations/" + id + "/accept", null).andReturn().getResponse().getStatus(),
                () -> send(murphy, "DELETE", "/api/me/availability/" + slot.get("id").asLong(), null).andReturn().getResponse().getStatus());
        boolean accepted = results.get(0) == 200;
        assertEquals(accepted ? List.of(200, 409) : List.of(409, 204), results);
        assertEquals(accepted, slots.existsByUserIdAndStartTime(userId("murphy"), Instant.parse(start)));
        assertEquals(accepted ? InvitationStatus.CONFIRMED : InvitationStatus.CANCELLED,
                invitationRepo.findById(id).orElseThrow().getStatus());
    }

    private List<Integer> race(Callable<Integer> first, Callable<Integer> second) throws Exception {
        var workers = Executors.newFixedThreadPool(2);
        var gate = new CyclicBarrier(2);
        try {
            var a = workers.submit(() -> { gate.await(5, TimeUnit.SECONDS); return first.call(); });
            var b = workers.submit(() -> { gate.await(5, TimeUnit.SECONDS); return second.call(); });
            return List.of(a.get(10, TimeUnit.SECONDS), b.get(10, TimeUnit.SECONDS));
        } finally {
            workers.shutdownNow();
        }
    }

    @Test
    void strategySwitchChangesTopPartner() throws Exception {
        String murphy = login("murphy");
        JsonNode earliest = recommend(murphy, "earliest");
        assertEquals("Ben", earliest.get("partners").get(0).get("displayName").asText());
        assertEquals(1, earliest.get("partners").get(0).get("commonSlotCount").asInt());
        assertEquals(2, earliest.get("partners").size());

        JsonNode most = recommend(murphy, "most-slots");
        assertEquals("Kevin", most.get("partners").get(0).get("displayName").asText());
        assertEquals(3, most.get("partners").get(0).get("commonSlotCount").asInt());
    }

    @Test
    void changingPracticeTopicsInvalidatesARecommendationAndItsInvitation() throws Exception {
        String murphy = login("murphy");
        JsonNode ben = recommend(murphy, "earliest").get("partners").get(0);
        assertEquals("Ben", ben.get("displayName").asText());
        assertTrue(ben.get("reason").asText().contains("OOD"));
        assertTrue(ben.get("reason").asText().contains("Algorithm"));

        // Ben now wants and offers only Algorithm, so neither route matches Murphy's OOD request.
        send(login("ben"), "PUT", "/api/me/profile", Map.of("canCoach", List.of("ALGORITHM")))
                .andExpect(status().isOk());
        for (String strategy : List.of("earliest", "most-slots")) {
            JsonNode partners = recommend(murphy, strategy).get("partners");
            assertEquals(1, partners.size());
            assertEquals("Kevin", partners.get(0).get("displayName").asText());
        }

        send(murphy, "POST", "/api/invitations", Map.of("receiverId", ben.get("partnerId").asLong(),
                "topic", "OOD", "start", ben.get("commonSlots").get(0).asText()))
                .andExpect(status().isConflict());
        assertEquals(0, body(get(murphy, "/api/invitations?box=sent").andExpect(status().isOk())).size());
    }

    @Test
    void twoStudentsCanBookTheSameTopicWithoutOfferingToCoach() throws Exception {
        String murphy = login("murphy");
        String ben = login("ben");
        for (String participant : List.of(murphy, ben)) {
            send(participant, "PUT", "/api/me/profile", Map.of("wantsToPractice", List.of("OOD"),
                    "canCoach", List.of())).andExpect(status().isOk());
        }
        JsonNode partners = recommend(murphy, "earliest").get("partners");
        assertEquals(1, partners.size());
        JsonNode partner = partners.get(0);
        assertEquals(userId("ben"), partner.get("partnerId").asLong());
        assertEquals(userId("murphy"), recommend(ben, "most-slots").get("partners").get(0).get("partnerId").asLong());
        JsonNode invitation = invite(murphy, "ben", partner.get("commonSlots").get(0).asText());
        JsonNode confirmed = body(send(ben, "POST", "/api/invitations/" + invitation.get("id").asLong()
                + "/accept", null).andExpect(status().isOk()));
        assertEquals("CONFIRMED", confirmed.get("status").asText());
        assertEquals("OOD", confirmed.get("topic").asText());
    }

    @Test
    void behavioralPracticeWorksFromRegistrationThroughConfirmedSessionHistory() throws Exception {
        String murphy = login("murphy");
        JsonNode original = recommend(murphy, "earliest").get("partners").get(0);
        String start = original.get("earliestSlot").asText();
        send(murphy, "PUT", "/api/me/profile", Map.of("wantsToPractice", List.of("OOD", "BQ"),
                "canCoach", List.of("ALGORITHM", "OOD"))).andExpect(status().isOk());

        JsonNode partner = body(mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("email", "bq@mockmatch.dev", "displayName", "BQ Partner",
                        "password", "password123", "wantsToPractice", List.of("BQ"), "canCoach", List.of()))))
                .andExpect(status().isCreated()));
        String partnerToken = partner.get("token").asText();
        send(partnerToken, "POST", "/api/me/availability", Map.of("start", start)).andExpect(status().isCreated());
        String path = "/api/recommendations?topic=BQ&strategy=";
        JsonNode common = body(get(murphy, path + "earliest").andExpect(status().isOk())).get("partners");
        assertEquals(1, common.size());
        assertTrue(common.get(0).get("reason").asText().contains("Both want to practise BQ"));
        assertEquals(start, common.get(0).get("earliestSlot").asText());

        // The same partner can alternatively coach BQ and practise either of Murphy's two coaching topics.
        send(partnerToken, "PUT", "/api/me/profile", Map.of("wantsToPractice", List.of("ALGORITHM", "OOD"),
                "canCoach", List.of("BQ"))).andExpect(status().isOk());
        JsonNode exchange = body(get(murphy, path + "most-slots").andExpect(status().isOk())).get("partners").get(0);
        assertEquals(common.get(0).get("partnerId"), exchange.get("partnerId"));
        assertTrue(exchange.get("reason").asText().contains("Algorithm or OOD"));

        JsonNode invite = body(send(murphy, "POST", "/api/invitations", Map.of("receiverId",
                exchange.get("partnerId").asLong(), "start", start, "topic", "BQ")).andExpect(status().isCreated()));
        long id = invite.get("id").asLong();
        send(partnerToken, "POST", "/api/invitations/" + id + "/accept", null).andExpect(status().isOk());
        JsonNode saved = findById(body(get(murphy, "/api/invitations?box=sent").andExpect(status().isOk())), id);
        assertEquals("BQ", saved.get("topic").asText());
        assertEquals("CONFIRMED", saved.get("status").asText());
    }

    @Test
    void benChangingAvailabilityIsReflectedInMurphysRecommendations() throws Exception {
        String ben = login("ben");
        JsonNode benSlots = body(get(ben, "/api/me/availability").andExpect(status().isOk()));
        JsonNode murphyKevinSlot = recommend(login("murphy"), "most-slots").get("partners").get(0).get("commonSlots").get(1);
        send(ben, "POST", "/api/me/availability", Map.of("start", murphyKevinSlot.asText())).andExpect(status().isCreated());
        send(ben, "POST", "/api/me/availability", Map.of("start", murphyKevinSlot.asText())).andExpect(status().isConflict());

        JsonNode after = recommend(login("murphy"), "earliest");
        JsonNode benRec = after.get("partners").get(0);
        assertEquals("Ben", benRec.get("displayName").asText());
        assertEquals(2, benRec.get("commonSlotCount").asInt());

        long tonightSlotId = benSlots.get(0).get("id").asLong();
        send(ben, "DELETE", "/api/me/availability/" + tonightSlotId, null).andExpect(status().isNoContent());
        assertEquals(1, recommend(login("murphy"), "earliest").get("partners").get(1).get("commonSlotCount").asInt());
    }

    @Test
    void acceptDeclineAndMeetingLinkFlow() throws Exception {
        String murphy = login("murphy");
        JsonNode recs = recommend(murphy, "earliest").get("partners");
        String tonight = recs.get(0).get("earliestSlot").asText();      // Ben
        String tomorrow = recs.get(1).get("earliestSlot").asText();     // Kevin

        long toBen = invite(murphy, "ben", tonight).get("id").asLong();
        long toKevin = invite(murphy, "kevin", tomorrow).get("id").asLong();
        send(murphy, "POST", "/api/invitations", Map.of("receiverId", userId("ben"), "topic", "OOD", "start", tonight))
                .andExpect(status().isConflict()); // duplicate

        String ben = login("ben");
        JsonNode received = body(get(ben, "/api/invitations?box=received"));
        assertEquals("PENDING", received.get(0).get("status").asText());
        assertTrue(received.get(0).get("allowedActions").toString().contains("ACCEPT"));

        send(murphy, "POST", "/api/invitations/" + toBen + "/accept", null).andExpect(status().isForbidden());
        send(ben, "POST", "/api/invitations/" + toBen + "/accept", null).andExpect(status().isOk());
        send(ben, "PUT", "/api/invitations/" + toBen + "/meeting-link", Map.of("meetingLink", "http://evil.example.com"))
                .andExpect(status().isBadRequest());
        send(ben, "PUT", "/api/invitations/" + toBen + "/meeting-link", Map.of("meetingLink", "https://zoom.us/j/123456"))
                .andExpect(status().isOk());

        JsonNode murphyView = body(get(murphy, "/api/invitations?box=sent"));
        JsonNode benInvite = findById(murphyView, toBen);
        assertEquals("CONFIRMED", benInvite.get("status").asText());
        assertEquals("https://zoom.us/j/123456", benInvite.get("meetingLink").asText());

        String kevin = login("kevin");
        send(kevin, "POST", "/api/invitations/" + toKevin + "/decline", Map.of("reason", "exam tomorrow"))
                .andExpect(status().isOk());
        JsonNode kevinInvite = findById(body(get(murphy, "/api/invitations")), toKevin);
        assertEquals("DECLINED", kevinInvite.get("status").asText());
        assertEquals(0, kevinInvite.get("allowedActions").size());
        send(kevin, "POST", "/api/invitations/" + toKevin + "/accept", null).andExpect(status().isConflict());
        send(kevin, "PUT", "/api/invitations/" + toKevin + "/meeting-link", Map.of("meetingLink", "https://zoom.us/j/1"))
                .andExpect(status().isConflict());

        // The confirmed slot disappears from both people's free slots in recommendations.
        assertEquals(1, recommend(murphy, "earliest").get("partners").size());
    }

    @Test
    void acceptingCancelsOtherPendingInvitationsForTheSameSlot() throws Exception {
        String murphy = login("murphy");
        String tomorrow19 = recommend(murphy, "most-slots").get("partners").get(0).get("earliestSlot").asText();
        // A second OOD coach who is also free at that slot.
        String alice = body(mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("email", "alice@mockmatch.dev", "displayName", "Alice",
                        "password", "password123", "wantsToPractice", new String[]{"ALGORITHM"},
                        "canCoach", new String[]{"OOD"}))))
                .andExpect(status().isCreated())).get("token").asText();
        send(alice, "POST", "/api/me/availability", Map.of("start", tomorrow19)).andExpect(status().isCreated());

        long toKevin = invite(murphy, "kevin", tomorrow19).get("id").asLong();
        long toAlice = invite(murphy, "alice", tomorrow19).get("id").asLong();

        send(login("kevin"), "POST", "/api/invitations/" + toKevin + "/accept", null).andExpect(status().isOk());
        JsonNode aliceInvite = findById(body(get(alice, "/api/invitations")), toAlice);
        assertEquals("CANCELLED", aliceInvite.get("status").asText());
        assertEquals("Time slot taken by another confirmed session", aliceInvite.get("statusNote").asText());
    }

    @Test
    void cannotConfirmTwoOverlappingSessions() throws Exception {
        String murphy = login("murphy");
        String tomorrow19 = recommend(murphy, "most-slots").get("partners").get(0).get("earliestSlot").asText();
        long first = invite(murphy, "kevin", tomorrow19).get("id").asLong();

        // Simulate a race: a second pending invitation for Kevin at the same time that was not auto-cancelled.
        Long second = tx.execute(s -> {
            Invitation existing = invitationRepo.findById(first).orElseThrow();
            Invitation dup = Invitation.builder().from(userRepo.findById(userId("ben")).orElseThrow())
                    .to(existing.getReceiver()).topic(Topic.OOD).startingAt(existing.getStartTime())
                    .createdAt(Instant.now()).build();
            return invitationRepo.save(dup).getId();
        });
        String kevin = login("kevin");
        send(kevin, "POST", "/api/invitations/" + first + "/accept", null).andExpect(status().isOk());
        // Accepting `first` auto-cancelled `second`; re-open it to force the conflict check.
        tx.executeWithoutResult(s -> org.springframework.test.util.ReflectionTestUtils.setField(
                invitationRepo.findById(second).orElseThrow(), "status", InvitationStatus.PENDING));
        JsonNode err = body(send(kevin, "POST", "/api/invitations/" + second + "/accept", null)
                .andExpect(status().isConflict()));
        assertEquals("Kevin already has a confirmed session at this time", err.get("error").asText());
    }

    @Test
    void timePassingExpiresAndCompletes() {
        Long[] ids = tx.execute(s -> {
            var murphy = userRepo.findById(userId("murphy")).orElseThrow();
            var ben = userRepo.findById(userId("ben")).orElseThrow();
            Instant past = Instant.now().minus(Duration.ofHours(3));
            Invitation stalePending = Invitation.builder().from(murphy).to(ben).topic(Topic.OOD).startingAt(past)
                    .createdAt(past.minus(Duration.ofDays(1))).build();
            Invitation pastConfirmed = Invitation.builder().from(ben).to(murphy).topic(Topic.ALGORITHM)
                    .startingAt(past).createdAt(past.minus(Duration.ofDays(1))).build();
            pastConfirmed.accept(murphy.getId(), past.minus(Duration.ofHours(1)));
            return new Long[]{invitationRepo.save(stalePending).getId(), invitationRepo.save(pastConfirmed).getId()};
        });
        assertEquals(2, invitationService.refreshTimeBasedStatuses());
        assertEquals(InvitationStatus.EXPIRED, invitationRepo.findById(ids[0]).orElseThrow().getStatus());
        assertEquals(InvitationStatus.COMPLETED, invitationRepo.findById(ids[1]).orElseThrow().getStatus());
    }

    @Test
    void authAndAdminRules() throws Exception {
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/me"))
                .andExpect(status().isUnauthorized());
        get(login("murphy"), "/api/admin/users").andExpect(status().isForbidden());
        JsonNode users = body(get(login("admin"), "/api/admin/users").andExpect(status().isOk()));
        assertEquals(4, users.size());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"murphy@mockmatch.dev\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized());
        get(login("admin"), "/api/recommendations?topic=OOD").andExpect(status().isForbidden());
    }

    private static JsonNode findById(JsonNode array, long id) {
        for (JsonNode n : array) {
            if (n.get("id").asLong() == id) {
                return n;
            }
        }
        throw new AssertionError("invitation " + id + " not in " + array);
    }
}
