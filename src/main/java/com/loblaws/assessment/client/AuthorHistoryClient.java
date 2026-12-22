package com.loblaws.assessment.client;

import com.loblaws.assessment.exception.BackendApiException;
import com.loblaws.assessment.model.Article;
import com.loblaws.assessment.model.PagedResponse;
import com.loblaws.assessment.model.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.util.function.Supplier;

/**
 * Calls the two backend endpoints: {@code article_users} and {@code articles}.
 * Any failure is rethrown as a {@link BackendApiException}.
 */
@Component
public class AuthorHistoryClient {

    private static final ParameterizedTypeReference<PagedResponse<User>> USERS_TYPE =
            new ParameterizedTypeReference<>() {};
    private static final ParameterizedTypeReference<PagedResponse<Article>> ARTICLES_TYPE =
            new ParameterizedTypeReference<>() {};

    private final RestClient restClient;

    public AuthorHistoryClient(RestClient.Builder builder,
                               @Value("${backend.api.base-url}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    /** GET article_users?username= */
    public PagedResponse<User> getUsers(String username) {
        return call("article_users", () -> restClient.get()
                .uri(uri -> uri.path("article_users").queryParam("username", username).build())
                .retrieve()
                .body(USERS_TYPE));
    }

    /** GET articles?author=&page= */
    public PagedResponse<Article> getArticles(String author, int page) {
        return call("articles (page " + page + ")", () -> restClient.get()
                .uri(uri -> uri.path("articles")
                        .queryParam("author", author)
                        .queryParam("page", page)
                        .build())
                .retrieve()
                .body(ARTICLES_TYPE));
    }

    private static <T> T call(String endpoint, Supplier<T> request) {
        try {
            return request.get();
        } catch (RestClientResponseException ex) {
            throw new BackendApiException(
                    endpoint + " returned HTTP " + ex.getStatusCode().value(), ex, false);
        } catch (RestClientException ex) {
            throw new BackendApiException(endpoint + " call failed: " + ex.getMessage(), ex, isTimeout(ex));
        }
    }

    private static boolean isTimeout(Throwable ex) {
        for (Throwable t = ex; t != null; t = t.getCause()) {
            if (t instanceof SocketTimeoutException || t instanceof HttpTimeoutException) {
                return true;
            }
        }
        return false;
    }
}
