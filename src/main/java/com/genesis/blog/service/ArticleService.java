package com.genesis.blog.service;

import com.genesis.blog.service.model.Article;

import java.util.List;

public interface ArticleService {

    List<Article> get(String status);

    Article getById(Long id);

    Long add(Article article);

    void edit(Article article);

    void addReview(Long id);

    void del(Long id);

}
