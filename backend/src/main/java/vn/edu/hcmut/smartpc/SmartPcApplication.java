package vn.edu.hcmut.smartpc;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class SmartPcApplication {
    public static void main(String[] args) {
        SpringApplication.run(SmartPcApplication.class, args);
    }
}
