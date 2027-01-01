package com.spring.documentai.config;


import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.modelmapper.ModelMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ProjectConfiguration {

    @Bean
    public ModelMapper modelMapper() {
        return new ModelMapper();
    }

    @Bean
    public OpenAPI openAPI(){
        return new OpenAPI()
                .info(
                        new Info()
                                .title("DocumentAI - AI with Documents")
                                .description("REST API for DocumentAI")
                                .version("1.0.0")
                                .contact(new Contact()
                                        .name("Prasanna Kumar M")
                                        .email("kumardevengineer227@gmail.com")
                                )
                );

    }

}
