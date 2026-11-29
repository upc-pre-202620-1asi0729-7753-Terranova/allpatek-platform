package com.allpatekplatform.review;

import com.allpatekplatform.escrow.application.commandservices.WalletCommandService;
import com.allpatekplatform.escrow.domain.model.commands.CreateWalletByProfileIdCommand;
import com.allpatekplatform.escrow.domain.repositories.WalletRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SeasonSettlementTest extends PlatformReviewTestSupport {

    @Autowired WalletCommandService walletCommands;
    @Autowired WalletRepository walletRepository;

    @Test
    void secondSignatureStartsProduction() throws Exception {
        send(post(PARCELS), FARMER, parcel())
                .andExpect(status().isCreated());
        createAgreement();
        send(get(PARCELS), FARMER)
                .andExpect(jsonPath("$[0].status").value("available"));
        send(post(AGREEMENTS + "/season-demo/farmer-signature"), FARMER)
                .andExpect(status().isOk());
        send(get(PARCELS), FARMER)
                .andExpect(jsonPath("$[0].status").value("in-production"));
    }

    @Test
    void verificationAloneDoesNotGenerateCredit() throws Exception {
        walletCommands.handle(new CreateWalletByProfileIdCommand(71L, "Demo")).toOptional().orElseThrow();
        createAgreement();
        submitEvidence();
        send(post(EVIDENCE + "/photo-demo/verify"), MERCHANT)
                .andExpect(status().isOk());
        send(get(WALLETS), MERCHANT)
                .andExpect(jsonPath("$[0].openingCents").value(50000));
    }

    @Test
    void verifiedEvidenceCreditsTheAgreementWallet() throws Exception {
        walletCommands.handle(new CreateWalletByProfileIdCommand(71L, "Demo")).toOptional().orElseThrow();
        createAgreement();
        submitEvidence();
        send(post(EVIDENCE + "/photo-demo/verify"), MERCHANT)
                .andExpect(status().isOk());
        send(post(EVIDENCE + "/photo-demo/release"), MERCHANT)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("accepted"));
        send(get(WALLETS), MERCHANT)
                .andExpect(jsonPath("$[0].openingCents").value(75000));
    }

    @Test
    void oneEvidenceReleaseGeneratesOneCredit() throws Exception {
        walletCommands.handle(new CreateWalletByProfileIdCommand(71L, "Demo")).toOptional().orElseThrow();
        createAgreement();
        submitEvidence();
        send(post(EVIDENCE + "/photo-demo/verify"), MERCHANT)
                .andExpect(status().isOk());
        send(post(EVIDENCE + "/photo-demo/release"), MERCHANT)
                .andExpect(status().isOk());
        send(post(EVIDENCE + "/photo-demo/release"), MERCHANT)
                .andExpect(status().is(422));
        send(get(WALLETS), MERCHANT)
                .andExpect(jsonPath("$[0].openingCents").value(75000));
    }

    @Test
    void releaseChangesOnlyTheLinkedWallet() throws Exception {
        walletCommands.handle(new CreateWalletByProfileIdCommand(80L, "Otro")).toOptional().orElseThrow();
        walletCommands.handle(new CreateWalletByProfileIdCommand(71L, "Demo")).toOptional().orElseThrow();
        createAgreement();
        submitEvidence();
        send(post(EVIDENCE + "/photo-demo/verify"), MERCHANT)
                .andExpect(status().isOk());
        send(post(EVIDENCE + "/photo-demo/release"), MERCHANT)
                .andExpect(status().isOk());
        assertEquals(50000, walletRepository.findByProfileId(80L).orElseThrow().getOpeningBalance().value());
        assertEquals(75000, walletRepository.findByProfileId(71L).orElseThrow().getOpeningBalance().value());
    }

    @Test
    void releaseWithoutAgreementLeavesExistingWalletsAlone() throws Exception {
        walletCommands.handle(new CreateWalletByProfileIdCommand(71L, "Demo")).toOptional().orElseThrow();
        submitEvidence();
        send(post(EVIDENCE + "/photo-demo/verify"), MERCHANT)
                .andExpect(status().isOk());
        send(post(EVIDENCE + "/photo-demo/release"), MERCHANT)
                .andExpect(status().isOk());
        send(get(WALLETS), MERCHANT)
                .andExpect(jsonPath("$[0].openingCents").value(50000));
    }

    @Test
    void releaseWithoutWalletPreservesTrackingDecision() throws Exception {
        createAgreement();
        submitEvidence();
        send(post(EVIDENCE + "/photo-demo/verify"), MERCHANT)
                .andExpect(status().isOk());
        send(post(EVIDENCE + "/photo-demo/release"), MERCHANT)
                .andExpect(status().isOk());
        send(get(EVIDENCE), MERCHANT)
                .andExpect(jsonPath("$[0].status").value("accepted"));
        send(get(WALLETS), MERCHANT)
                .andExpect(jsonPath("$.length()").value(0));
    }
}
