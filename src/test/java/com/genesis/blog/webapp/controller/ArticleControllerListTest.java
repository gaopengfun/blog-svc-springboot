package com.genesis.blog.webapp.controller;

import com.genesis.blog.service.ArticleService;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.test.util.ReflectionTestUtils;

@RunWith(MockitoJUnitRunner.class)
public class ArticleControllerListTest {

    @Mock
    private ArticleService articleService;

    private ArticleController controller;

    @Before
    public void setUp() {
        controller = new ArticleController();
        ReflectionTestUtils.setField(controller, "articleService", articleService);
    }

    @Test
    public void getSimpleWithoutStatusShouldOnlyQueryNormalArticles() {
        controller.getSimple(null);

        Mockito.verify(articleService).getSimple("1");
    }

    @Test
    public void getSimpleWithBlankStatusShouldOnlyQueryNormalArticles() {
        controller.getSimple("  ");

        Mockito.verify(articleService).getSimple("1");
    }

    @Test
    public void getWithoutStatusShouldOnlyQueryNormalArticles() {
        controller.get("");

        Mockito.verify(articleService).get("1");
    }

    @Test
    public void explicitStatusShouldStillBeForwarded() {
        controller.getSimple("3");

        Mockito.verify(articleService).getSimple("3");
    }
}