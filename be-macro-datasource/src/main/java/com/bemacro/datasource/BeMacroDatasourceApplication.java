package com.bemacro.datasource;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication
@EnableFeignClients(basePackages = "com.bemacro.integration")
@EntityScan(basePackages = { "com.bemacro.domain", "com.bemacro.datasource.domain" })
@EnableJpaRepositories(basePackages = "com.bemacro.datasource.repository")
@ComponentScan(basePackages = { "com.bemacro.common", "com.bemacro.datasource", "com.bemacro.integration" })
public class BeMacroDatasourceApplication {

    public static void main(String[] args) {
        SpringApplication.run(BeMacroDatasourceApplication.class, args);
    }
}
