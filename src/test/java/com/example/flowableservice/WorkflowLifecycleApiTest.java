package com.example.flowableservice;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class WorkflowLifecycleApiTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void deployStartClaimAndCompleteUserTask() throws Exception {
        deployOrderApproval();

        String startResponse = mockMvc.perform(post("/api/v1/workflow/instances")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(Map.of(
                                "processDefinitionKey", "OrderApproval",
                                "businessKey", "ORD-0042",
                                "variables", Map.of("amount", 1500, "approverLanId", "A5201835"))))
                        .with(jwtUser()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.processDefinitionKey", is("OrderApproval")))
                .andExpect(jsonPath("$.data.status", is("RUNNING")))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String processInstanceId = JsonPath.read(startResponse, "$.data.id");

        String tasksResponse = mockMvc.perform(get("/api/v1/workflow/tasks").with(jwtUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.processInstanceId == '" + processInstanceId + "')].processInstanceId").exists())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String taskId = readFirstString(tasksResponse, "$.data[?(@.processInstanceId == '" + processInstanceId + "')].id");

        mockMvc.perform(post("/api/v1/workflow/tasks/{id}/claim", taskId).with(jwtUser()))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/workflow/tasks/{id}/complete", taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(Map.of("variables", Map.of("approved", true))))
                        .with(jwtUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.taskId", is(taskId)))
                .andExpect(jsonPath("$.data.status", is("COMPLETED")));
    }

    @Test
    void userOutsideCandidateGroupCannotClaimTask() throws Exception {
        deployOrderApproval();

        String startResponse = mockMvc.perform(post("/api/v1/workflow/instances")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(Map.of(
                                "processDefinitionKey", "OrderApproval",
                                "businessKey", "ORD-0099",
                                "variables", Map.of("amount", 100))))
                        .with(jwtUser()))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String processInstanceId = JsonPath.read(startResponse, "$.data.id");

        String tasksResponse = mockMvc.perform(get("/api/v1/workflow/tasks").with(jwtUser()))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String taskId = readFirstString(tasksResponse, "$.data[?(@.processInstanceId == '" + processInstanceId + "')].id");

        mockMvc.perform(post("/api/v1/workflow/tasks/{id}/claim", taskId).with(jwtOutsider()))
                .andExpect(status().isForbidden());
    }

    private void deployOrderApproval() throws Exception {
        ClassPathResource resource = new ClassPathResource("workflows/order-approval.bpmn20.xml");
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "order-approval.bpmn20.xml",
                "application/xml",
                resource.getInputStream());

        mockMvc.perform(multipart("/api/v1/workflow/deployments")
                        .file(file)
                        .param("processDefinitionKey", "OrderApproval")
                        .with(jwtAdmin()))
                .andExpect(status().isCreated());
    }

    private static org.springframework.test.web.servlet.request.RequestPostProcessor jwtAdmin() {
        return jwt()
                .jwt(token -> token.subject("admin").claim("groups", List.of("FLOWABLE_ADMIN")))
                .authorities(new SimpleGrantedAuthority("FLOWABLE_ADMIN"));
    }

    private static org.springframework.test.web.servlet.request.RequestPostProcessor jwtUser() {
        return jwt()
                .jwt(token -> token.subject("A5201835").claim("groups", List.of("FLOWABLE_USER")))
                .authorities(new SimpleGrantedAuthority("FLOWABLE_USER"));
    }

    private static org.springframework.test.web.servlet.request.RequestPostProcessor jwtOutsider() {
        return jwt()
                .jwt(token -> token.subject("B0000001").claim("groups", List.of("OTHER_GROUP")))
                .authorities(new SimpleGrantedAuthority("OTHER_GROUP"));
    }

    private static String readFirstString(String json, String path) {
        List<String> values = JsonPath.read(json, path);
        return values.getFirst();
    }
}
