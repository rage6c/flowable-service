package com.example.flowableservice;

import org.flowable.engine.ProcessEngine;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class ApplicationContextTest {

    @Autowired
    private ProcessEngine processEngine;

    @Test
    void contextLoadsWithFlowableEnabled() {
        assertThat(processEngine).isNotNull();
    }
}
