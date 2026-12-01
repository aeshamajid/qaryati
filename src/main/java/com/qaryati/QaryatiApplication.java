
package com.qaryati;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.resilience.annotation.EnableResilientMethods;
import org.springframework.data.web.config.EnableSpringDataWebSupport;

@SpringBootApplication
@EnableResilientMethods
@EnableSpringDataWebSupport(
		pageSerializationMode = EnableSpringDataWebSupport.PageSerializationMode.VIA_DTO
)
public class QaryatiApplication {

	public static void main(String[] args) {
		SpringApplication.run(QaryatiApplication.class, args);
	}
}
