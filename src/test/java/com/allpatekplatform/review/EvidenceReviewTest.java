package com.allpatekplatform.review;

import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class EvidenceReviewTest extends PlatformReviewTestSupport {

    @Test
    void submissionIsQueuedWithItsMilestone() throws Exception {
        send(post(EVIDENCE), FARMER, evidence())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("review"))
                .andExpect(jsonPath("$.milestone").value(2));
    }

    @Test
    void storedEvidenceKeepsItsSupportingMaterial() throws Exception {
        submitEvidence();
        send(get(EVIDENCE), MERCHANT)
                .andExpect(jsonPath("$[0].notes").value("Riego completo"))
                .andExpect(jsonPath("$[0].fileName").value("riego.png"))
                .andExpect(jsonPath("$[0].image").value("demo-image"))
                .andExpect(jsonPath("$[0].agreementId").value("season-demo"));
    }

    @Test
    void legacyEvidenceRemainsReadable() throws Exception {
        var input = evidence();
        input.remove("agreementId");
        send(post(EVIDENCE), FARMER, input)
                .andExpect(status().isCreated());
        send(get(EVIDENCE), MERCHANT)
                .andExpect(jsonPath("$[0].parcelId").value("plot-demo"))
                .andExpect(jsonPath("$[0].agreementId").value(""));
    }
}
