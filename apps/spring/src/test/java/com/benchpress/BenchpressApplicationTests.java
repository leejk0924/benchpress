package com.benchpress;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = {"benchpress.admin.username=admin", "benchpress.admin.password=test"})
class BenchpressApplicationTests {

	@Test
	void contextLoads() {
	}

}
