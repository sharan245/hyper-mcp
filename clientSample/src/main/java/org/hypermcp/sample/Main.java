package org.hypermcp.sample;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

/**
 * Created by: Sharan MH
 * on: 23/02/26
 */
@Slf4j
@SpringBootApplication(scanBasePackages = "org.hypermcp")
public class Main {

    @Bean
    public ObjectMapper objectMapper() {
        return JsonMapper.builder()
                .findAndAddModules()
                .build();
    }


    static void main(String[] args) {
        SpringApplication.run(Main.class, args);
    }

    @Bean
    @Order(Ordered.LOWEST_PRECEDENCE)
    CommandLineRunner startupLog() {
        return args -> log.info("========== Client Sample Application Started==========");
    }
}
