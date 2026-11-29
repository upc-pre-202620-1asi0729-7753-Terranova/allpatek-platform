package com.allpatekplatform.review;

import java.util.List;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

    @Test
    void outOfRangeMilestonesCannotBeSubmitted() throws Exception {
        for (int milestone : List.of(0, 5)) {
            var input = evidence();
            input.put("milestone", milestone);
            send(post(EVIDENCE), FARMER, input)
                .andExpect(status().isBadRequest());
        }
        send(get(EVIDENCE), FARMER)
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void reviewedEvidenceMovesToVerified() throws Exception {
        submitEvidence();
        send(post(EVIDENCE + "/photo-demo/verify"), MERCHANT)
                .andExpect(status().isOk());
        send(get(EVIDENCE), MERCHANT)
                .andExpect(jsonPath("$[0].status").value("verified"));
    }

    @Test
    void releaseBeforeVerificationKeepsTheReviewOpen() throws Exception {
        submitEvidence();
        send(post(EVIDENCE + "/photo-demo/release"), MERCHANT)
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.code").value("BUSINESS_RULE_VIOLATION"));
        send(get(EVIDENCE), MERCHANT)
                .andExpect(jsonPath("$[0].status").value("review"));
    }

    @Test
    void verificationCannotBeRepeated() throws Exception {
        submitEvidence();
        send(post(EVIDENCE + "/photo-demo/verify"), MERCHANT)
                .andExpect(status().isOk());
        send(post(EVIDENCE + "/photo-demo/verify"), MERCHANT)
                .andExpect(status().is(422));
    }

    @Test
    void unknownEvidenceCannotBeVerifiedOrReleased() throws Exception {
        for (String action : List.of("verify", "release")) {
            send(post(EVIDENCE + "/absent/" + action), MERCHANT)
                .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("EVIDENCE_NOT_FOUND"));
        }
    }

    @Test
    void updatedNotesKeepThePhotoAndMilestone() throws Exception {
        submitEvidence();
        var updated = evidence();
        updated.put("notes", "Segundo riego");
        send(put(EVIDENCE + "/photo-demo"), FARMER, updated)
                .andExpect(status().isOk());
        send(get(EVIDENCE), MERCHANT)
                .andExpect(jsonPath("$[0].notes").value("Segundo riego"))
                .andExpect(jsonPath("$[0].fileName").value("riego.png"))
                .andExpect(jsonPath("$[0].milestone").value(2));
    }

    @Test
    void withdrawnEvidenceCannotBeReviewed() throws Exception {
        submitEvidence();
        send(delete(EVIDENCE + "/photo-demo"), FARMER)
                .andExpect(status().isNoContent());
        send(post(EVIDENCE + "/photo-demo/verify"), MERCHANT)
                .andExpect(status().isNotFound());
    }
}
