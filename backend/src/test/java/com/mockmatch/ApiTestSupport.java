package com.mockmatch;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mockmatch.invitation.InvitationRepository;
import com.mockmatch.invitation.InvitationService;
import com.mockmatch.user.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Shared set-up for API tests against the seeded demo data on a fresh H2 database per test. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
abstract class ApiTestSupport {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired InvitationRepository invitationRepo;
    @Autowired UserRepository userRepo;
    @Autowired InvitationService invitationService;
    @Autowired TransactionTemplate tx;

    String login(String who) throws Exception {
        return body(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("email", who + "@mockmatch.dev", "password", "password123"))))
                .andExpect(status().isOk())).get("token").asText();
    }

    JsonNode body(ResultActions r) throws Exception {
        String text = r.andReturn().getResponse().getContentAsString();
        return text.isEmpty() ? null : json.readTree(text);
    }

    ResultActions get(String token, String url) throws Exception {
        return send(token, "GET", url, null);
    }

    ResultActions send(String token, String method, String url, Object payload) throws Exception {
        var req = request(HttpMethod.valueOf(method), url)
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON);
        if (payload != null) {
            req.content(json.writeValueAsString(payload));
        }
        return mvc.perform(req);
    }

    JsonNode recommend(String token, String topic, String strategy) throws Exception {
        return body(get(token, "/api/recommendations?topic=" + topic + "&strategy=" + strategy)
                .andExpect(status().isOk()));
    }

    long userId(String name) {
        return userRepo.findByEmailIgnoreCase(name + "@mockmatch.dev").orElseThrow().getId();
    }

    JsonNode invite(String token, String receiver, String topic, String start) throws Exception {
        return body(send(token, "POST", "/api/invitations",
                Map.of("receiverId", userId(receiver), "topic", topic, "start", start))
                .andExpect(status().isCreated()));
    }

    JsonNode notifications(String token) throws Exception {
        return body(get(token, "/api/notifications").andExpect(status().isOk()));
    }

    List<String> notificationTexts(String token) throws Exception {
        List<String> texts = new ArrayList<>();
        notifications(token).forEach(n -> texts.add(n.get("text").asText()));
        return texts;
    }
}
