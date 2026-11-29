package com.allpatekplatform.review;

import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SeasonSettlementTest extends PlatformReviewTestSupport {

    @Test
    void secondSignatureStartsProduction() throws Exception {
        send(post(PARCELS), FARMER, parcel())
                .andExpect(status().isCreated());
        createAgreement();
        send(get(PARCELS), FARMER)
                .andExpect(jsonPath("$[0].status").value("available"));
        send(post(AGREEMENTS + "/season-demo/farmer-signature"), FARMER)
                .andExpect(status().isOk());
        send(get(PARCELS), FARMER)
                .andExpect(jsonPath("$[0].status").value("in-production"));
    }
}
