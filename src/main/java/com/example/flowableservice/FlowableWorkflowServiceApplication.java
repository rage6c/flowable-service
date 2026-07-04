package com.example.flowableservice;

import com.example.flowableservice.config.WorkflowProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableConfigurationProperties(WorkflowProperties.class)
@EnableScheduling
public class FlowableWorkflowServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(FlowableWorkflowServiceApplication.class, args);
    }
}
