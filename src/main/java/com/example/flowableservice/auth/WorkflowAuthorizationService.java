package com.example.flowableservice.auth;

import com.example.flowableservice.config.WorkflowProperties;
import java.util.Collection;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;

@Service
public class WorkflowAuthorizationService {

    private final WorkflowProperties properties;

    public WorkflowAuthorizationService(WorkflowProperties properties) {
        this.properties = properties;
    }

    public boolean isAdmin(Authentication authentication) {
        return hasGroup(authentication, properties.getAdminGroup());
    }

    public void requireAdmin(Authentication authentication) {
        if (!isAdmin(authentication)) {
            throw new WorkflowAccessDeniedException("Administrator privileges are required.");
        }
    }

    public void requireCanStart(Authentication authentication, String processDefinitionKey) {
        if (isAdmin(authentication)) {
            return;
        }
        List<String> allowedGroups = properties.getAllowedProcessDefinitions().get(processDefinitionKey);
        if (allowedGroups == null || allowedGroups.stream().noneMatch(group -> hasGroup(authentication, group))) {
            throw new WorkflowAccessDeniedException("User cannot start process definition " + processDefinitionKey + ".");
        }
    }

    public boolean hasGroup(Authentication authentication, String group) {
        if (authentication == null || group == null) {
            return false;
        }
        Collection<? extends GrantedAuthority> authorities = authentication.getAuthorities();
        return authorities.stream().map(GrantedAuthority::getAuthority).anyMatch(group::equals);
    }

    public String currentUser(Authentication authentication) {
        return authentication == null ? "anonymous" : authentication.getName();
    }

    public List<String> currentGroups(Authentication authentication) {
        if (authentication == null) {
            return List.of();
        }
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();
    }
}
