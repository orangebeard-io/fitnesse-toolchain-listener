package io.orangebeard.listener;

import com.sun.net.httpserver.HttpServer;
import fitnesse.testsystems.TestSystem;
import io.orangebeard.client.OrangebeardProperties;
import io.orangebeard.client.entity.log.LogLevel;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class PersonalAccessTokenTest {
    private static final String PERSONAL_TOKEN = "obp_Abc123-def_456";

    private final LinkedBlockingQueue<String> authorizations = new LinkedBlockingQueue<>();
    private HttpServer server;

    @BeforeEach
    public void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            authorizations.add(String.valueOf(exchange.getRequestHeaders().getFirst("Authorization")));
            byte[] body = "\"11111111-1111-1111-1111-111111111111\"".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(201, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    public void stopServer() {
        server.stop(0);
    }

    @Test
    public void a_personal_access_token_is_sent_to_orangebeard() throws InterruptedException {
        OrangebeardProperties properties = new OrangebeardProperties(
                "http://127.0.0.1:" + server.getAddress().getPort(), PERSONAL_TOKEN, "project", "test set",
                "description", new HashSet<>(), LogLevel.DEBUG, false);
        TestSystem testSystem = mock(TestSystem.class);
        when(testSystem.getName()).thenReturn("slim");

        new OrangebeardTestSystemListener(properties).testSystemStarted(testSystem);

        assertThat(authorizations.poll(10, TimeUnit.SECONDS)).isEqualTo("Bearer " + PERSONAL_TOKEN);
    }
}
