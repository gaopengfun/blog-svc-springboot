package com.genesis.blog.webapp.controller;

import com.genesis.blog.webapp.auth.TokenAuthenticator;
import com.genesis.blog.webapp.dtos.TranslateBatchRequest;
import com.genesis.blog.webapp.dtos.TranslateItemResult;
import com.genesis.blog.webapp.dtos.TranslateResponse;
import com.genesis.blog.webapp.dtos.TranslateWordRequest;
import com.genesis.blog.webapp.service.TencentTranslateService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

@RequestMapping("/translate")
@RestController
public class TranslateController {

    private static final int MAX_BATCH_SIZE = 200;
    private static final int SERVICE_BATCH_LIMIT = 100;
    private static final int MAX_WORD_LENGTH = 200;

    private final TencentTranslateService tencentTranslateService;

    private final TokenAuthenticator tokenAuthenticator;

    public TranslateController(TencentTranslateService tencentTranslateService, TokenAuthenticator tokenAuthenticator) {
        this.tencentTranslateService = tencentTranslateService;
        this.tokenAuthenticator = tokenAuthenticator;
    }

    @RequestMapping(value = "/word", method = RequestMethod.POST)
    public TranslateResponse<TranslateItemResult> translateWord(
            @RequestHeader(value = TokenAuthenticator.HEADER, required = false) String token,
            @RequestBody(required = false) TranslateWordRequest request) {
        tokenAuthenticator.check(token);

        if (request == null || StringUtils.isBlank(request.getWord())) {
            throw new IllegalArgumentException("invalid request");
        }
        String word = request.getWord().trim();
        if (word.length() > MAX_WORD_LENGTH) {
            throw new IllegalArgumentException("word too long");
        }

        return TranslateResponse.ok(tencentTranslateService.translateWord(word));
    }

    @RequestMapping(value = "/batch", method = RequestMethod.POST)
    public TranslateResponse<List<TranslateItemResult>> translateBatch(
            @RequestHeader(value = TokenAuthenticator.HEADER, required = false) String token,
            @RequestBody(required = false) TranslateBatchRequest request) {
        tokenAuthenticator.check(token);

        if (request == null || request.getWords() == null || request.getWords().isEmpty()) {
            throw new IllegalArgumentException("invalid request");
        }
        List<String> words = request.getWords();
        if (words.size() > MAX_BATCH_SIZE) {
            throw new IllegalArgumentException("batch size exceeded");
        }
        for (int i = 0; i < words.size(); i++) {
            String word = words.get(i);
            // null 与空白元素都按非法请求拒绝；必须在 trim() 之前判空，否则 NPE 会被兜底成 500
            if (StringUtils.isBlank(word)) {
                throw new IllegalArgumentException("invalid request");
            }
            if (word.trim().length() > MAX_WORD_LENGTH) {
                words.set(i, "");
            }
        }

        // 单次提交允许至 MAX_BATCH_SIZE，但下游 service 单次只接受 SERVICE_BATCH_LIMIT 条，超出时按片调用并按原序拼接
        if (words.size() <= SERVICE_BATCH_LIMIT) {
            return TranslateResponse.ok(tencentTranslateService.translateBatch(words));
        }
        List<TranslateItemResult> results = new ArrayList<TranslateItemResult>(words.size());
        for (int start = 0; start < words.size(); start += SERVICE_BATCH_LIMIT) {
            int end = Math.min(start + SERVICE_BATCH_LIMIT, words.size());
            results.addAll(tencentTranslateService.translateBatch(new ArrayList<String>(words.subList(start, end))));
        }
        return TranslateResponse.ok(results);
    }
}
