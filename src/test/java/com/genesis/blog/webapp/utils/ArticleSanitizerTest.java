package com.genesis.blog.webapp.utils;

import com.genesis.blog.model.Article;
import org.junit.Assert;
import org.junit.Test;

public class ArticleSanitizerTest {

    @Test
    public void shouldStripScriptTagFromTitle() {
        String cleaned = ArticleSanitizer.sanitizePlainText("hello<script>alert(1)</script>");
        Assert.assertFalse(cleaned.toLowerCase().contains("<script"));
        Assert.assertFalse(cleaned.toLowerCase().contains("alert(1)"));
        Assert.assertTrue(cleaned.contains("hello"));
    }

    @Test
    public void shouldStripImgOnerrorFromContent() {
        String cleaned = ArticleSanitizer.sanitizeContent("<p>hi</p><img src=x onerror=alert(1)>");
        Assert.assertFalse(cleaned.toLowerCase().contains("onerror"));
        Assert.assertTrue(cleaned.contains("<p>hi</p>"));
    }

    @Test
    public void shouldKeepBenignFormattingInContent() {
        String cleaned = ArticleSanitizer.sanitizeContent("<p>hello <strong>world</strong></p>");
        Assert.assertTrue(cleaned.contains("<strong>world</strong>"));
    }

    @Test
    public void shouldStripJavascriptHrefFromContent() {
        String cleaned = ArticleSanitizer.sanitizeContent("<a href=\"javascript:alert(1)\">x</a>");
        Assert.assertFalse(cleaned.toLowerCase().contains("javascript:"));
    }

    @Test
    public void shouldHandleNullArticle() {
        ArticleSanitizer.sanitize(null);
    }

    @Test
    public void shouldSanitizeAllArticleFields() {
        Article article = new Article();
        article.setTitle("<b>t</b><script>x</script>");
        article.setSummary("<i>s</i>");
        article.setContent("<p>c</p><script>y</script>");
        article.setTag("<u>tag</u>");
        article.setModule("<em>m</em>");

        ArticleSanitizer.sanitize(article);

        Assert.assertFalse(article.getTitle().toLowerCase().contains("<script"));
        Assert.assertFalse(article.getTitle().contains("<b>"));
        Assert.assertFalse(article.getSummary().contains("<i>"));
        Assert.assertFalse(article.getContent().toLowerCase().contains("<script"));
        Assert.assertTrue(article.getContent().contains("<p>c</p>"));
        Assert.assertFalse(article.getTag().contains("<u>"));
        Assert.assertFalse(article.getModule().contains("<em>"));
    }

    @Test
    public void shouldReturnInputAsIsWhenBlank() {
        Assert.assertNull(ArticleSanitizer.sanitizePlainText(null));
        Assert.assertEquals("", ArticleSanitizer.sanitizePlainText(""));
        Assert.assertNull(ArticleSanitizer.sanitizeContent(null));
    }
}
