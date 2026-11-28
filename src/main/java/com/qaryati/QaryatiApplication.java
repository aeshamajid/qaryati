package com.qaryati;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.resilience.annotation.EnableResilientMethods;

@SpringBootApplication
@EnableResilientMethods
public class QaryatiApplication {

	public static void main(String[] args) {
		SpringApplication.run(QaryatiApplication.class, args);
	}
}