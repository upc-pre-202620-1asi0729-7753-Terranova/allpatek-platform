package com.allpatekplatform.review;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
}
