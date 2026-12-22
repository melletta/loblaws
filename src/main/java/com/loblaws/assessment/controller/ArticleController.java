package com.loblaws.assessment.controller;

import com.loblaws.assessment.service.ArticleService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ArticleController {

    private final ArticleService articleService;

    public ArticleController(ArticleService articleService) {
        this.articleService = articleService;
    }

    @GetMapping("/authorHistory")
    public String[] getAuthorHistoryResponse(@RequestParam String author,
                                              @RequestParam(defaultValue = "1") int page) {
        return articleService.getArticles(author, page);
    }
}
