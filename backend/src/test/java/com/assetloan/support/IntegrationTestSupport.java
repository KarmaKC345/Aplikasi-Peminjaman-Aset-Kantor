package com.assetloan.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/** Dasar integration test: aplikasi utuh + H2 + data seed (admin, budi, siti, 6 aset). */
@SpringBootTest
@AutoConfigureMockMvc
public abstract class IntegrationTestSupport {

    protected static final ZoneId OFFICE_ZONE = ZoneId.of("Asia/Jakarta");

    @Autowired
    protected MockMvc mvc;

    protected String login(String username, String password) throws Exception {
        MvcResult result = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("username", username, "password", password)))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.token");
    }

    protected String adminToken() throws Exception {
        return login("admin", "admin123");
    }

    protected String budiToken() throws Exception {
        return login("budi", "user123");
    }

    protected String sitiToken() throws Exception {
        return login("siti", "user123");
    }

    protected static String bearer(String token) {
        return "Bearer " + token;
    }

    protected static LocalDate today() {
        return LocalDate.now(OFFICE_ZONE);
    }

    /** JSON datar dari pasangan key/value. Nilai {@code null} ditulis sebagai null JSON. */
    protected static String json(Object... keyValues) {
        StringBuilder sb = new StringBuilder("{");
        for (int i = 0; i < keyValues.length; i += 2) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append('"').append(keyValues[i]).append("\":");
            Object v = keyValues[i + 1];
            if (v == null || v instanceof Number || v instanceof Boolean) {
                sb.append(v);
            } else {
                sb.append('"').append(v.toString().replace("\"", "\\\"")).append('"');
            }
        }
        return sb.append('}').toString();
    }
}
