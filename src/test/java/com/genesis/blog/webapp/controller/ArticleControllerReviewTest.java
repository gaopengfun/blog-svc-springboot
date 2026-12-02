package com.genesis.blog.webapp.controller;

import com.genesis.blog.service.ArticleService;
import com.genesis.blog.webapp.auth.TokenAuthenticator;
import com.genesis.blog.webapp.config.TranslateConfig;
import com.genesis.blog.webapp.exception.GlobalExceptionHandler;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@RunWith(MockitoJUnitRunner.class)
public class ArticleControllerReviewTest {

    private ArticleService articleService;
    private MockMvc mockMvc;

    @Before
    public void setUp() {
        TranslateConfig config = new TranslateConfig();
        config.setToken("expected-token");
        articleService = Mockito.mock(ArticleService.class);
        Mockito.when(articleService.addReview(Mockito.anyLong())).thenReturn(true);
        ArticleController controller = new ArticleController();
        ReflectionTestUtils.setField(controller, "articleService", articleService);
        ReflectionTestUtils.setField(controller, "tokenAuthenticator", new TokenAuthenticator(config));
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    public void shouldRejectGetToPreventPassiveViewCountInflation() throws Exception {
        // GET 不鉴权且可被 <img> 被动触发，必须只允许前端实际使用的 POST
        mockMvc.perform(get("/article/review").param("id", "1"))
                .andExpect(status().isMethodNotAllowed());

        Mockito.verifyNoInteractions(articleService);
    }

    @Test
    public void shouldIncrementReviewsOnPost() throws Exception {
        mockMvc.perform(post("/article/review").param("id", "1"))
                .andExpect(status().isOk())
                .andExpect(content().string("true"));

        Mockito.verify(articleService).addReview(1L);
    }

    @Test
    public void shouldReturnNotFoundWhenArticleDoesNotExist() throws Exception {
        Mockito.when(articleService.addReview(999L)).thenReturn(false);

        mockMvc.perform(post("/article/review").param("id", "999"))
                .andExpect(status().isNotFound());
    }
}