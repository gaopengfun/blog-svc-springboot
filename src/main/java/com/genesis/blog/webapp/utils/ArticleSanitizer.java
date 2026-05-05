package com.genesis.blog.webapp.utils;

import com.genesis.blog.model.Article;
import org.apache.commons.lang3.StringUtils;
import org.jsoup.Jsoup;
import org.jsoup.safety.Whitelist;

/**
 * 文章字段 XSS 净化工具，避免 content/title/summary 写入数据库后产生存储型 XSS。
 *
 * @author penggao4
 */
public final class ArticleSanitizer {

    private ArticleSanitizer() {
    }

    public static String sanitizePlainText(String value) {
        if (StringUtils.isBlank(value)) {
            return value;
        }
        return Jsoup.clean(value, Whitelist.none());
    }

    public static String sanitizeContent(String value) {
        if (StringUtils.isBlank(value)) {
            return value;
        }
        return Jsoup.clean(value, Whitelist.relaxed());
    }

    public static void sanitize(Article article) {
        if (article == null) {
            return;
        }
        article.setTitle(sanitizePlainText(article.getTitle()));
        article.setSummary(sanitizePlainText(article.getSummary()));
        article.setTag(sanitizePlainText(article.getTag()));
        article.setModule(sanitizePlainText(article.getModule()));
        article.setContent(sanitizeContent(article.getContent()));
    }
}
