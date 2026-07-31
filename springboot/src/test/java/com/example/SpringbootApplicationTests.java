package com.example;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "app.websocket.enabled=false",
        "spring.flyway.enabled=false"
})
class SpringbootApplicationTests {

    @Test
    void contextLoads() {
    }
}
