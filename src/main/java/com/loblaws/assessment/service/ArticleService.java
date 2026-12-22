package com.loblaws.assessment.service;

import com.loblaws.assessment.client.AuthorHistoryClient;
import com.loblaws.assessment.model.Article;
import com.loblaws.assessment.model.PagedResponse;
import com.loblaws.assessment.model.User;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class ArticleService {

    private final AuthorHistoryClient authorHistoryClient;

    public ArticleService(AuthorHistoryClient authorHistoryClient) {
        this.authorHistoryClient = authorHistoryClient;
    }

    /**
     * Main service method for author history retrieval. Will follow the business rules setout below.
     *
     * @param author the author's username
     * @param page   the first page of articles to fetch; every page after it up to total_pages is fetched too
     * @return the author's history: one title (or story_title) per article
     */
    public String[] getArticles(String author, int page) {

        // create/initialize the string array
        // (collected in a list because the size isn't known until every page has been read)
        List<String> history = new ArrayList<>();

        // call the article users api, pass the author information, check the about field
        PagedResponse<User> users = authorHistoryClient.getUsers(author);
        String about = null;
        if (users != null && users.getData() != null && !users.getData().isEmpty()) {
            about = users.getData().get(0).getAbout();
        }

        // if the about field is empty, we've been asked to not store a value for this item. At present there is no direction for storing the about field
        // TODO: the spec says to store a non-empty about value but never says where (step 7 returns only the
        //  history array). Nothing concrete was asked for it, so it is read and checked here and not stored.
        //  Confirm the intended destination before using it.
        if (hasText(about)) {
            // no storage home for about yet; see TODO above
        }

        // steps 4-6: query the articles api, add each record's title (falling back to story_title,
        // skipping the record if both are null or empty), and repeat for every page up to total_pages
        int currentPage = page;
        int totalPages;
        do {
            PagedResponse<Article> articles = authorHistoryClient.getArticles(author, currentPage);
            if (articles == null) {
                break;
            }
            if (articles.getData() != null) {
                for (Article article : articles.getData()) {
                    if (hasText(article.getTitle())) {
                        history.add(article.getTitle());
                    } else if (hasText(article.getStoryTitle())) {
                        history.add(article.getStoryTitle());
                    }
                }
            }
            totalPages = articles.getTotalPages();
            currentPage++;
        } while (currentPage <= totalPages);

        // step 7: return the history array
        return history.toArray(new String[0]);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isEmpty();
    }
}
