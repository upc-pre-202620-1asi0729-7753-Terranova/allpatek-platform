package com.allpatekplatform.review;

import com.jayway.jsonpath.JsonPath;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AccountSessionTest extends PlatformReviewTestSupport {

    @Test
    void signupWithoutRolesCreatesAFarmer() throws Exception {
        mvc.perform(withBody(post(USERS), credentials()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.roles[0]").value("ROLE_FARMER"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void merchantLoginReturnsTheSelectedRole() throws Exception {
        mvc.perform(withBody(post(USERS), merchantRegistration()))
                .andExpect(status().isCreated());
        mvc.perform(withBody(post(TOKENS), credentials()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.roles[0]").value("ROLE_MERCHANT"));
    }

    @Test
    void anEmailCanRegisterOnlyOnce() throws Exception {
        mvc.perform(withBody(post(USERS), merchantRegistration()))
                .andExpect(status().isCreated());
        mvc.perform(withBody(post(USERS), merchantRegistration()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("USER_CONFLICT"));
    }

    @Test
    void incorrectPasswordDoesNotIssueAToken() throws Exception {
        mvc.perform(withBody(post(USERS), merchantRegistration()))
                .andExpect(status().isCreated());
        mvc.perform(withBody(post(TOKENS), Map.of("username", MERCHANT_EMAIL, "password", "different-password")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.token").doesNotExist());
    }

    @Test
    void newSessionIncludesTheEnrolledProfileIdentifier() throws Exception {
        mvc.perform(withBody(post(USERS), merchantRegistration()))
                .andExpect(status().isCreated());
        int id = idOf(send(post(PROFILES), MERCHANT, profile(true))
                .andExpect(status().isCreated()));
        mvc.perform(withBody(post(TOKENS), credentials()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profileId").value(id));
    }

    @Test
    void issuedTokenOpensTheEnrolledMerchantVault() throws Exception {
        mvc.perform(withBody(post(USERS), merchantRegistration()))
                .andExpect(status().isCreated());
        send(post(PROFILES), MERCHANT, profile(true))
                .andExpect(status().isCreated());
        var session = mvc.perform(withBody(post(TOKENS), credentials()))
                .andExpect(status().isOk());
        String token = JsonPath.read(session.andReturn().getResponse().getContentAsString(), "$.token");
        mvc.perform(get(WALLETS).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].openingCents").value(50000));
    }

    @Test
    void incompleteSignupReturnsAValidationResponse() throws Exception {
        mvc.perform(withBody(post(USERS), Map.of("username", MERCHANT_EMAIL, "password", "")))
                .andExpect(status().isBadRequest());
        mvc.perform(withBody(post(USERS), credentials()))
                .andExpect(status().isCreated());
    }

    @Test
    void anonymousVaultReadRequiresLogin() throws Exception {
        mvc.perform(get(WALLETS))
                .andExpect(status().isUnauthorized());
    }
}
