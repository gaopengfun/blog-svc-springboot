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
        return articleMapper.insertArticle(article);
    }

    @Override
    public void edit(Article article) {
        if (article.getUpdateTime() == null) {
            article.setUpdateTime(new Date());
        }
        articleMapper.updateArticle(article);
    }

    @Override
    public void del(Long id) {
        articleMapper.delArticle(id);
    }

    @Override
    public void addReview(Long id) {
        articleMapper.updateArticleReview(id);
    }

}
