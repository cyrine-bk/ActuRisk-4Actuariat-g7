package com.awd.claim.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** Valeurs acturisk.notification.* du Config Server, relues apres POST /actuator/refresh. */
@Component
@ConfigurationProperties(prefix = "acturisk.notification")
public class NotificationProperties {

    private String prefix = "NOTIFICATION :";

    public String getPrefix() { return prefix; }
    public void setPrefix(String prefix) { this.prefix = prefix; }
}
