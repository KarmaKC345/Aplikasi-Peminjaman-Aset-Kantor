package com.assetloan.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.assetloan.support.IntegrationTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

/** Membuktikan pembatasan role ditegakkan di API, bukan hanya disembunyikan di tampilan. */
class SecurityIntegrationTest extends IntegrationTestSupport {

    private static final String ASSET_BODY = json("code", "SEC-001", "name", "x", "category", "x", "status", "AVAILABLE");

    @Test
    void requestsWithoutTokenAreUnauthorized() throws Exception {
        mvc.perform(get("/api/assets")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
        mvc.perform(get("/api/loans/my")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void tamperedTokenIsUnauthorized() throws Exception {
        String token = budiToken();
        String tampered = token.substring(0, token.length() - 4) + "abcd";
        mvc.perform(get("/api/loans/my").header(HttpHeaders.AUTHORIZATION, bearer(tampered)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void userCannotCallAnyAdminEndpoint() throws Exception {
        String auth = bearer(budiToken());
        mvc.perform(get("/api/assets").header(HttpHeaders.AUTHORIZATION, auth)).andExpect(status().isForbidden());
        mvc.perform(post("/api/assets").header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON).content(ASSET_BODY)).andExpect(status().isForbidden());
        mvc.perform(put("/api/assets/1").header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON).content(ASSET_BODY)).andExpect(status().isForbidden());
        mvc.perform(delete("/api/assets/1").header(HttpHeaders.AUTHORIZATION, auth)).andExpect(status().isForbidden());
        mvc.perform(get("/api/loans").header(HttpHeaders.AUTHORIZATION, auth)).andExpect(status().isForbidden());
        mvc.perform(patch("/api/loans/1/approve").header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isForbidden());
        mvc.perform(patch("/api/loans/1/reject").header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON).content(json("note", "x")))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/api/loans/1/return").header(HttpHeaders.AUTHORIZATION, auth))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Anda tidak memiliki akses ke fitur ini"));
    }

    @Test
    void adminCannotSubmitLoansOrReadUserHistory() throws Exception {
        String auth = bearer(adminToken());
        mvc.perform(post("/api/loans").header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isForbidden());
        mvc.perform(get("/api/loans/my").header(HttpHeaders.AUTHORIZATION, auth)).andExpect(status().isForbidden());
    }

    @Test
    void onlyTheBorrowerRoleMayCancelAndOnlyAdminsSeeTheSummary() throws Exception {
        mvc.perform(patch("/api/loans/1/cancel").header(HttpHeaders.AUTHORIZATION, bearer(adminToken())))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/loans/summary").header(HttpHeaders.AUTHORIZATION, bearer(budiToken())))
                .andExpect(status().isForbidden());
    }

    @Test
    void apiDocumentationIsPublic() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/loans/{id}/cancel']").exists())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"));
    }

    @Test
    void userCanReadAvailableAssets() throws Exception {
        mvc.perform(get("/api/assets/available").header(HttpHeaders.AUTHORIZATION, bearer(budiToken())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.code == 'CAM-002')]").isEmpty());
    }
}
