package com.allpatekplatform.review;

import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SeasonAgreementTest extends PlatformReviewTestSupport {

    @Test
    void merchantOpensAnAgreementForTheParcel() throws Exception {
        send(post(AGREEMENTS), MERCHANT, agreement())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.merchantSigned").value(true))
                .andExpect(jsonPath("$.farmerSigned").value(false))
                .andExpect(jsonPath("$.parcelId").value("plot-demo"));
    }
}
