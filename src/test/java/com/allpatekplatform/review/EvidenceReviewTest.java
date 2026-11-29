package com.allpatekplatform.review;

import org.junit.jupiter.api.Test;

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
}
