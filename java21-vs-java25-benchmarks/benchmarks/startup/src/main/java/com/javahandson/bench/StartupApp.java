package com.javahandson.bench;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * A small but realistic Spring Boot web app (embedded Tomcat, Jackson, a few beans and endpoints).
 * run-all.ps1 starts it with -Dspring.context.exit=onRefresh, so the JVM exits as soon as the
 * application context is ready. That makes the whole process time a clean "startup time" number,
 * and the same switch is used for the AOT cache training run on JDK 25.
 */
@SpringBootApplication
public class StartupApp {

    public static void main(String[] args) {
        SpringApplication.run(StartupApp.class, args);
    }
}
