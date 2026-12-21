package edu.sst.campusequipmentlending;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class CampusEquipmentLendingApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void sampleWalkthroughAndCrudFlow() throws Exception {
        // 1. Create Media Lab Lending Desk
        String profilePayload = """
                {
                  "deskName": "Media Lab Lending Desk",
                  "email": "media-desk@example.test",
                  "equipmentSummary": "Camera and audio equipment",
                  "supportedCategories": ["media"]
                }
                """;

        MvcResult profileResult = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profilePayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.deskName").value("Media Lab Lending Desk"))
                .andExpect(jsonPath("$.email").value("media-desk@example.test"))
                .andExpect(jsonPath("$.supportedCategories[0]").value("media"))
                .andReturn();

        JsonNode profileJson = objectMapper.readTree(profileResult.getResponse().getContentAsString());
        long profileId = profileJson.get("id").asLong();

        // 2. Create Camera CAM-014 under that profile
        String listingPayload = """
                {
                  "assetName": "Camera CAM-014",
                  "description": "Mirrorless camera kit with battery and bag",
                  "categories": ["camera"],
                  "ownerId": %d
                }
                """.formatted(profileId);

        MvcResult listingResult = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(listingPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.assetName").value("Camera CAM-014"))
                .andExpect(jsonPath("$.ownerId").value(profileId))
                .andReturn();

        long listingId = objectMapper.readTree(listingResult.getResponse().getContentAsString()).get("id").asLong();

        // 3. Mixed-case tag search
        mockMvc.perform(get("/api/profiles/search").param("tag", "MeDiA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(profileId));

        mockMvc.perform(get("/api/listings/search").param("tag", "CaMeRa"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(listingId));

        // 4. Retrieve listing through its owner
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].assetName").value("Camera CAM-014"));

        // 5. PATCH profile (explicit null preserves existing fields)
        String patchProfilePayload = """
                {
                  "deskName": "Media Lab Desk Updated",
                  "email": null,
                  "equipmentSummary": null,
                  "supportedCategories": null
                }
                """;
        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patchProfilePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deskName").value("Media Lab Desk Updated"))
                .andExpect(jsonPath("$.email").value("media-desk@example.test"))
                .andExpect(jsonPath("$.equipmentSummary").value("Camera and audio equipment"));

        // 6. PUT listing (full replacement)
        String replaceListingPayload = """
                {
                  "assetName": "Camera CAM-014 Pro",
                  "description": "Mirrorless camera kit with 2 batteries and bag",
                  "categories": ["camera", "video"],
                  "ownerId": %d
                }
                """.formatted(profileId);
        mockMvc.perform(put("/api/listings/{id}", listingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(replaceListingPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assetName").value("Camera CAM-014 Pro"))
                .andExpect(jsonPath("$.categories", containsInAnyOrder("camera", "video")));
    }

    @Test
    void errorCasesAndEmptySearches() throws Exception {
        // Empty search returns []
        mockMvc.perform(get("/api/profiles/search").param("tag", "nonexistent"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/listings/search").param("tag", "nonexistent"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Missing record -> 404
        mockMvc.perform(get("/api/profiles/9999"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/listings/9999"))
                .andExpect(status().isNotFound());

        // Unknown owner -> 404
        mockMvc.perform(get("/api/listings/by-owner/9999"))
                .andExpect(status().isNotFound());

        // Invalid input -> 400
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deskName": "",
                                  "email": "not-an-email",
                                  "equipmentSummary": "Summary",
                                  "supportedCategories": []
                                }
                                """))
                .andExpect(status().isBadRequest());

        // Duplicate email -> 409
        String validProfile = """
                {
                  "deskName": "Desk One",
                  "email": "dup@example.test",
                  "equipmentSummary": "Summary",
                  "supportedCategories": ["audio"]
                }
                """;
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validProfile))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validProfile))
                .andExpect(status().isConflict());
    }
}
