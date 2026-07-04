package com.example.flowableservice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class SecuritySmokeTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void workflowEndpointRejectsUnauthenticatedRequest() throws Exception {
        mockMvc.perform(get("/api/v1/workflow/deployments"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deployEndpointRejectsNonAdminUser() throws Exception {
        mockMvc.perform(multipart("/api/v1/workflow/deployments")
                        .file("file", "<definitions/>".getBytes())
                        .param("processDefinitionKey", "OrderApproval")
                        .with(jwt()
                                .jwt(token -> token.subject("A5201835").claim("groups", java.util.List.of("FLOWABLE_USER")))
                                .authorities(new SimpleGrantedAuthority("FLOWABLE_USER"))))
                .andExpect(status().isForbidden());
    }
}
