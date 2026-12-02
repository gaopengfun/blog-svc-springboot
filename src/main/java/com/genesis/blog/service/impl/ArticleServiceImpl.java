package com.genesis.blog.service.impl;

import com.genesis.blog.service.ArticleService;
import com.genesis.blog.mappers.ArticleMapper;
import com.genesis.blog.model.Article;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;

@Service("articleService")
public class ArticleServiceImpl implements ArticleService {

    @Resource
    ArticleMapper articleMapper;

    @Override
    public List<Article> get(String status) {
        return articleMapper.getArticle(status);
    }

    @Override
    public List<Article> getSimple(String status) {
        return articleMapper.getArticleSimple(status);
    }

    @Override
    public Article getById(Long id) {
        return articleMapper.getArticleById(id);
    }

    @Override
    public Long add(Article article) {
        if (article.getUpdateTime() == null) {
            article.setUpdateTime(new Date());
        }
        articleMapper.insertArticle(article);
        // INSERT 的返回值是影响行数，自增主键由 useGeneratedKeys 回填到 article.id
        return article.getId();
    }

    @Override
    public boolean edit(Article article) {
        if (article.getUpdateTime() == null) {
            article.setUpdateTime(new Date());
        }
        return articleMapper.updateArticle(article) > 0;
    }

    @Override
    public boolean del(Long id) {
        return articleMapper.delArticle(id) > 0;
    }

    @Override
    public boolean addReview(Long id) {
        return articleMapper.updateArticleReview(id) > 0;
    }

}
