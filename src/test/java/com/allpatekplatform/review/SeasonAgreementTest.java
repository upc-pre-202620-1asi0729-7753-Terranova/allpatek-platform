package com.allpatekplatform.review;

import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

    @Test
    void agreementUsesTheCurrentMerchantProfile() throws Exception {
        int id = idOf(send(post(PROFILES), MERCHANT, profile(true))
                .andExpect(status().isCreated()));
        var input = agreement();
        input.remove("merchantName");
        input.remove("merchantProfileId");
        send(post(AGREEMENTS), MERCHANT, input)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.merchantProfileId").value(id))
                .andExpect(jsonPath("$.merchantName").value("Persona Demo"));
    }

    @Test
    void farmerSignaturePreservesTheSeasonDetails() throws Exception {
        createAgreement();
        send(post(AGREEMENTS + "/season-demo/farmer-signature"), FARMER)
                .andExpect(status().isOk());
        send(get(AGREEMENTS + "/season-demo"), MERCHANT)
                .andExpect(jsonPath("$.farmerSigned").value(true))
                .andExpect(jsonPath("$.merchantSigned").value(true))
                .andExpect(jsonPath("$.createdAt").value("2026-11-26"))
                .andExpect(jsonPath("$.parcelId").value("plot-demo"));
    }

    @Test
    void signingAnUnknownAgreementIsReported() throws Exception {
        send(post(AGREEMENTS + "/unknown/farmer-signature"), FARMER)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("AGREEMENT_NOT_FOUND"));
    }

    @Test
    void missingParcelStopsAgreementCreation() throws Exception {
        var input = agreement();
        input.remove("parcelId");
        send(post(AGREEMENTS), MERCHANT, input)
                .andExpect(status().isBadRequest());
        send(get(AGREEMENTS), MERCHANT)
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void updatedSeasonDateCanBeRetrieved() throws Exception {
        createAgreement();
        var data = agreement();
        data.put("createdAt", "2026-11-27");
        data.put("merchantSigned", true);
        send(put(AGREEMENTS + "/season-demo"), MERCHANT, data)
                .andExpect(status().isOk());
        send(get(AGREEMENTS + "/season-demo"), MERCHANT)
                .andExpect(jsonPath("$.createdAt").value("2026-11-27"));
    }

    @Test
    void deletingAnAgreementClearsTheListAndDetail() throws Exception {
        createAgreement();
        send(delete(AGREEMENTS + "/season-demo"), MERCHANT)
                .andExpect(status().isNoContent());
        send(get(AGREEMENTS + "/season-demo"), MERCHANT)
                .andExpect(status().isNotFound());
        send(get(AGREEMENTS), MERCHANT)
                .andExpect(jsonPath("$.length()").value(0));
    }
}
