package com.example.flowableservice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ContractApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void openApiIncludesWorkflowEndpoints() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths", hasKey("/api/v1/workflow/deployments")))
                .andExpect(jsonPath("$.paths", hasKey("/api/v1/workflow/instances")))
                .andExpect(jsonPath("$.paths", hasKey("/api/v1/workflow/tasks")))
                .andExpect(jsonPath("$.paths", hasKey("/api/v1/workflow/admin/dead-letter-jobs")));
    }

    @Test
    void successfulWorkflowResponsesUseEnvelope() throws Exception {
        mockMvc.perform(get("/api/v1/workflow/deployments").with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", notNullValue()))
                .andExpect(jsonPath("$.error").doesNotExist());
    }
}
