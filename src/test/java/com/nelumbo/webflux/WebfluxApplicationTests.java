package com.nelumbo.webflux;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@TestPropertySource(properties = {
    "spring.r2dbc.password=root"
})
class WebfluxApplicationTests {

	@Test
	void contextLoads() {
	}

}
