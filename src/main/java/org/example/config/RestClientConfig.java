package org.example.config;

import org.example.client.DownstreamClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    @Bean
    public DownstreamClient downstreamClient(RestClient.Builder builder, DownstreamProperties props) {
        return new DownstreamClient(builder, props);
    }
}