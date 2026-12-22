package com.loblaws.assessment.client;

import com.loblaws.assessment.exception.BackendApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.net.SocketTimeoutException;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class AuthorHistoryClientTest {

    private static final String BASE_URL = "https://backend.test/api/";

    private MockRestServiceServer server;
    private AuthorHistoryClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new AuthorHistoryClient(builder, BASE_URL);
    }

    @Test
    void serverErrorBecomesBackendApiException() {
        server.expect(requestTo(BASE_URL + "articles?author=epaga&page=1"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        BackendApiException ex = assertThrows(BackendApiException.class, () -> client.getArticles("epaga", 1));
        assertFalse(ex.isTimeout());
        assertTrue(ex.getMessage().contains("500"));
    }

    @Test
    void clientErrorBecomesBackendApiException() {
        server.expect(requestTo(BASE_URL + "article_users?username=epaga"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        BackendApiException ex = assertThrows(BackendApiException.class, () -> client.getUsers("epaga"));
        assertFalse(ex.isTimeout());
        assertTrue(ex.getMessage().contains("404"));
    }

    @Test
    void timeoutIsFlagged() {
        server.expect(requestTo(BASE_URL + "articles?author=epaga&page=1"))
                .andRespond(withException(new SocketTimeoutException("Read timed out")));

        BackendApiException ex = assertThrows(BackendApiException.class, () -> client.getArticles("epaga", 1));
        assertTrue(ex.isTimeout());
    }

    @Test
    void connectionFailureIsNotATimeout() {
        server.expect(requestTo(BASE_URL + "articles?author=epaga&page=1"))
                .andRespond(withException(new IOException("Connection refused")));

        BackendApiException ex = assertThrows(BackendApiException.class, () -> client.getArticles("epaga", 1));
        assertFalse(ex.isTimeout());
    }

    @Test
    void unreadableBodyBecomesBackendApiException() {
        server.expect(requestTo(BASE_URL + "articles?author=epaga&page=1"))
                .andRespond(withSuccess("not json", MediaType.APPLICATION_JSON));

        assertThrows(BackendApiException.class, () -> client.getArticles("epaga", 1));
    }
}
