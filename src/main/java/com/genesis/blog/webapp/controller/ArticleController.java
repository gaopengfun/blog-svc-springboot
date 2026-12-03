package com.genesis.blog.webapp.controller;

import com.genesis.blog.service.ArticleService;
import com.genesis.blog.model.Article;
import com.genesis.blog.webapp.auth.TokenAuthenticator;
import com.genesis.blog.webapp.consts.AuthorConst;
import com.genesis.blog.webapp.enums.StatusEnum;
import com.genesis.blog.webapp.exception.NotFoundException;
import com.genesis.blog.webapp.utils.ArticleSanitizer;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;

/**
 * 博文 controller
 *
 * @author penggao4
 */
@RequestMapping("/article")
@RestController
public class ArticleController {

    @Resource
    ArticleService articleService;

    @Resource
    TokenAuthenticator tokenAuthenticator;

    /**
     * 获取文章列表（不含正文）
     */
    @RequestMapping(value = "/getSimple", method = RequestMethod.GET)
    public List<Article> getSimple(String status,
                                   @RequestHeader(value = TokenAuthenticator.HEADER, required = false) String token) {
        return articleService.getSimple(normalizePublicStatus(status, token));
    }

    /**
     * 获取文章列表
     */
    @RequestMapping(value = "/get", method = RequestMethod.GET)
    public List<Article> get(String status,
                             @RequestHeader(value = TokenAuthenticator.HEADER, required = false) String token) {
        return articleService.get(normalizePublicStatus(status, token));
    }

    /**
     * 不带 status 的公开列表默认只看正常文章，避免把已删除/其他状态一并返回。
     * 显式查询非正常状态时要求 X-Token：保留管理端/外部调用的兼容性，但不允许匿名读取。
     */
    private String normalizePublicStatus(String status, String token) {
        String normalized = StringUtils.isBlank(status) ? StatusEnum.NORMAL.getValue() : status;
        if (!StatusEnum.NORMAL.getValue().equals(normalized)) {
            tokenAuthenticator.check(token);
        }
        return normalized;
    }

    /** 空 status 视为正常；只有 NORMAL 可以匿名读取 */
    private static boolean isPublicStatus(String status) {
        return StringUtils.isBlank(status) || StatusEnum.NORMAL.getValue().equals(status);
    }

    /**
     * 按 ID 获取文章。非正常状态的文章同样要求 X-Token，避免通过枚举 id 读到未公开内容。
     */
    @RequestMapping(value = "/getById", method = RequestMethod.GET)
    public Article getById(Long id,
                           @RequestHeader(value = TokenAuthenticator.HEADER, required = false) String token) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("invalid id");
        }
        Article article = articleService.getById(id);
        if (article == null) {
            throw new NotFoundException("article not found");
        }
        if (!isPublicStatus(article.getStatus())) {
            tokenAuthenticator.check(token);
        }
        return article;
    }

    /**
     * 阅读量 +1（公开接口，不鉴权）
     */
    @RequestMapping(value = "/review", method = RequestMethod.POST)
    public boolean review(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("invalid id");
        }
        if (!articleService.addReview(id)) {
            throw new NotFoundException("article not found");
        }
        return true;
    }

    /*
      ================================== 此为分割线 ==================================
      下方接口 需要 鉴权
      ================================== 此为分割线 ==================================
     */

    /**
     * 新增文章
     */
    @RequestMapping(value = "/add", method = RequestMethod.POST)
    public boolean add(@RequestHeader(value = TokenAuthenticator.HEADER, required = false) String token,
                       Article article) {
        tokenAuthenticator.check(token);
        if (article == null) {
            throw new IllegalArgumentException("article must not be null");
        }
        ArticleSanitizer.sanitize(article);
        article.setReviews(0);
        // createTime 与 updateTime 必须同源（都由 Java 写入）：DB 默认值与 Java 写入
        // 走的是不同的时区假定，混用会出现两者相差整时区偏移的问题
        Date now = new Date();
        article.setCreateTime(now);
        article.setUpdateTime(now);
        article.setAuthor(AuthorConst.NAME);
        article.setStatus(StatusEnum.NORMAL.getValue());
        articleService.add(article);
        return true;
    }

    /**
     * 编辑文章
     */
    @RequestMapping(value = "/edit", method = RequestMethod.POST)
    public boolean edit(@RequestHeader(value = TokenAuthenticator.HEADER, required = false) String token,
                        Article article) {
        tokenAuthenticator.check(token);
        if (article == null || article.getId() == null || article.getId() <= 0) {
            throw new IllegalArgumentException("invalid article");
        }
        ArticleSanitizer.sanitize(article);
        // 阻止编辑接口越权改写关键字段：author/createTime 不可改，reviews 通过 /review 接口累加
        article.setAuthor(null);
        article.setCreateTime(null);
        article.setReviews(null);
        // 与 createTime 同源：不用 SQL 的 NOW()/ON UPDATE，避免 DB 与 Java 的时区假定不一致
        article.setUpdateTime(new Date());
        if (!articleService.edit(article)) {
            throw new NotFoundException("article not found");
        }
        return true;
    }

    /**
     * 删除文章
     */
    @RequestMapping(value = "/del", method = RequestMethod.POST)
    public boolean del(@RequestHeader(value = TokenAuthenticator.HEADER, required = false) String token,
                       Long id) {
        tokenAuthenticator.check(token);
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("invalid id");
        }
        if (!articleService.del(id)) {
            throw new NotFoundException("article not found");
        }
        return true;
    }
}
