package com.allpatekplatform.review;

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

@SpringBootTest
@ActiveProfiles("test")
@Transactional
abstract class PlatformReviewTestSupport {
    static final String WALLETS = "/api/v1/wallets";
    static final String MERCHANT = "MERCHANT";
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

    static Map<String, Object> card() {
        return new HashMap<>(Map.of("id", "demo-card", "profileId", 71, "holder", "Demo Merchant",
                "number", "4242 4242 4242 4242", "cvv", "123", "expiry", "12/29", "openingCents", 10000));
    }

}
