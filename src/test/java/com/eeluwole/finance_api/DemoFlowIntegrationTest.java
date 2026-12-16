package com.eeluwole.finance_api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * End-to-end check of the website's demo journey against the seeded data:
 * the customer sees only their own records and can't make decisions,
 * the adjuster moves a claim through review to approval, and no demo
 * account can delete anything.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext
class DemoFlowIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    private String token(String who) throws Exception {
        String body = mvc.perform(post("/api/v1/auth/demo/" + who))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + json.readTree(body).get("token").asText();
    }

    @Test
    void demoJourney() throws Exception {
        String customer = token("customer");
        String staff = token("staff");

        // The customer's own profile and only their own clients.
        mvc.perform(get("/api/v1/clients/me").header("Authorization", customer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("john@email.com"));
        JsonNode clients = json.readTree(mvc.perform(get("/api/v1/clients").header("Authorization", customer))
                .andReturn().getResponse().getContentAsString());
        assertThat(clients).hasSize(1);

        // The seeded claim, waiting in the staff queue.
        JsonNode queue = json.readTree(mvc.perform(get("/api/v1/claims/status/SUBMITTED").header("Authorization", staff))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(queue).isNotEmpty();
        long claimId = queue.get(0).get("id").asLong();

        // Customers can't make decisions.
        mvc.perform(patch("/api/v1/claims/" + claimId + "/status").param("status", "UNDER_REVIEW")
                        .header("Authorization", customer))
                .andExpect(status().isForbidden());

        // Staff can't skip review, then review and approve with a note.
        mvc.perform(patch("/api/v1/claims/" + claimId + "/status").param("status", "APPROVED")
                        .header("Authorization", staff))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/v1/claims/" + claimId + "/status").param("status", "UNDER_REVIEW")
                        .header("Authorization", staff))
                .andExpect(status().isOk());
        mvc.perform(patch("/api/v1/claims/" + claimId + "/status").param("status", "APPROVED")
                        .param("note", "Plumber's invoice verified.").header("Authorization", staff))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.decidedByName").value("Morgan Lee"))
                .andExpect(jsonPath("$.history.length()").value(3))
                .andExpect(jsonPath("$.nextStatuses[0]").value("PAID"));

        // The customer sees the decision and its history on their claim.
        mvc.perform(get("/api/v1/claims/" + claimId).header("Authorization", customer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.decisionNote").value("Plumber's invoice verified."));

        // No demo account can delete.
        mvc.perform(delete("/api/v1/claims/" + claimId).header("Authorization", staff))
                .andExpect(status().isForbidden());

        // Demo accounts can't sign in with a password.
        mvc.perform(post("/api/v1/auth/login").contentType("application/json")
                        .content("{\"email\":\"adjuster@demo.priscytrust.com\",\"password\":\"demo-account-no-password\"}"))
                .andExpect(status().is4xxClientError());
    }
}
