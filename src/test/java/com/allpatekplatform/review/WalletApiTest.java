package com.allpatekplatform.review;

import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class WalletApiTest extends PlatformReviewTestSupport {

    @Test
    void creatingACardReturnsOnlyItsDisplayDetails() throws Exception {
        send(post(WALLETS), MERCHANT, card())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.last4").value("4242"))
                .andExpect(jsonPath("$.brand").value("Visa"))
                .andExpect(jsonPath("$.number").doesNotExist())
                .andExpect(jsonPath("$.cvv").doesNotExist());
    }
}
