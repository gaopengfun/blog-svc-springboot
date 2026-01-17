package com.genesis.blog.service;

import com.genesis.blog.model.Article;

import java.util.List;

public interface ArticleService {

    List<Article> get(String status);

    List<Article> getSimple(String status);

    Article getById(Long id);

    Long add(Article article);

    void edit(Article article);

    void addReview(Long id);

    void del(Long id);

}
