package org.example.client;

import com.sun.net.httpserver.HttpServer;
import org.example.config.DownstreamProperties;
import org.example.domain.DownstreamUnavailable;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import java.net.InetSocketAddress;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertThrows;

class DownstreamClientTimeoutTest {

    @Test
    void timeoutThrowsDownstreamUnavailable() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/check", ex -> {
            try {
                Thread.sleep(1000);
            } catch (InterruptedException ignored) {}
            ex.sendResponseHeaders(204, -1);
            ex.close();
        });
        server.start();

        try {
            var props = new DownstreamProperties();
            props.setBaseUrl("http://127.0.0.1:" + server.getAddress().getPort());
            props.setTimeout(Duration.ofMillis(200));

            var client = new DownstreamClient(RestClient.builder(), props);

            assertThrows(DownstreamUnavailable.class, () -> client.check("JIRA-1"));
        } finally {
            server.stop(0);
        }
    }
}