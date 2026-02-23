package org.hypermcp.sample;

import io.modelcontextprotocol.server.transport.WebFluxSseServerTransportProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

/**
 * Created by: Sharan MH
 * on: 17/02/26
 */
@Slf4j
@SpringBootApplication(scanBasePackages = "org.hypermcp")
public class Main {

    static void main(String[] args) {
        SpringApplication.run(Main.class, args);
    }

    @Bean
    @Order(Ordered.LOWEST_PRECEDENCE)
    CommandLineRunner test(WebFluxSseServerTransportProvider provider) {
        return args ->{
            log.info("========== Sample Application Started===================");
            log.info("RouterFunction: {}", provider.getRouterFunction());
        };
    }

}
