package com.genesis.blog.webapp.controller;

import com.genesis.blog.service.ArticleService;
import com.genesis.blog.model.Article;
import com.genesis.blog.webapp.consts.AuthorConst;
import com.genesis.blog.webapp.enums.StatusEnum;
import com.google.common.collect.Lists;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;

/**
 * 博文 controller
 * @author penggao4
 */
@RequestMapping("/article")
@RestController
public class ArticleController {

    /**
     * logger
     */
    private static final Logger logger = LoggerFactory.getLogger(ArticleController.class);

    @Resource
    ArticleService articleService;

    /**
     * 获取文章列表
     *  content 为 null
     *
     * @return List<Article>
     */
    @RequestMapping(value = "/getSimple", method = RequestMethod.GET)
    public List<Article> getSimple(String status) {
        List<Article> articles = Lists.newArrayList();
        try {
            articles = articleService.getSimple(status);
        } catch (Exception e) {
            logger.error(e.getMessage(), e);
        }
        return articles;
    }

    /**
     * 获取文章列表
     *
     * @return List<Article>
     */
    @RequestMapping(value = "/get", method = RequestMethod.GET)
    public List<Article> get(String status) {
        List<Article> articles = Lists.newArrayList();
        try {
            articles = articleService.get(status);
        } catch (Exception e) {
            logger.error(e.getMessage(), e);
        }
        return articles;
    }

    /**
     * 获取文章
     *
     * @return List<Article>
     */
    @RequestMapping(value = "/getById", method = RequestMethod.GET)
    public Article getById(Long id) {
        Article article = null;
        try {
            article = articleService.getById(id);
        } catch (Exception e) {
            logger.error(e.getMessage(), e);
        }
        return article;
    }

    /**
     * 新增
     * @param article article
     * @return boolean
     */
    @RequestMapping(value = "/add", method = RequestMethod.POST)
    public boolean add(Article article) {
        try {
            if (article != null) {
                article.setReviews(0);
                article.setCreateTime(new Date());
                article.setAuthor(AuthorConst.NAME);
                article.setStatus(StatusEnum.NORMAL.getValue());
                articleService.add(article);
                return true;
            }
        } catch (Exception e) {
            logger.error(e.getMessage(), e);
        }
        return false;
    }

    /**
     * 编辑修改
     * @param article article
     * @return boolean
     */
    @RequestMapping(value = "/edit", method = RequestMethod.POST)
    public boolean edit(Article article) {
        try {
        if (article != null && article.getId() != null) {
                articleService.edit(article);
                return true;
            }
        } catch (Exception e) {
            logger.error(e.getMessage(), e);
        }
        return false;
    }

    /**
     * 更新阅读数
     * @param id id
     * @return boolean
     */
    @RequestMapping(value = "/review")
    public boolean review(Long id) {
        try {
            if (id > 0) {
                articleService.addReview(id);
                return true;
            }
        } catch (Exception e) {
            logger.error(e.getMessage(), e);
        }
        return false;
    }

    /**
     * 删除文章
     * @param id id
     * @return boolean
     */
    @RequestMapping(value = "/del")
    public boolean del(Long id) {
        try {
            if (id > 0) {
                articleService.del(id);
                return true;
            }
        } catch (Exception e) {
            logger.error(e.getMessage(), e);
        }
        return false;
    }

}
