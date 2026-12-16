package com.assetloan.asset;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.assetloan.support.IntegrationTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@Transactional // setiap test di-rollback
class AssetIntegrationTest extends IntegrationTestSupport {

    private String auth;

    @BeforeEach
    void setUp() throws Exception {
        auth = bearer(adminToken());
    }

    private Integer create(String code) throws Exception {
        String body = mvc.perform(post("/api/assets").header(HttpHeaders.AUTHORIZATION, auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("code", code, "name", "Monitor LG", "category", "Monitor", "status", "AVAILABLE")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.data.id");
    }

    @Test
    void createNormalizesCodeToUppercase() throws Exception {
        mvc.perform(post("/api/assets").header(HttpHeaders.AUTHORIZATION, auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("code", "  mon-001 ", "name", " Monitor LG ", "category", "Monitor", "status", "AVAILABLE")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.code").value("MON-001"))
                .andExpect(jsonPath("$.data.name").value("Monitor LG"))
                .andExpect(jsonPath("$.data.onLoan").value(false));
    }

    @Test
    void duplicateCodeIsRejectedCaseInsensitively() throws Exception {
        mvc.perform(post("/api/assets").header(HttpHeaders.AUTHORIZATION, auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("code", "lpt-001", "name", "x", "category", "x", "status", "AVAILABLE")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Kode aset LPT-001 sudah digunakan"));
    }

    @Test
    void invalidInputReturnsFieldErrors() throws Exception {
        mvc.perform(post("/api/assets").header(HttpHeaders.AUTHORIZATION, auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("code", "a b!", "name", "", "category", "", "status", null)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.code").exists())
                .andExpect(jsonPath("$.errors.name").value("Nama aset wajib diisi"))
                .andExpect(jsonPath("$.errors.category").value("Kategori wajib diisi"))
                .andExpect(jsonPath("$.errors.status").value("Status ketersediaan wajib dipilih"));
    }

    @Test
    void invalidEnumValueIsBadRequest() throws Exception {
        mvc.perform(post("/api/assets").header(HttpHeaders.AUTHORIZATION, auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("code", "X-1", "name", "x", "category", "x", "status", "BROKEN")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Format request tidak valid"));
    }

    @Test
    void updateChangesFields() throws Exception {
        Integer id = create("MON-002");
        mvc.perform(put("/api/assets/" + id).header(HttpHeaders.AUTHORIZATION, auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("code", "MON-002", "name", "Monitor LG UltraFine", "category", "Monitor",
                                "status", "UNAVAILABLE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Monitor LG UltraFine"))
                .andExpect(jsonPath("$.data.status").value("UNAVAILABLE"));
    }

    @Test
    void updateCannotStealAnotherAssetsCode() throws Exception {
        Integer id = create("MON-003");
        mvc.perform(put("/api/assets/" + id).header(HttpHeaders.AUTHORIZATION, auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("code", "LPT-001", "name", "x", "category", "x", "status", "AVAILABLE")))
                .andExpect(status().isConflict());
    }

    @Test
    void updateUnknownAssetIsNotFound() throws Exception {
        mvc.perform(put("/api/assets/99999").header(HttpHeaders.AUTHORIZATION, auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("code", "X-1", "name", "x", "category", "x", "status", "AVAILABLE")))
                .andExpect(status().isNotFound());
    }

    private ResultActions save(String method, String path, String code, String category) throws Exception {
        var builder = "PUT".equals(method) ? put(path) : post(path);
        return mvc.perform(builder.header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json("code", code, "name", "Aset uji", "category", category, "status", "AVAILABLE")));
    }

    @Test
    void existingCategoryIsReusedRegardlessOfCase() throws Exception {
        save("POST", "/api/assets", "CAM-009", "  kAMERA ")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.category").value("Kamera"));
    }

    @Test
    void newCategoryIsTidiedAndCapitalized() throws Exception {
        save("POST", "/api/assets", "KBL-001", "  kabel    hdmi ")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.category").value("Kabel hdmi"));
    }

    @Test
    void updateAdoptsTheSpellingUsedByOtherAssets() throws Exception {
        Integer id = create("MON-005");
        save("PUT", "/api/assets/" + id, "MON-005", "laptop")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.category").value("Laptop"));
    }

    @Test
    void adminCanFixTheSpellingOfACategoryOnlyThisAssetUses() throws Exception {
        String body = save("POST", "/api/assets", "FRN-001", "furnitur kantor")
                .andExpect(jsonPath("$.data.category").value("Furnitur kantor"))
                .andReturn().getResponse().getContentAsString();
        Integer id = JsonPath.read(body, "$.data.id");

        save("PUT", "/api/assets/" + id, "FRN-001", "Furnitur Kantor")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.category").value("Furnitur Kantor"));
    }

    @Test
    void deleteRemovesAssetWithoutHistory() throws Exception {
        Integer id = create("MON-004");
        mvc.perform(delete("/api/assets/" + id).header(HttpHeaders.AUTHORIZATION, auth))
                .andExpect(status().isOk());
        mvc.perform(delete("/api/assets/" + id).header(HttpHeaders.AUTHORIZATION, auth))
                .andExpect(status().isNotFound());
    }
}
