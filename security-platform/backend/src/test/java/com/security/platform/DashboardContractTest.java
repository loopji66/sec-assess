package com.security.platform;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class DashboardContractTest {
    @Autowired MockMvc mvc;
    @Test void healthIsAvailable() throws Exception {
        mvc.perform(get("/api/health")).andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"));
    }
    @Test void overviewExposesScanApi() throws Exception {
        mvc.perform(get("/api/overview")).andExpect(status().isOk())
            .andExpect(jsonPath("$.scanAvailable").value(true));
    }
    @Test void findingsReviewRequiresLocalActionHeader() throws Exception {
        mvc.perform(post("/api/scans/missing/findings/missing/review")
            .contentType("application/json").content("{\"verdict\":\"TRUE_POSITIVE\",\"note\":\"fixture\"}"))
            .andExpect(status().isForbidden());
    }
    @Test void scanRequiresLocalActionHeader() throws Exception {
        mvc.perform(post("/api/scans")).andExpect(status().isForbidden())
            .andExpect(jsonPath("$.status").value("DENIED"));
    }
}
