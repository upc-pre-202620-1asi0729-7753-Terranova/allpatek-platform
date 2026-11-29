package com.allpatekplatform.review;

import org.junit.jupiter.api.Test;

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
}
