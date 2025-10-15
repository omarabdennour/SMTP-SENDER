package com.gmail.smtp.bootstrap;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.net.UnknownHostException;

@Component
public class ApplicationIsRunningRenderer implements CommandLineRunner {

    private final Environment env;

    public ApplicationIsRunningRenderer(Environment env) {
        this.env = env;
    }

    @Override
    public void run(String... args) throws UnknownHostException {
        String protocol = "http";
        String serverPort = env.getProperty("server.port", "8080");
        String contextPath = env.getProperty("server.servlet.context-path", "").trim();
        if (contextPath.equals("/")) {
            contextPath = "";
        }

        String localHostAddress = InetAddress.getLocalHost().getHostAddress();

        String url = String.format("%s://localhost:%s%s", protocol, serverPort, contextPath);
        String externalUrl = String.format("%s://%s:%s%s", protocol, localHostAddress, serverPort, contextPath);

        // Fix: Wrap ternary in parentheses
        String profiles = env.getActiveProfiles().length == 0
                ? "dev"
                : String.join(",", env.getActiveProfiles());

        System.out.println("\n----------------------------------------------------------");
        System.out.println("Application is running! Access URLs: ");
        System.out.println("Local: \t\t" + url);
        System.out.println("External: \t" + externalUrl);
        System.out.println("Active Profiles: \t" + profiles);
        System.out.println("----------------------------------------------------------\n");
    }
}