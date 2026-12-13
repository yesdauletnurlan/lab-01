package org.example.client;

import org.example.config.DownstreamProperties;
import org.example.domain.DownstreamRejected;
import org.example.domain.DownstreamUnavailable;
import org.slf4j.MDC;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.function.Function;

public class DownstreamClient {

    private final RestClient restClient;

    public DownstreamClient(RestClient.Builder builder, DownstreamProperties props) {

        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(props.getTimeout());
        factory.setReadTimeout(props.getTimeout());

        this.restClient = builder
                .baseUrl(props.getBaseUrl())
                .requestFactory(factory)
                .requestInterceptor((req, body, exec) -> {
                    String id = MDC.get("correlationId");
                    if (id != null) {
                        req.getHeaders().set("X-Correlation-Id", id);
                    }
                    return exec.execute(req, body);
                })
                .build();
    }

    public void check(String businessKey) {
        try {
            restClient.post()
                    .uri("/check")
                    .body(businessKey)
                    .retrieve()
                    .toBodilessEntity();
        } catch (ResourceAccessException e) {
            throw new DownstreamUnavailable("downstream timeout");
        } catch (RestClientResponseException e) {
            int status = e.getStatusCode().value();
            if (status == 429 || status >= 500) {
                throw new DownstreamUnavailable("downstream " + status);
            }
            throw new DownstreamRejected("downstream " + status);
        }
    }
}