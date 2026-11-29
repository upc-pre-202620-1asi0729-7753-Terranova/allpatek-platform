package com.allpatekplatform.review;

import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProfileWalletTest extends PlatformReviewTestSupport {

    @Test
    void corporateProfileGetsItsOwnFundedDemoWallet() throws Exception {
        int id = idOf(send(post(PROFILES), MERCHANT, profile(true))
                .andExpect(status().isCreated()));
        send(get(WALLETS), MERCHANT)
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value("wallet-" + id))
                .andExpect(jsonPath("$[0].openingCents").value(50000));
    }

    @Test
    void farmerProfileDoesNotProvisionACard() throws Exception {
        send(post(PROFILES), FARMER, profile(false))
                .andExpect(status().isCreated());
        send(get(WALLETS), FARMER)
                .andExpect(jsonPath("$.length()").value(0));
    }
}
