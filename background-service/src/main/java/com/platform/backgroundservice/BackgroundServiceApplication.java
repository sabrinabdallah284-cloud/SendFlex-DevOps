
package com.platform.backgroundservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class BackgroundServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(BackgroundServiceApplication.class, args);
    }

}
