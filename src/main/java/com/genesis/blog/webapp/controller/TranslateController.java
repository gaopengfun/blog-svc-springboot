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

import java.util.List;

@RequestMapping("/translate")
@RestController
public class TranslateController {

    private static final int MAX_BATCH_SIZE = 50;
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
        if (request.getWords().size() > MAX_BATCH_SIZE) {
            throw new IllegalArgumentException("batch size exceeded");
        }
        for (String word : request.getWords()) {
            if (StringUtils.isBlank(word)) {
                throw new IllegalArgumentException("invalid request");
            }
            if (word.trim().length() > MAX_WORD_LENGTH) {
                throw new IllegalArgumentException("word too long");
            }
        }

        return TranslateResponse.ok(tencentTranslateService.translateBatch(request.getWords()));
    }
}
