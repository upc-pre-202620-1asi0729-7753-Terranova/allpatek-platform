package com.allpatekplatform.review;

import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ParcelSeasonTest extends PlatformReviewTestSupport {

    @Test
    void currentFarmerOwnsThePublishedParcel() throws Exception {
        int id = idOf(send(post(PROFILES), FARMER, profile(false))
                .andExpect(status().isCreated()));
        var input = parcel();
        input.remove("ownerId");
        send(post(PARCELS), FARMER, input)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ownerId").value(id))
                .andExpect(jsonPath("$.status").value("available"));
    }
}
