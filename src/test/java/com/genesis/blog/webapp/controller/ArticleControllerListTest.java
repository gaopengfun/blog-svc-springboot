package com.genesis.blog.webapp.controller;

import com.genesis.blog.service.ArticleService;
import com.genesis.blog.webapp.auth.TokenAuthenticator;
import com.genesis.blog.webapp.config.TranslateConfig;
import com.genesis.blog.webapp.exception.UnauthorizedException;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.Assert.assertThrows;

@RunWith(MockitoJUnitRunner.class)
public class ArticleControllerListTest {

    private static final String TOKEN = "expected-token";

    @Mock
    private ArticleService articleService;

    private ArticleController controller;

    @Before
    public void setUp() {
        TranslateConfig config = new TranslateConfig();
        config.setToken(TOKEN);
        controller = new ArticleController();
        ReflectionTestUtils.setField(controller, "articleService", articleService);
        ReflectionTestUtils.setField(controller, "tokenAuthenticator", new TokenAuthenticator(config));
    }

    @Test
    public void getSimpleWithoutStatusShouldOnlyQueryNormalArticles() {
        controller.getSimple(null, null);

        Mockito.verify(articleService).getSimple("1");
    }

    @Test
    public void getSimpleWithBlankStatusShouldOnlyQueryNormalArticles() {
        controller.getSimple("  ", null);

        Mockito.verify(articleService).getSimple("1");
    }

    @Test
    public void getWithoutStatusShouldOnlyQueryNormalArticles() {
        controller.get("", null);

        Mockito.verify(articleService).get("1");
    }

    @Test
    public void normalStatusWithoutTokenShouldStillBePublic() {
        controller.getSimple("1", null);

        Mockito.verify(articleService).getSimple("1");
    }

    @Test
    public void nonNormalStatusWithoutTokenShouldBeRejected() {
        assertThrows(UnauthorizedException.class, () -> controller.getSimple("3", null));

        Mockito.verifyNoInteractions(articleService);
    }

    @Test
    public void nonNormalStatusWithValidTokenShouldBeForwarded() {
        controller.getSimple("3", TOKEN);

        Mockito.verify(articleService).getSimple("3");
    }
}