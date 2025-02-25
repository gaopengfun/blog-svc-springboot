package com.genesis.blog.service.mappers;

import com.genesis.blog.service.model.Article;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * @author penggao4
 */
@Repository
public interface ArticleMapper {

    List<Article> getArticle(String status);

    Article getArticleById(Long id);

    Long insertArticle(Article article);

    void updateArticle(Article article);

    void updateArticleReview(Long id);

    void delArticle(Long id);

}
