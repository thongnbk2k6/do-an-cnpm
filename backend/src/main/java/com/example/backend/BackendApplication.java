package com.example.backend;

import java.util.TimeZone;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

import com.example.backend.integration.sepay.SepayProperties;

// @EnableScheduling nằm ở config/SchedulingConfig (bật/tắt theo app.jobs.enabled).
@EnableConfigurationProperties(SepayProperties.class)
@SpringBootApplication
public class BackendApplication {

	public static void main(String[] args) {
		// Windows reports Vietnam time as the legacy ID "Asia/Saigon", which postgres:17 rejects.
		// Run the JVM in UTC (columns are TIMESTAMPTZ); the frontend converts to local time.
		TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
		SpringApplication.run(BackendApplication.class, args);
	}

}
