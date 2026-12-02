package com.genesis.blog.webapp.service.impl;

import com.genesis.blog.webapp.config.TranslateConfig;
import com.genesis.blog.webapp.dtos.TranslateItemResult;
import com.tencentcloudapi.common.exception.TencentCloudSDKException;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.Mockito;

import java.util.Arrays;
import java.util.List;

public class TencentTranslateServiceImplTest {

    private TencentTranslateServiceImpl newService() {
        return Mockito.spy(new TencentTranslateServiceImpl(new TranslateConfig()));
    }

    @Test
    public void shouldTranslateWordSuccessfully() throws Exception {
        TencentTranslateServiceImpl service = newService();
        Mockito.doReturn("你好").when(service).doTranslate("hello");

        TranslateItemResult result = service.translateWord("hello");

        Assert.assertTrue(result.isSuccess());
        Assert.assertEquals("hello", result.getWord());
        Assert.assertEquals("你好", result.getTranslatedText());
        Assert.assertNull(result.getMessage());
    }

    @Test
    public void shouldReturnSanitizedFailureMessageWhenTranslateWordFails() throws Exception {
        TencentTranslateServiceImpl service = newService();
        Mockito.doThrow(new RuntimeException("secret upstream detail")).when(service).doTranslate("broken");

        TranslateItemResult result = service.translateWord("broken");

        Assert.assertFalse(result.isSuccess());
        Assert.assertEquals("broken", result.getWord());
        Assert.assertEquals("translate failed", result.getMessage());
    }

    @Test
    public void shouldReturnItemFailureWhenBatchContainsError() throws Exception {
        TencentTranslateServiceImpl service = newService();
        // 非 SDK 异常（测试/编程错误）保留逐条降级行为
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
    public void shouldNotFallbackToPerItemWhenBatchFailsWithAuthFailure() throws Exception {
        TencentTranslateServiceImpl service = newService();
        Mockito.doThrow(new TencentCloudSDKException("bad secret", "req-1", "AuthFailure.SignatureFailure"))
                .when(service).doTranslateBatch(Mockito.anyList());
        Mockito.doThrow(new RuntimeException("per-item call must not happen"))
                .when(service).doTranslate(Mockito.anyString());

        List<TranslateItemResult> results = service.translateBatch(Arrays.asList("hello", "world"));

        Assert.assertEquals(2, results.size());
        Assert.assertFalse(results.get(0).isSuccess());
        Assert.assertFalse(results.get(1).isSuccess());
        Assert.assertEquals("hello", results.get(0).getWord());
        Assert.assertEquals("translate failed", results.get(0).getMessage());
        Mockito.verify(service, Mockito.never()).doTranslate(Mockito.anyString());
    }

    @Test
    public void shouldNotFallbackToPerItemWhenBatchFailsWithoutErrorCode() throws Exception {
        TencentTranslateServiceImpl service = newService();
        Mockito.doThrow(new TencentCloudSDKException("network unavailable"))
                .when(service).doTranslateBatch(Mockito.anyList());
        Mockito.doThrow(new RuntimeException("per-item call must not happen"))
                .when(service).doTranslate(Mockito.anyString());

        List<TranslateItemResult> results = service.translateBatch(Arrays.asList("hello", "world"));

        Assert.assertFalse(results.get(0).isSuccess());
        Assert.assertFalse(results.get(1).isSuccess());
        Mockito.verify(service, Mockito.never()).doTranslate(Mockito.anyString());
    }

    @Test
    public void shouldStillFallbackToPerItemWhenBatchFailsWithInvalidParameter() throws Exception {
        TencentTranslateServiceImpl service = newService();
        Mockito.doThrow(new TencentCloudSDKException("bad item", "req-2", "InvalidParameter"))
                .when(service).doTranslateBatch(Mockito.anyList());
        Mockito.doReturn("你好").when(service).doTranslate("hello");
        Mockito.doThrow(new RuntimeException("still broken")).when(service).doTranslate("broken");

        List<TranslateItemResult> results = service.translateBatch(Arrays.asList("hello", "broken"));

        Assert.assertTrue(results.get(0).isSuccess());
        Assert.assertEquals("你好", results.get(0).getTranslatedText());
        Assert.assertFalse(results.get(1).isSuccess());
    }

    @Test
    public void shouldReturnBatchResultsWhenBatchSucceeds() throws Exception {
        TencentTranslateServiceImpl service = newService();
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