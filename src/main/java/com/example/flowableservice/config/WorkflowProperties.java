package com.example.flowableservice.config;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "flowable.workflow")
public class WorkflowProperties {

    private String adminGroup = "FLOWABLE_ADMIN";
    private String jwksUri = "https://auth.example.com/.well-known/jwks.json";
    private String serviceAudience = "flowable-workflow-service";
    private Map<String, List<String>> allowedProcessDefinitions = new HashMap<>();
    private ServiceTask serviceTask = new ServiceTask();
    private DeadLetter deadLetter = new DeadLetter();

    public String getAdminGroup() {
        return adminGroup;
    }

    public void setAdminGroup(String adminGroup) {
        this.adminGroup = adminGroup;
    }

    public String getJwksUri() {
        return jwksUri;
    }

    public void setJwksUri(String jwksUri) {
        this.jwksUri = jwksUri;
    }

    public String getServiceAudience() {
        return serviceAudience;
    }

    public void setServiceAudience(String serviceAudience) {
        this.serviceAudience = serviceAudience;
    }

    public Map<String, List<String>> getAllowedProcessDefinitions() {
        return allowedProcessDefinitions;
    }

    public void setAllowedProcessDefinitions(Map<String, List<String>> allowedProcessDefinitions) {
        this.allowedProcessDefinitions = allowedProcessDefinitions;
    }

    public ServiceTask getServiceTask() {
        return serviceTask;
    }

    public void setServiceTask(ServiceTask serviceTask) {
        this.serviceTask = serviceTask;
    }

    public DeadLetter getDeadLetter() {
        return deadLetter;
    }

    public void setDeadLetter(DeadLetter deadLetter) {
        this.deadLetter = deadLetter;
    }

    public static class ServiceTask {
        private List<String> allowlist = new ArrayList<>();

        public List<String> getAllowlist() {
            return allowlist;
        }

        public void setAllowlist(List<String> allowlist) {
            this.allowlist = allowlist;
        }
    }

    public static class DeadLetter {
        private boolean autoSuspend = true;

        public boolean isAutoSuspend() {
            return autoSuspend;
        }

        public void setAutoSuspend(boolean autoSuspend) {
            this.autoSuspend = autoSuspend;
        }
    }
}
