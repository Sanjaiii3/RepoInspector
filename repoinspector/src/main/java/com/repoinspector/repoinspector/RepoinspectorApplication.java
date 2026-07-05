package com.repoinspector.repoinspector;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class RepoinspectorApplication {

	public static void main(String[] args) {
		SpringApplication.run(RepoinspectorApplication.class, args);
	}

}
