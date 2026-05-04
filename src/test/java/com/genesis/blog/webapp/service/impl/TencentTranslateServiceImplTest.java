package com.genesis.blog.webapp.service.impl;

import com.genesis.blog.webapp.config.TranslateConfig;
import com.genesis.blog.webapp.dtos.TranslateItemResult;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnitRunner;

import java.util.Arrays;
import java.util.List;

@RunWith(MockitoJUnitRunner.class)
public class TencentTranslateServiceImplTest {

    @Test
    public void shouldTranslateWordSuccessfully() throws Exception {
        TranslateConfig config = new TranslateConfig();
        TencentTranslateServiceImpl service = Mockito.spy(new TencentTranslateServiceImpl(config));
        Mockito.doReturn("你好").when(service).doTranslate("hello");

        TranslateItemResult result = service.translateWord("hello");

        Assert.assertTrue(result.isSuccess());
        Assert.assertEquals("hello", result.getWord());
        Assert.assertEquals("你好", result.getTranslatedText());
        Assert.assertNull(result.getMessage());
    }

    @Test
    public void shouldReturnSanitizedFailureMessageWhenTranslateWordFails() throws Exception {
        TranslateConfig config = new TranslateConfig();
        TencentTranslateServiceImpl service = Mockito.spy(new TencentTranslateServiceImpl(config));
        Mockito.doThrow(new RuntimeException("secret upstream detail")).when(service).doTranslate("broken");

        TranslateItemResult result = service.translateWord("broken");

        Assert.assertFalse(result.isSuccess());
        Assert.assertEquals("broken", result.getWord());
        Assert.assertEquals("translate failed", result.getMessage());
    }

    @Test
    public void shouldReturnItemFailureWhenBatchContainsError() throws Exception {
        TranslateConfig config = new TranslateConfig();
        TencentTranslateServiceImpl service = Mockito.spy(new TencentTranslateServiceImpl(config));
        Mockito.doReturn("你好").when(service).doTranslate("hello");
        Mockito.doThrow(new RuntimeException("secret upstream detail")).when(service).doTranslate("broken");

        List<TranslateItemResult> results = service.translateBatch(Arrays.asList("hello", "broken"));

        Assert.assertEquals(2, results.size());
        Assert.assertTrue(results.get(0).isSuccess());
        Assert.assertEquals("你好", results.get(0).getTranslatedText());

        Assert.assertFalse(results.get(1).isSuccess());
        Assert.assertEquals("broken", results.get(1).getWord());
        Assert.assertEquals("translate failed", results.get(1).getMessage());
    }
}
