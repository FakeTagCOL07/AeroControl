package co.edu.uts.aerocontrol;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class AeroControlApplication {

    public static void main(String[] args) {
        SpringApplication.run(AeroControlApplication.class, args);
    }
}
