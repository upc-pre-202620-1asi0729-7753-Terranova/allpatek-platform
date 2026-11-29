package com.allpatekplatform.review;

import java.util.List;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ParcelSeasonTest extends PlatformReviewTestSupport {

    @Test
    void currentFarmerOwnsThePublishedParcel() throws Exception {
        int id = idOf(send(post(PROFILES), FARMER, profile(false))
                .andExpect(status().isCreated()));
        var input = parcel();
        input.remove("ownerId");
        send(post(PARCELS), FARMER, input)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ownerId").value(id))
                .andExpect(jsonPath("$.status").value("available"));
    }

    @Test
    void duplicateListingPreservesTheOriginal() throws Exception {
        send(post(PARCELS), FARMER, parcel())
                .andExpect(status().isCreated());
        var duplicate = parcel();
        duplicate.put("name", "Nueva Parcela");
        send(post(PARCELS), FARMER, duplicate)
                .andExpect(status().isConflict());
        send(get(PARCELS), FARMER)
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Parcela Demo"));
    }

    @Test
    void campaignDetailsSurviveParcelRetrieval() throws Exception {
        var input = parcel();
        input.put("crops", List.of("Palta", "Mango"));
        send(post(PARCELS), FARMER, input)
                .andExpect(status().isCreated());
        send(get(PARCELS), FARMER)
                .andExpect(jsonPath("$[0].crops[1]").value("Mango"))
                .andExpect(jsonPath("$[0].durationMonths").value(4))
                .andExpect(jsonPath("$[0].startMonth").value("2026-12"));
    }

    @Test
    void coverImagePopulatesTheDefaultGallery() throws Exception {
        var input = parcel();
        input.put("imageUrl", "/demo/cover.png");
        send(post(PARCELS), FARMER, input)
                .andExpect(status().isCreated());
        send(get(PARCELS), FARMER)
                .andExpect(jsonPath("$[0].images[0]").value("/demo/cover.png"));
    }

    @Test
    void maintenanceStatusReplacesThePublishedStatus() throws Exception {
        send(post(PARCELS), FARMER, parcel())
                .andExpect(status().isCreated());
        var input = parcel();
        input.put("status", "maintenance");
        send(put(PARCELS + "/plot-demo"), FARMER, input)
                .andExpect(status().isOk());
        send(get(PARCELS), FARMER)
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("maintenance"));
    }

    @Test
    void unknownParcelUpdateReturnsTheResourceCode() throws Exception {
        send(put(PARCELS + "/unknown"), FARMER, parcel())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PARCEL_NOT_FOUND"));
    }

    @Test
    void parcelWithoutLocationIsNotPublished() throws Exception {
        var input = parcel();
        input.remove("location");
        send(post(PARCELS), FARMER, input)
                .andExpect(status().isBadRequest());
        send(get(PARCELS), FARMER)
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void withdrawnListingIsRemovedFromTheCatalog() throws Exception {
        send(post(PARCELS), FARMER, parcel())
                .andExpect(status().isCreated());
        send(delete(PARCELS + "/plot-demo"), FARMER)
                .andExpect(status().isNoContent());
        send(get(PARCELS), FARMER)
                .andExpect(jsonPath("$.length()").value(0));
    }
}
