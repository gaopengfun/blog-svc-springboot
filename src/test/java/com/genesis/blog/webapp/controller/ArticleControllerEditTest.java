package com.genesis.blog.webapp.controller;

import com.genesis.blog.model.Article;
import com.genesis.blog.service.ArticleService;
import com.genesis.blog.webapp.auth.TokenAuthenticator;
import com.genesis.blog.webapp.config.TranslateConfig;
import com.genesis.blog.webapp.exception.GlobalExceptionHandler;
import com.genesis.blog.webapp.exception.UnauthorizedException;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Date;

import static org.junit.Assert.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@RunWith(MockitoJUnitRunner.class)
public class ArticleControllerEditTest {

    private static final String TOKEN = "expected-token";

    private ArticleService articleService;
    private ArticleController controller;
    private MockMvc mockMvc;

    @Before
    public void setUp() {
        TranslateConfig config = new TranslateConfig();
        config.setToken(TOKEN);
        TokenAuthenticator authenticator = new TokenAuthenticator(config);
        articleService = Mockito.mock(ArticleService.class);
        controller = new ArticleController();
        ReflectionTestUtils.setField(controller, "articleService", articleService);
        ReflectionTestUtils.setField(controller, "tokenAuthenticator", authenticator);
        // 正常路径默认有更新行；需要验证 0 行的用例会在方法内覆盖
        Mockito.when(articleService.edit(Mockito.any(Article.class))).thenReturn(true);
        Mockito.when(articleService.del(Mockito.anyLong())).thenReturn(true);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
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
        // updateTime 必须与 createTime 一样由 Java 写入，不能依赖 DB 默认值（两者时区假定不一致会差 14h）
        Assert.assertNotNull("updateTime must be stamped on edit", forwarded.getUpdateTime());
    }

    @Test
    public void addShouldStampCreateAndUpdateTimeTogether() {
        Article article = new Article();
        article.setTitle("t");

        controller.add(TOKEN, article);

        ArgumentCaptor<Article> captor = ArgumentCaptor.forClass(Article.class);
        Mockito.verify(articleService).add(captor.capture());
        Article forwarded = captor.getValue();
        Assert.assertNotNull(forwarded.getCreateTime());
        Assert.assertEquals(forwarded.getCreateTime(), forwarded.getUpdateTime());
    }

    @Test
    public void editShouldPreservePlainTextAndSanitizeRichContentBeforeForwarding() {
        Article article = new Article();
        article.setId(1L);
        article.setTitle("Java <T> 与字面量 <script>alert(1)</script>");
        article.setContent("<p>hi</p><img src=x onerror=alert(1)>");

        controller.edit(TOKEN, article);

        ArgumentCaptor<Article> captor = ArgumentCaptor.forClass(Article.class);
        Mockito.verify(articleService).edit(captor.capture());
        Article forwarded = captor.getValue();
        Assert.assertEquals("Java <T> 与字面量 <script>alert(1)</script>", forwarded.getTitle());
        Assert.assertFalse(forwarded.getContent().toLowerCase().contains("onerror"));
    }

    @Test
    public void editShouldReturnNotFoundWhenNoRowUpdated() throws Exception {
        Mockito.when(articleService.edit(Mockito.any(Article.class))).thenReturn(false);

        mockMvc.perform(post("/article/edit")
                .header(TokenAuthenticator.HEADER, TOKEN)
                .param("id", "999")
                .param("title", "x"))
                .andExpect(status().isNotFound());
    }

    @Test
    public void editShouldReturnBadRequestWhenIdIsNotPositive() throws Exception {
        mockMvc.perform(post("/article/edit")
                .header(TokenAuthenticator.HEADER, TOKEN)
                .param("id", "0")
                .param("title", "x"))
                .andExpect(status().isBadRequest());

        Mockito.verify(articleService, Mockito.never()).edit(Mockito.any(Article.class));
    }

    @Test
    public void delShouldReturnNotFoundWhenNoRowDeleted() throws Exception {
        Mockito.when(articleService.del(Mockito.anyLong())).thenReturn(false);

        mockMvc.perform(post("/article/del")
                .header(TokenAuthenticator.HEADER, TOKEN)
                .param("id", "999"))
                .andExpect(status().isNotFound());
    }

    @Test
    public void getByIdShouldReturnNotFoundWhenArticleMissing() throws Exception {
        Mockito.when(articleService.getById(1L)).thenReturn(null);

        mockMvc.perform(get("/article/getById").param("id", "1"))
                .andExpect(status().isNotFound());
    }

    @Test
    public void getByIdShouldReturnNormalArticleWithoutToken() {
        Article normal = new Article();
        normal.setId(1L);
        normal.setStatus("1");
        Mockito.when(articleService.getById(1L)).thenReturn(normal);

        Assert.assertSame(normal, controller.getById(1L, null));
    }

    @Test
    public void getByIdShouldRequireTokenForNonNormalArticle() {
        Article deleted = new Article();
        deleted.setId(1L);
        deleted.setStatus("2");
        Mockito.when(articleService.getById(1L)).thenReturn(deleted);

        assertThrows(UnauthorizedException.class, () -> controller.getById(1L, null));
    }

    @Test
    public void getByIdShouldReturnNonNormalArticleWithValidToken() {
        Article deleted = new Article();
        deleted.setId(1L);
        deleted.setStatus("2");
        Mockito.when(articleService.getById(1L)).thenReturn(deleted);

        Assert.assertSame(deleted, controller.getById(1L, TOKEN));
    }

    @Test
    public void delShouldRejectGetToAvoidPassiveDeletion() throws Exception {
        mockMvc.perform(get("/article/del")
                .header(TokenAuthenticator.HEADER, TOKEN)
                .param("id", "1"))
                .andExpect(status().isMethodNotAllowed());

        Mockito.verify(articleService, Mockito.never()).del(Mockito.anyLong());
    }
}
