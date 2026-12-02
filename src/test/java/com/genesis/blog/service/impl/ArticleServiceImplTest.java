package com.genesis.blog.service.impl;

import com.genesis.blog.mappers.ArticleMapper;
import com.genesis.blog.model.Article;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnitRunner;

@RunWith(MockitoJUnitRunner.class)
public class ArticleServiceImplTest {

    @Mock
    private ArticleMapper articleMapper;

    @InjectMocks
    private ArticleServiceImpl articleService;

    @Test
    public void addShouldReturnGeneratedIdRatherThanAffectedRows() {
        Article article = new Article();
        Mockito.when(articleMapper.insertArticle(Mockito.any(Article.class))).thenAnswer(invocation -> {
            Article inserted = invocation.getArgument(0);
            inserted.setId(42L);
            // MyBatis INSERT 的返回值是影响行数，主键由 useGeneratedKeys 回填到实体
            return 1L;
        });

        Long id = articleService.add(article);

        Assert.assertEquals(Long.valueOf(42L), id);
    }

    @Test
    public void editShouldReportWhetherAnyRowWasUpdated() {
        Mockito.when(articleMapper.updateArticle(Mockito.any(Article.class))).thenReturn(1);

        Assert.assertTrue(articleService.edit(new Article()));

        Mockito.when(articleMapper.updateArticle(Mockito.any(Article.class))).thenReturn(0);
        Assert.assertFalse(articleService.edit(new Article()));
    }

    @Test
    public void delShouldReportWhetherAnyRowWasDeleted() {
        Mockito.when(articleMapper.delArticle(1L)).thenReturn(1);

        Assert.assertTrue(articleService.del(1L));

        Mockito.when(articleMapper.delArticle(2L)).thenReturn(0);
        Assert.assertFalse(articleService.del(2L));
    }

    @Test
    public void addReviewShouldReportWhetherArticleExists() {
        Mockito.when(articleMapper.updateArticleReview(1L)).thenReturn(1);

        Assert.assertTrue(articleService.addReview(1L));

        Mockito.when(articleMapper.updateArticleReview(2L)).thenReturn(0);
        Assert.assertFalse(articleService.addReview(2L));
    }
}