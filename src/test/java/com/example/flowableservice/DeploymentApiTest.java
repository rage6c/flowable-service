package com.example.flowableservice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class DeploymentApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void deployValidBpmnReturnsDeploymentMetadata() throws Exception {
        ClassPathResource resource = new ClassPathResource("workflows/order-approval.bpmn20.xml");
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "order-approval.bpmn20.xml",
                "application/xml",
                resource.getInputStream());

        mockMvc.perform(multipart("/api/v1/workflow/deployments")
                        .file(file)
                        .param("processDefinitionKey", "OrderApproval")
                        .with(jwt()
                                .jwt(token -> token.subject("admin").claim("groups", java.util.List.of("FLOWABLE_ADMIN")))
                                .authorities(new SimpleGrantedAuthority("FLOWABLE_ADMIN"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.processDefinitionKey", is("OrderApproval")))
                .andExpect(jsonPath("$.data.status", is("ACTIVE")));
    }
}
