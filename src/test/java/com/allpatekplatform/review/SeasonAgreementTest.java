package com.allpatekplatform.review;

import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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

    @Test
    void serverAssignsAnAgreementIdentifier() throws Exception {
        var input = agreement();
        input.remove("id");
        var created = send(post(AGREEMENTS), MERCHANT, input)
                .andExpect(status().isCreated());
        String id = JsonPath.read(created.andReturn().getResponse().getContentAsString(), "$.id");
        assertDoesNotThrow(() -> UUID.fromString(id));
        send(get(AGREEMENTS + "/" + id), MERCHANT)
                .andExpect(status().isOk());
    }
}
