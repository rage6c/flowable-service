package com.example.flowableservice;

import com.example.flowableservice.config.WorkflowProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(WorkflowProperties.class)
public class FlowableWorkflowServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(FlowableWorkflowServiceApplication.class, args);
    }
}
