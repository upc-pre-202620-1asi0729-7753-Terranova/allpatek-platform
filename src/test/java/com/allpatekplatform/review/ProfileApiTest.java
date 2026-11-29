package com.allpatekplatform.review;

import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProfileApiTest extends PlatformReviewTestSupport {

    @Test
    void currentProfileResolvesTheSignedInAccount() throws Exception {
        int id = idOf(send(post(PROFILES), FARMER, profile(false))
                .andExpect(status().isCreated()));
        send(get(PROFILES + "/me"), FARMER)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.email").value("farmer@example.test"));
    }

    @Test
    void missingCurrentProfileHasAnActionableResponse() throws Exception {
        send(get(PROFILES + "/me"), MERCHANT)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PROFILE_NOT_FOUND"));
    }
}
