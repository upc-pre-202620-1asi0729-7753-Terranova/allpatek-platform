package com.allpatekplatform.review;

import jakarta.persistence.EntityManager;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class WalletApiTest extends PlatformReviewTestSupport {

    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager entityManager;

    @Test
    void creatingACardReturnsOnlyItsDisplayDetails() throws Exception {
        send(post(WALLETS), MERCHANT, card())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.last4").value("4242"))
                .andExpect(jsonPath("$.brand").value("Visa"))
                .andExpect(jsonPath("$.number").doesNotExist())
                .andExpect(jsonPath("$.cvv").doesNotExist());
    }

    @Test
    void persistedCardExcludesFullNumberAndSecurityCode() throws Exception {
        send(post(WALLETS), MERCHANT, card())
                .andExpect(status().isCreated());
        entityManager.flush();
        var stored = jdbc.queryForMap("select card_number, cvv, last4 from wallets where id = ?", "demo-card");
        assertNull(stored.get("card_number"));
        assertNull(stored.get("cvv"));
        assertEquals("4242", stored.get("last4"));
    }

    @Test
    void maskedCardCanBeSavedWithoutItsFullNumber() throws Exception {
        var input = card();
        input.remove("number");
        input.remove("cvv");
        input.put("last4", "0082");
        input.put("brand", "Demo");
        send(post(WALLETS), MERCHANT, input)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.last4").value("0082"))
                .andExpect(jsonPath("$.brand").value("Demo"));
    }

    @Test
    void formattedMastercardKeepsItsLastFourDigits() throws Exception {
        var input = card();
        input.put("number", "5555-5555-5555-4444");
        send(post(WALLETS), MERCHANT, input)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.brand").value("Mastercard"))
                .andExpect(jsonPath("$.last4").value("4444"));
    }

    @Test
    void newCardBelongsToTheCurrentMerchant() throws Exception {
        int owner = idOf(send(post(PROFILES), MERCHANT, profile(true))
                .andExpect(status().isCreated()));
        var input = card();
        input.remove("profileId");
        send(post(WALLETS), MERCHANT, input)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.profileId").value(owner));
    }

    @Test
    void replacingACardKeepsOneWalletRecord() throws Exception {
        send(post(WALLETS), MERCHANT, card())
                .andExpect(status().isCreated());
        var replacement = card();
        replacement.put("holder", "Nuevo Titular");
        send(put(WALLETS + "/demo-card"), MERCHANT, replacement)
                .andExpect(status().isOk());
        send(get(WALLETS), MERCHANT)
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].holder").value("Nuevo Titular"));
    }

    @Test
    void oneCentSurvivesStorageAndListing() throws Exception {
        var input = card();
        input.put("openingCents", 1);
        send(post(WALLETS), MERCHANT, input)
                .andExpect(status().isCreated());
        send(get(WALLETS), MERCHANT)
                .andExpect(jsonPath("$[0].openingCents").value(1));
    }

    @Test
    void nonpositiveBalanceIsNotRegistered() throws Exception {
        for (int cents : List.of(0, -1)) {
            var input = card();
            input.put("openingCents", cents);
            send(post(WALLETS), MERCHANT, input)
                .andExpect(status().isBadRequest());
        }
        assertEquals(0, jdbc.queryForObject("select count(*) from wallets", Integer.class));
    }

    @Test
    void incompleteCardDetailsAreRejected() throws Exception {
        for (String field : List.of("holder", "expiry", "number")) {
            var input = card();
            input.remove(field);
            send(post(WALLETS), MERCHANT, input)
                .andExpect(status().isBadRequest());
        }
    }

    @Test
    void deletedWalletDisappearsFromTheVault() throws Exception {
        send(post(WALLETS), MERCHANT, card())
                .andExpect(status().isCreated());
        send(delete(WALLETS + "/demo-card"), MERCHANT)
                .andExpect(status().isNoContent());
        send(get(WALLETS), MERCHANT)
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void deletingAnUnknownWalletReturnsItsErrorCode() throws Exception {
        send(delete(WALLETS + "/missing"), MERCHANT)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("WALLET_NOT_FOUND"));
    }
}
