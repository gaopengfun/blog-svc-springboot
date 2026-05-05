package com.genesis.blog.webapp.controller;

import com.genesis.blog.model.Article;
import com.genesis.blog.service.ArticleService;
import com.genesis.blog.webapp.auth.TokenAuthenticator;
import com.genesis.blog.webapp.config.TranslateConfig;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.Date;

@RunWith(MockitoJUnitRunner.class)
public class ArticleControllerEditTest {

    private static final String TOKEN = "expected-token";

    private ArticleService articleService;
    private ArticleController controller;

    @Before
    public void setUp() {
        TranslateConfig config = new TranslateConfig();
        config.setToken(TOKEN);
        config.setAllowedOrigins(Arrays.asList("https://gaopeng.fun"));
        TokenAuthenticator authenticator = new TokenAuthenticator(config);
        articleService = Mockito.mock(ArticleService.class);
        controller = new ArticleController();
        ReflectionTestUtils.setField(controller, "articleService", articleService);
        ReflectionTestUtils.setField(controller, "tokenAuthenticator", authenticator);
    }

    @Test
    public void editShouldStripPrivilegedFields() {
        Article malicious = new Article();
        malicious.setId(1L);
        malicious.setTitle("ok");
        malicious.setAuthor("attacker");
        malicious.setCreateTime(new Date(0L));
        malicious.setReviews(99999);
        malicious.setStatus("1");

        boolean ok = controller.edit(TOKEN, malicious);

        Assert.assertTrue(ok);
        ArgumentCaptor<Article> captor = ArgumentCaptor.forClass(Article.class);
        Mockito.verify(articleService).edit(captor.capture());
        Article forwarded = captor.getValue();
        Assert.assertEquals(Long.valueOf(1L), forwarded.getId());
        Assert.assertEquals("ok", forwarded.getTitle());
        Assert.assertEquals("1", forwarded.getStatus());
        Assert.assertNull("author must not be editable via /edit", forwarded.getAuthor());
        Assert.assertNull("createTime must not be editable via /edit", forwarded.getCreateTime());
        Assert.assertNull("reviews must not be editable via /edit", forwarded.getReviews());
    }

    @Test
    public void editShouldSanitizeXssBeforeForwarding() {
        Article article = new Article();
        article.setId(1L);
        article.setTitle("<script>alert(1)</script>title");
        article.setContent("<p>hi</p><img src=x onerror=alert(1)>");

        controller.edit(TOKEN, article);

        ArgumentCaptor<Article> captor = ArgumentCaptor.forClass(Article.class);
        Mockito.verify(articleService).edit(captor.capture());
        Article forwarded = captor.getValue();
        Assert.assertFalse(forwarded.getTitle().toLowerCase().contains("<script"));
        Assert.assertFalse(forwarded.getContent().toLowerCase().contains("onerror"));
    }
}
