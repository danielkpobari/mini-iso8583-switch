package com.baghadom.mini_switch.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "netty")
public class NettyConfig {

    private int port = 5000;
    private int timeoutSeconds = 30;

    public int getPort() { return port; }
    public void setPort(int port) { this.port = port; }

    public int getTimeoutSeconds() { return timeoutSeconds; }
    public void setTimeoutSeconds(int timeoutSeconds) { this.timeoutSeconds = timeoutSeconds; }
}
