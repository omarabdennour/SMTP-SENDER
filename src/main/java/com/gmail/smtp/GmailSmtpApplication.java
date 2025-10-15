package com.gmail.smtp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class GmailSmtpApplication {

    public static void main(String[] args) {
        SpringApplication.run(GmailSmtpApplication.class, args);
    }

}
