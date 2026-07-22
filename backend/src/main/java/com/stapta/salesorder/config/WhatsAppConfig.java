package com.stapta.salesorder.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
public class WhatsAppConfig {

    @Value("${app.whatsapp.api-url:}")
    private String apiUrl;

    @Value("${app.whatsapp.api-key:}")
    private String apiKey;

    @Value("${app.whatsapp.owner-phone:}")
    private String ownerPhone;

    @Value("${app.whatsapp.simulation-mode:true}")
    private boolean simulationMode;

    public String getApiUrl() {
        return apiUrl;
    }

    public String getApiKey() {
        return apiKey;
    }

    public String getOwnerPhone() {
        return ownerPhone;
    }

    public boolean isSimulationMode() {
        return simulationMode;
    }
}