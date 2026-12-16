package com.example.bakimyonetim;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

import org.springframework.context.annotation.Bean;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootApplication
@EnableScheduling
public class BakimyonetimApplication {

	public static void main(String[] args) {
		SpringApplication.run(BakimyonetimApplication.class, args);
	}

	@Bean
	public CommandLineRunner dropConstraint(JdbcTemplate jdbcTemplate) {
		return args -> {
			try {
				jdbcTemplate.execute("ALTER TABLE breakdown_report DROP CONSTRAINT breakdown_report_durum_check");
				System.out.println("Constraint breakdown_report_durum_check dropped successfully.");
			} catch (Exception e) {
				System.out.println("Constraint might not exist or already dropped: " + e.getMessage());
			}
			try {
				jdbcTemplate.execute("ALTER TABLE work_request DROP CONSTRAINT work_request_durum_check");
				System.out.println("Constraint work_request_durum_check dropped successfully.");
			} catch (Exception e) {
				// Ignored
			}
		};
	}
}