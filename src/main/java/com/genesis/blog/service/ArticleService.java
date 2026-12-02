package com.genesis.blog.service;

import com.genesis.blog.model.Article;

import java.util.List;

public interface ArticleService {

    List<Article> get(String status);

    List<Article> getSimple(String status);

    Article getById(Long id);

    Long add(Article article);

    /**
     * @return 是否真的更新了行；false 表示 id 不存在
     */
    boolean edit(Article article);

    /**
     * @return 文章是否存在并成功累加；false 表示 id 不存在
     */
    boolean addReview(Long id);

    /**
     * @return 是否真的删除了行；false 表示 id 不存在
     */
    boolean del(Long id);

}
