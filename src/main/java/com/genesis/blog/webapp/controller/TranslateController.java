package com.genesis.blog.webapp.controller;

import com.genesis.blog.webapp.config.TranslateConfig;
import com.genesis.blog.webapp.dtos.TranslateBatchRequest;
import com.genesis.blog.webapp.dtos.TranslateItemResult;
import com.genesis.blog.webapp.dtos.TranslateResponse;
import com.genesis.blog.webapp.dtos.TranslateWordRequest;
import com.genesis.blog.webapp.service.TencentTranslateService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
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

    private final TranslateConfig translateConfig;

    public TranslateController(TencentTranslateService tencentTranslateService, TranslateConfig translateConfig) {
        this.tencentTranslateService = tencentTranslateService;
        this.translateConfig = translateConfig;
    }

    @RequestMapping(value = "/word", method = RequestMethod.POST)
    public ResponseEntity<TranslateResponse<TranslateItemResult>> translateWord(
            @RequestHeader(value = "X-Internal-Token", required = false) String internalToken,
            @RequestBody(required = false) TranslateWordRequest request) {
        if (!isAuthorized(internalToken)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(TranslateResponse.fail("unauthorized"));
        }

        if (request == null || StringUtils.isBlank(request.getWord())) {
            return ResponseEntity.badRequest().body(TranslateResponse.fail("invalid request"));
        }
        String word = request.getWord().trim();
        if (word.length() > MAX_WORD_LENGTH) {
            return ResponseEntity.badRequest().body(TranslateResponse.fail("word too long"));
        }

        TranslateItemResult result = tencentTranslateService.translateWord(word);
        return ResponseEntity.ok(TranslateResponse.ok(result));
    }

    @RequestMapping(value = "/batch", method = RequestMethod.POST)
    public ResponseEntity<TranslateResponse<List<TranslateItemResult>>> translateBatch(
            @RequestHeader(value = "X-Internal-Token", required = false) String internalToken,
            @RequestBody(required = false) TranslateBatchRequest request) {
        if (!isAuthorized(internalToken)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(TranslateResponse.fail("unauthorized"));
        }

        if (request == null || request.getWords() == null || request.getWords().isEmpty()) {
            return ResponseEntity.badRequest().body(TranslateResponse.fail("invalid request"));
        }
        if (request.getWords().size() > MAX_BATCH_SIZE) {
            return ResponseEntity.badRequest().body(TranslateResponse.fail("batch size exceeded"));
        }
        for (String word : request.getWords()) {
            if (StringUtils.isBlank(word)) {
                return ResponseEntity.badRequest().body(TranslateResponse.fail("invalid request"));
            }
            if (word.trim().length() > MAX_WORD_LENGTH) {
                return ResponseEntity.badRequest().body(TranslateResponse.fail("word too long"));
            }
        }

        List<TranslateItemResult> results = tencentTranslateService.translateBatch(request.getWords());
        return ResponseEntity.ok(TranslateResponse.ok(results));
    }

    private boolean isAuthorized(String internalToken) {
        return StringUtils.isNotBlank(internalToken) && StringUtils.equals(internalToken, translateConfig.getInternalToken());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<TranslateResponse<Object>> handleParseException(HttpMessageNotReadableException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(TranslateResponse.fail("invalid request"));
    }
}
