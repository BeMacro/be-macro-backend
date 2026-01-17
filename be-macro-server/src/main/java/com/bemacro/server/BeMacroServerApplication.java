package com.bemacro.server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

@SpringBootApplication
@ComponentScan(basePackages = "com.bemacro")
public class BeMacroServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(BeMacroServerApplication.class, args);
    }
}
