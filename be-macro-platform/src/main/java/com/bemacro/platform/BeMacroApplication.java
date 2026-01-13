package com.bemacro.platform;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

@SpringBootApplication
@ComponentScan(basePackages = { "com.bemacro" }) // Scan all modules
public class BeMacroApplication {

    public static void main(String[] args) {
        SpringApplication.run(BeMacroApplication.class, args);
    }
}
