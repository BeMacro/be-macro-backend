package com.bemacro.server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication
@ComponentScan(basePackages = "com.bemacro")
@EnableJpaRepositories(basePackages = "com.bemacro")
@EntityScan(basePackages = "com.bemacro")
@EnableFeignClients(basePackages = "com.bemacro")
public class BeMacroServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(BeMacroServerApplication.class, args);
    }
}
