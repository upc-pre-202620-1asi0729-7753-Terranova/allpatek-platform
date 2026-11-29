package com.allpatekplatform.review;

import java.util.List;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProfileApiTest extends PlatformReviewTestSupport {

    @Test
    void currentProfileResolvesTheSignedInAccount() throws Exception {
        int id = idOf(send(post(PROFILES), FARMER, profile(false))
                .andExpect(status().isCreated()));
        send(get(PROFILES + "/me"), FARMER)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.email").value("farmer@example.test"));
    }

    @Test
    void missingCurrentProfileHasAnActionableResponse() throws Exception {
        send(get(PROFILES + "/me"), MERCHANT)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PROFILE_NOT_FOUND"));
    }

    @Test
    void duplicateProfileIsAConflict() throws Exception {
        send(post(PROFILES), MERCHANT, profile(true))
                .andExpect(status().isCreated());
        send(post(PROFILES), MERCHANT, profile(true))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PROFILE_CONFLICT"));
        send(get(WALLETS), MERCHANT)
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void incompleteBusinessInformationCannotOpenAWallet() throws Exception {
        for (String field : List.of("company", "ruc", "activity")) {
            var input = profile(true);
            input.remove(field);
            send(post(PROFILES), MERCHANT, input)
                .andExpect(status().isBadRequest());
        }
        send(get(WALLETS), MERCHANT)
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void invalidContactOrDocumentFailsEnrollment() throws Exception {
        for (String field : List.of("phone", "document")) {
            var input = profile(false);
            input.put(field, "123X");
            send(post(PROFILES), FARMER, input)
                .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        }
    }

    @Test
    void profileSupportsSpanishNames() throws Exception {
        var input = profile(false);
        input.put("fullName", "María José Pérez-López");
        send(post(PROFILES), FARMER, input)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fullName").value("María José Pérez-López"));
    }

    @Test
    void updatedContactDetailsAreVisibleOnTheAccount() throws Exception {
        int id = idOf(send(post(PROFILES), MERCHANT, profile(true))
                .andExpect(status().isCreated()));
        var updated = profile(true);
        updated.put("address", "Sector Norte");
        updated.put("phone", "900000002");
        send(put(PROFILES + "/" + id), MERCHANT, updated)
                .andExpect(status().isOk());
        send(get(PROFILES + "/me"), MERCHANT)
                .andExpect(jsonPath("$.address").value("Sector Norte"))
                .andExpect(jsonPath("$.phone").value("900000002"));
    }

    @Test
    void unknownProfileCannotBeUpdated() throws Exception {
        send(put(PROFILES + "/9999"), FARMER, profile(false))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PROFILE_NOT_FOUND"));
    }
}
