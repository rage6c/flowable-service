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

    @Test
    void deployInvalidBpmnReturnsStructuredBadRequest() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "invalid.bpmn20.xml",
                "application/xml",
                "<definitions>".getBytes());

        mockMvc.perform(multipart("/api/v1/workflow/deployments")
                        .file(file)
                        .param("processDefinitionKey", "OrderApproval")
                        .with(jwtAdmin()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code", is("INVALID_REQUEST")));
    }

    @Test
    void deployServiceTaskToNonAllowlistedHostReturnsBadRequest() throws Exception {
        String bpmn = """
                <?xml version="1.0" encoding="UTF-8"?>
                <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL"
                             xmlns:flowable="http://flowable.org/bpmn"
                             targetNamespace="http://example.com/flowable">
                  <process id="OrderApproval" isExecutable="true">
                    <startEvent id="Start"/>
                    <sequenceFlow id="flow1" sourceRef="Start" targetRef="ServiceTask_CallExternal"/>
                    <serviceTask id="ServiceTask_CallExternal" flowable:http="https://evil.example.net/orders"/>
                    <sequenceFlow id="flow2" sourceRef="ServiceTask_CallExternal" targetRef="End"/>
                    <endEvent id="End"/>
                  </process>
                </definitions>
                """;
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "blocked.bpmn20.xml",
                "application/xml",
                bpmn.getBytes());

        mockMvc.perform(multipart("/api/v1/workflow/deployments")
                        .file(file)
                        .param("processDefinitionKey", "OrderApproval")
                        .with(jwtAdmin()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.message", org.hamcrest.Matchers.containsString("not allowlisted")));
    }

    private static org.springframework.test.web.servlet.request.RequestPostProcessor jwtAdmin() {
        return jwt()
                .jwt(token -> token.subject("admin").claim("groups", java.util.List.of("FLOWABLE_ADMIN")))
                .authorities(new SimpleGrantedAuthority("FLOWABLE_ADMIN"));
    }
}
