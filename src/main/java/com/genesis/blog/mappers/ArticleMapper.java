package com.genesis.blog.mappers;

import com.genesis.blog.model.Article;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * @author penggao4
 */
@Repository
public interface ArticleMapper {

    List<Article> getArticle(String status);

    List<Article> getArticleSimple(String status);

    Article getArticleById(Long id);

    Long insertArticle(Article article);

    int updateArticle(Article article);

    void updateArticleReview(Long id);

    int delArticle(Long id);

}
