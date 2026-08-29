package com.example.AI_mock_interviewer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class AiMockInterviewerApplication {

	public static void main(String[] args) {
		SpringApplication.run(AiMockInterviewerApplication.class, args);
	}

}
