package com.genesis.blog.webapp.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.test.context.junit4.SpringRunner;

import java.util.Date;

/**
 * 前端依赖后端把 java.util.Date 序列化成 ISO 字符串（如 2026-03-04T09:18:51.000+00:00），
 * 而不是 epoch 时间戳；升级 Spring Boot / Jackson 时用这个测试守住契约。
 */
@RunWith(SpringRunner.class)
@JsonTest
public class JacksonDateSerializationTest {

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    public void dateShouldSerializeAsIsoString() throws Exception {
        String json = objectMapper.writeValueAsString(new Date(0L));

        Assert.assertTrue("expected ISO-8601 string, got " + json, json.startsWith("\"1970-01-01T"));
        Assert.assertTrue("expected ISO-8601 string, got " + json, json.endsWith("\""));
    }
}