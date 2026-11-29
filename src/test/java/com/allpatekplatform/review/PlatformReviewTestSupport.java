package com.allpatekplatform.review;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.json.JsonMapper;

import java.util.HashMap;
import java.util.Map;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
abstract class PlatformReviewTestSupport {
    static final String WALLETS = "/api/v1/wallets";
    static final String PROFILES = "/api/v1/profiles";
    static final String AGREEMENTS = "/api/v1/agreements";
    static final String EVIDENCE = "/api/v1/evidence";
    static final String PARCELS = "/api/v1/parcels";
    static final String USERS = "/api/v1/users";
    static final String TOKENS = "/api/v1/tokens";
    static final String MERCHANT = "MERCHANT";
    static final String FARMER = "FARMER";
    static final String MERCHANT_EMAIL = "merchant@example.test";

    @Autowired WebApplicationContext context;
    MockMvc mvc;
    private final JsonMapper json = JsonMapper.builder().build();

    @BeforeEach
    void connectToTestApplication() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    ResultActions send(MockHttpServletRequestBuilder request, String role) throws Exception {
        String email = MERCHANT.equals(role) ? MERCHANT_EMAIL : "farmer@example.test";
        return mvc.perform(request.with(user(email).roles(role)));
    }

    ResultActions send(MockHttpServletRequestBuilder request, String role, Map<String, Object> data) throws Exception {
        return send(withBody(request, data), role);
    }

    MockHttpServletRequestBuilder withBody(MockHttpServletRequestBuilder request, Map<String, Object> data) {
        return request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(data));
    }

    static int idOf(ResultActions response) throws Exception {
        return JsonPath.<Number>read(response.andReturn().getResponse().getContentAsString(), "$.id").intValue();
    }

    static Map<String, Object> card() {
        return new HashMap<>(Map.of("id", "demo-card", "profileId", 71, "holder", "Demo Merchant",
                "number", "4242 4242 4242 4242", "cvv", "123", "expiry", "12/29", "openingCents", 10000));
    }

    static Map<String, Object> profile(boolean corporate) {
        Map<String, Object> data = new HashMap<>(Map.of("fullName", "Persona Demo", "phone", "900000001",
                "document", "00000001", "address", "Parcela Demo", "email", MERCHANT_EMAIL));
        if (corporate) data.putAll(Map.of("company", "Mercado Demo", "ruc", "20000000001", "activity", "Comercio"));
        return data;
    }

    static Map<String, Object> agreement() {
        return new HashMap<>(Map.of("id", "season-demo", "parcelId", "plot-demo", "merchantName", "Persona Demo",
                "merchantProfileId", 71, "createdAt", "2026-11-26"));
    }

    static Map<String, Object> evidence() {
        return new HashMap<>(Map.of("id", "photo-demo", "parcelId", "plot-demo", "agreementId", "season-demo",
                "milestone", 2, "notes", "Riego completo", "fileName", "riego.png", "image", "demo-image"));
    }

    static Map<String, Object> parcel() {
        return new HashMap<>(Map.of("id", "plot-demo", "ownerId", 18, "name", "Parcela Demo", "location", "-12,-77",
                "area", "1000", "soilType", "Franco", "campaignCost", "500", "durationMonths", 4, "startMonth", "2026-12"));
    }

    static Map<String, Object> credentials() {
        return Map.of("username", MERCHANT_EMAIL, "password", "demo-password");
    }

    static Map<String, Object> merchantRegistration() {
        var data = new HashMap<>(credentials());
        data.put("roles", java.util.List.of("ROLE_MERCHANT"));
        return data;
    }

    void submitEvidence() throws Exception {
        send(post(EVIDENCE), FARMER, evidence()).andExpect(status().isCreated());
    }

    void createAgreement() throws Exception {
        send(post(AGREEMENTS), MERCHANT, agreement()).andExpect(status().isCreated());
    }
}
