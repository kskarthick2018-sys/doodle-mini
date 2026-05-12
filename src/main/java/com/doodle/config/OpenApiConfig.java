package com.doodle.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Doodle Mini API")
                        .description("A high-performance meeting scheduling platform. " +
                                "Users can manage time slots in their personal calendars " +
                                "and schedule meetings on available slots.")
                        .version("1.0.0")
                        .contact(new Contact().name("Doodle Mini").email("api@doodle-mini.com")));
    }
}
