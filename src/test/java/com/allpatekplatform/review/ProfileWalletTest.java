package com.allpatekplatform.review;

import com.allpatekplatform.escrow.application.commandservices.WalletCommandService;
import com.allpatekplatform.escrow.domain.model.commands.CreateWalletByProfileIdCommand;
import com.allpatekplatform.escrow.domain.model.commands.CreditWalletCommand;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProfileWalletTest extends PlatformReviewTestSupport {

    @Autowired WalletCommandService walletCommands;

    @Test
    void corporateProfileGetsItsOwnFundedDemoWallet() throws Exception {
        int id = idOf(send(post(PROFILES), MERCHANT, profile(true))
                .andExpect(status().isCreated()));
        send(get(WALLETS), MERCHANT)
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value("wallet-" + id))
                .andExpect(jsonPath("$[0].openingCents").value(50000));
    }

    @Test
    void farmerProfileDoesNotProvisionACard() throws Exception {
        send(post(PROFILES), FARMER, profile(false))
                .andExpect(status().isCreated());
        send(get(WALLETS), FARMER)
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void repeatedProvisionKeepsTheExistingWallet() throws Exception {
        var first = walletCommands.handle(new CreateWalletByProfileIdCommand(81L, "Demo")).toOptional().orElseThrow();
        walletCommands.handle(new CreditWalletCommand(81L, 125)).toOptional().orElseThrow();
        var retried = walletCommands.handle(new CreateWalletByProfileIdCommand(81L, "Demo")).toOptional().orElseThrow();
        assertEquals(first.getId(), retried.getId());
        assertEquals(50125, retried.getOpeningBalance().value());
    }

    @Test
    void walletRequiresAPositiveProfileIdentifier() throws Exception {
        for (long id : List.of(0L, -1L)) {
            assertTrue(walletCommands.handle(new CreateWalletByProfileIdCommand(id, "Demo")).toOptional().isEmpty());
        }
        send(get(WALLETS), MERCHANT)
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void editingCompanyInformationDoesNotFundTheWalletAgain() throws Exception {
        int id = idOf(send(post(PROFILES), MERCHANT, profile(true))
                .andExpect(status().isCreated()));
        var updated = profile(true);
        updated.put("company", "Otro Mercado");
        send(put(PROFILES + "/" + id), MERCHANT, updated)
                .andExpect(status().isOk());
        send(get(WALLETS), MERCHANT)
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].openingCents").value(50000));
    }

    @Test
    void creditDoesNotCreateAnUnrelatedWallet() throws Exception {
        assertTrue(walletCommands.handle(new CreditWalletCommand(900L, 25000)).toOptional().isEmpty());
        send(get(WALLETS), MERCHANT)
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void invalidCreditsLeaveTheBalanceIntact() throws Exception {
        walletCommands.handle(new CreateWalletByProfileIdCommand(81L, "Demo")).toOptional().orElseThrow();
        for (int cents : List.of(0, -75)) {
            assertTrue(walletCommands.handle(new CreditWalletCommand(81L, cents)).toOptional().isEmpty());
        }
        send(get(WALLETS), MERCHANT)
                .andExpect(jsonPath("$[0].openingCents").value(50000));
    }
}
