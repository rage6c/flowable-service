package com.example.flowableservice.service;

import com.example.flowableservice.config.WorkflowProperties;
import java.io.InputStream;
import java.net.URI;
import java.util.HashSet;
import java.util.Set;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.springframework.stereotype.Component;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

@Component
public class DeploymentValidator {

    private final WorkflowProperties properties;

    public DeploymentValidator(WorkflowProperties properties) {
        this.properties = properties;
    }

    public void validate(InputStream bpmn, String expectedProcessDefinitionKey) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            var document = factory.newDocumentBuilder().parse(new InputSource(bpmn));
            Set<String> processKeys = processKeys(document.getElementsByTagNameNS("*", "process"));
            if (!processKeys.contains(expectedProcessDefinitionKey)) {
                throw new WorkflowValidationException("BPMN does not contain process definition key " + expectedProcessDefinitionKey + ".");
            }
            validateServiceTaskHosts(document.getElementsByTagNameNS("*", "serviceTask"));
        } catch (WorkflowValidationException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new WorkflowValidationException("Malformed BPMN XML: " + exception.getMessage());
        }
    }

    private Set<String> processKeys(NodeList nodes) {
        Set<String> keys = new HashSet<>();
        for (int index = 0; index < nodes.getLength(); index++) {
            Node node = nodes.item(index);
            if (node instanceof Element element && element.hasAttribute("id")) {
                keys.add(element.getAttribute("id"));
            }
        }
        return keys;
    }

    private void validateServiceTaskHosts(NodeList serviceTasks) {
        for (int index = 0; index < serviceTasks.getLength(); index++) {
            Node node = serviceTasks.item(index);
            if (node instanceof Element element) {
                validateUrlAttribute(element, "flowable:http");
                validateUrlAttribute(element, "flowable:url");
                validateUrlAttribute(element, "url");
            }
        }
    }

    private void validateUrlAttribute(Element element, String attributeName) {
        if (!element.hasAttribute(attributeName)) {
            return;
        }
        String value = element.getAttribute(attributeName);
        if (!value.startsWith("http://") && !value.startsWith("https://")) {
            return;
        }
        String host = URI.create(value).getHost();
        if (host == null || properties.getServiceTask().getAllowlist().stream().noneMatch(allowed -> matchesHost(allowed, host))) {
            throw new WorkflowValidationException("Service task target host is not allowlisted: " + host);
        }
    }

    private boolean matchesHost(String allowed, String host) {
        String allowedHost = allowed.contains(":") ? allowed.substring(0, allowed.indexOf(':')) : allowed;
        return allowedHost.equalsIgnoreCase(host);
    }
}
