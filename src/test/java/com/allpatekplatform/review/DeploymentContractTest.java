package com.allpatekplatform.review;

import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DeploymentContractTest extends PlatformReviewTestSupport {

    @Test
    void readinessDocumentIncludesTheSprintFourOperations() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/wallets'].get").exists())
                .andExpect(jsonPath("$.paths['/api/v1/evidence/{id}/release'].post").exists())
                .andExpect(jsonPath("$.paths['/api/v1/agreements/{id}/farmer-signature'].post").exists());
    }
}
