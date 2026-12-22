package com.loblaws.assessment.service;

import com.loblaws.assessment.client.AuthorHistoryClient;
import com.loblaws.assessment.exception.InvalidRequestException;
import com.loblaws.assessment.model.Article;
import com.loblaws.assessment.model.PagedResponse;
import com.loblaws.assessment.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ArticleServiceTest {

    private static final String AUTHOR = "epaga";

    @Mock
    private AuthorHistoryClient client;

    @InjectMocks
    private ArticleService service;

    @BeforeEach
    void defaultUser() {
        lenient().when(client.getUsers(AUTHOR)).thenReturn(page(1, 1, user("Java developer")));
    }

    @Test
    void usesTitleWhenPresent() {
        when(client.getArticles(AUTHOR, 1)).thenReturn(page(1, 1,
                article("Title A", "Story A"),
                article("Title B", null)));

        assertArrayEquals(new String[]{"Title A", "Title B"}, service.getArticles(AUTHOR, 1));
    }

    @Test
    void fallsBackToStoryTitleWhenTitleNullOrEmpty() {
        when(client.getArticles(AUTHOR, 1)).thenReturn(page(1, 1,
                article(null, "Story A"),
                article("", "Story B")));

        assertArrayEquals(new String[]{"Story A", "Story B"}, service.getArticles(AUTHOR, 1));
    }

    @Test
    void skipsRecordWhenTitleAndStoryTitleBothNullOrEmpty() {
        when(client.getArticles(AUTHOR, 1)).thenReturn(page(1, 1,
                article(null, null),
                article("", ""),
                article(null, ""),
                article("Kept", null)));

        assertArrayEquals(new String[]{"Kept"}, service.getArticles(AUTHOR, 1));
    }

    @Test
    void whitespaceOnlyTitleFallsBackToStoryTitle() {
        when(client.getArticles(AUTHOR, 1)).thenReturn(page(1, 1,
                article("   ", "Story A"),
                article("\t\n", "Story B")));

        assertArrayEquals(new String[]{"Story A", "Story B"}, service.getArticles(AUTHOR, 1));
    }

    @Test
    void skipsRecordWhenTitleAndStoryTitleBothBlank() {
        when(client.getArticles(AUTHOR, 1)).thenReturn(page(1, 1,
                article("   ", "  "),
                article("Kept", null)));

        assertArrayEquals(new String[]{"Kept"}, service.getArticles(AUTHOR, 1));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t", " \n "})
    void rejectsBlankAuthorWithoutCallingBackend(String author) {
        assertThrows(InvalidRequestException.class, () -> service.getArticles(author, 1));
        verifyNoInteractions(client);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
    void rejectsPageBelowOneWithoutCallingBackend(int page) {
        assertThrows(InvalidRequestException.class, () -> service.getArticles(AUTHOR, page));
        verify(client, never()).getUsers(anyString());
        verify(client, never()).getArticles(anyString(), anyInt());
    }

    @Test
    void trimsAuthorBeforeCallingBackend() {
        when(client.getArticles(AUTHOR, 1)).thenReturn(page(1, 1, article("Title A", null)));

        assertArrayEquals(new String[]{"Title A"}, service.getArticles("  " + AUTHOR + " ", 1));
        verify(client).getUsers(AUTHOR);
    }

    @Test
    void fetchesEveryPageUpToTotalPagesInOrder() {
        when(client.getArticles(AUTHOR, 1)).thenReturn(page(1, 3, article("P1", null)));
        when(client.getArticles(AUTHOR, 2)).thenReturn(page(2, 3, article(null, "P2")));
        when(client.getArticles(AUTHOR, 3)).thenReturn(page(3, 3, article("P3", null)));

        assertArrayEquals(new String[]{"P1", "P2", "P3"}, service.getArticles(AUTHOR, 1));
        verify(client, never()).getArticles(AUTHOR, 4);
    }

    @Test
    void startsAtRequestedPage() {
        when(client.getArticles(AUTHOR, 2)).thenReturn(page(2, 3, article("P2", null)));
        when(client.getArticles(AUTHOR, 3)).thenReturn(page(3, 3, article("P3", null)));

        assertArrayEquals(new String[]{"P2", "P3"}, service.getArticles(AUTHOR, 2));
        verify(client, never()).getArticles(AUTHOR, 1);
    }

    @Test
    void rejectsPagePastLastPage() {
        when(client.getArticles(AUTHOR, 2)).thenReturn(page(2, 1));

        InvalidRequestException ex = assertThrows(InvalidRequestException.class, () -> service.getArticles(AUTHOR, 2));
        assertEquals("page 2 is out of range; author has 1 page", ex.getMessage());
        verify(client, never()).getArticles(AUTHOR, 3);
    }

    @Test
    void rejectsPagePastLastPageForAuthorWithNoArticles() {
        when(client.getArticles(AUTHOR, 2)).thenReturn(page(2, 0));

        InvalidRequestException ex = assertThrows(InvalidRequestException.class, () -> service.getArticles(AUTHOR, 2));
        assertEquals("page 2 is out of range; author has 0 pages", ex.getMessage());
    }

    @Test
    void lastPageIsInRange() {
        when(client.getArticles(AUTHOR, 3)).thenReturn(page(3, 3, article("P3", null)));

        assertArrayEquals(new String[]{"P3"}, service.getArticles(AUTHOR, 3));
    }

    @Test
    void noArticlesReturnsEmptyAndQueriesOnce() {
        when(client.getArticles(AUTHOR, 1)).thenReturn(page(1, 0));

        assertArrayEquals(new String[0], service.getArticles(AUTHOR, 1));
        verify(client).getArticles(eq(AUTHOR), anyInt());
    }

    @Test
    void nullArticlesResponseReturnsEmpty() {
        when(client.getArticles(AUTHOR, 1)).thenReturn(null);

        assertArrayEquals(new String[0], service.getArticles(AUTHOR, 1));
    }

    @Test
    void aboutIsNotAddedToHistory() {
        // about has no storage home in the spec (see TODO in ArticleService)
        when(client.getArticles(AUTHOR, 1)).thenReturn(page(1, 1, article("Title A", null)));

        assertArrayEquals(new String[]{"Title A"}, service.getArticles(AUTHOR, 1));
        verify(client).getUsers(AUTHOR);
    }

    @Test
    void unknownUserStillReturnsArticles() {
        when(client.getUsers(AUTHOR)).thenReturn(page(1, 0));
        when(client.getArticles(AUTHOR, 1)).thenReturn(page(1, 1, article("Title A", null)));

        assertArrayEquals(new String[]{"Title A"}, service.getArticles(AUTHOR, 1));
    }

    @Test
    void nullUsersResponseStillReturnsArticles() {
        when(client.getUsers(AUTHOR)).thenReturn(null);
        when(client.getArticles(AUTHOR, 1)).thenReturn(page(1, 1, article("Title A", null)));

        assertArrayEquals(new String[]{"Title A"}, service.getArticles(AUTHOR, 1));
    }

    @SafeVarargs
    private static <T> PagedResponse<T> page(int page, int totalPages, T... items) {
        PagedResponse<T> response = new PagedResponse<>();
        response.setPage(page);
        response.setPerPage(10);
        response.setTotal(items.length);
        response.setTotalPages(totalPages);
        response.setData(List.copyOf(Arrays.asList(items)));
        return response;
    }

    private static Article article(String title, String storyTitle) {
        Article article = new Article();
        article.setAuthor(AUTHOR);
        article.setTitle(title);
        article.setStoryTitle(storyTitle);
        return article;
    }

    private static User user(String about) {
        User user = new User();
        user.setUsername(AUTHOR);
        user.setAbout(about);
        return user;
    }
}
