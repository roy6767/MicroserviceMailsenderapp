package se.hitract.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class PropertiesService {

    @Value("${app.version}")
    private String version;

    @Value("${app.environment:DEV}")
    private String environment;

    public String getVersion() {
        return version;
    }

    public String getEnvironment() {
        return environment;
    }

    public boolean isProd() {
        return "PROD".equalsIgnoreCase(environment);
    }

    public boolean isTest() {
        return "TEST".equalsIgnoreCase(environment);
    }

    public boolean isDev() {
        return "DEV".equalsIgnoreCase(environment);
    }
}
