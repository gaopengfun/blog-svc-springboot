package com.genesis.blog.webapp.service.impl;

import com.alibaba.fastjson.JSON;
import com.genesis.blog.webapp.config.TranslateConfig;
import com.genesis.blog.webapp.dtos.TranslateItemResult;
import com.genesis.blog.webapp.service.TencentTranslateService;
import com.google.common.collect.Lists;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mockito;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringRunner;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.List;

@RunWith(SpringRunner.class)
@SpringBootTest
public class TencentTranslateServiceImplTest {

    @Resource
    TencentTranslateService tencentTranslateService;

    @Test
    public void translateTest() throws Exception {
        List<String> wordList = Lists.newArrayList();
        wordList.add("aunt");
        wordList.add("daughter");
        wordList.add("granddaughter");
        wordList.add("grandson");
        wordList.add("grandparents");
        List<TranslateItemResult> resultList = tencentTranslateService.translateBatch(wordList);
        for (TranslateItemResult result : resultList) {
            System.out.println(JSON.toJSONString(result));
        }
    }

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
        // 批量整体失败，触发逐条降级
        Mockito.doThrow(new RuntimeException("batch upstream error")).when(service).doTranslateBatch(Mockito.anyList());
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

    @Test
    public void shouldReturnBatchResultsWhenBatchSucceeds() throws Exception {
        TranslateConfig config = new TranslateConfig();
        TencentTranslateServiceImpl service = Mockito.spy(new TencentTranslateServiceImpl(config));
        Mockito.doReturn(new String[] {"你好", "世界"})
                .when(service).doTranslateBatch(Arrays.asList("hello", "world"));

        List<TranslateItemResult> results = service.translateBatch(Arrays.asList("hello", "world"));

        Assert.assertEquals(2, results.size());
        Assert.assertTrue(results.get(0).isSuccess());
        Assert.assertEquals("hello", results.get(0).getWord());
        Assert.assertEquals("你好", results.get(0).getTranslatedText());
        Assert.assertTrue(results.get(1).isSuccess());
        Assert.assertEquals("world", results.get(1).getWord());
        Assert.assertEquals("世界", results.get(1).getTranslatedText());
        // 批量成功不应触发逐条调用
        Mockito.verify(service, Mockito.never()).doTranslate(Mockito.anyString());
    }
}
