package org.hypermcp.server.configuration;

import org.hypermcp.server.specification.tools.AsyncToolsRegistration;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

/**
 * Created by: Sharan MH
 * on: 17/02/26
 */

@Configuration
public class RegisterSpecifications {


    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    CommandLineRunner registerToolsOnStartup(AsyncToolsRegistration asyncToolsRegistration) {
        return args -> asyncToolsRegistration.registerToolSpecification();
    }
}
