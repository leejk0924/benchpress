package com.benchpress;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.MountableFile;

@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

	@Bean
	@ServiceConnection
	MySQLContainer mysqlContainer() {
		// 운영과 같은 init 스크립트로 도메인 스키마와 권한을 만든다
		return new MySQLContainer(DockerImageName.parse("mysql:8.4"))
				.withCopyFileToContainer(MountableFile.forHostPath("../../infra/mysql/init/02-schemas.sh", 0755),
						"/docker-entrypoint-initdb.d/02-schemas.sh");
	}

	@Bean
	@ServiceConnection(name = "redis")
	GenericContainer<?> redisContainer() {
		return new GenericContainer<>(DockerImageName.parse("redis:7.4")).withExposedPorts(6379);
	}

}
