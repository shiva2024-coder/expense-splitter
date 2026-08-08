package com.expensesplitter.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI expenseSplitterOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Expense Splitter API")
                        .description("Track group expenses and simplify debts with minimal transactions")
                        .version("1.0.0")
                        .contact(new Contact().name("Expense Splitter")));
    }
}
