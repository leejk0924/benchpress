package com.benchpress;

import org.springframework.boot.SpringApplication;

public class TestBenchpressApplication {

	public static void main(String[] args) {
		SpringApplication.from(BenchpressApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
