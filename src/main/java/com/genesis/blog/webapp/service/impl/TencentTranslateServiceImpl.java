package com.genesis.blog.webapp.service.impl;

import com.genesis.blog.webapp.config.TranslateConfig;
import com.genesis.blog.webapp.dtos.TranslateItemResult;
import com.genesis.blog.webapp.service.TencentTranslateService;
import com.tencentcloudapi.common.Credential;
import com.tencentcloudapi.common.exception.TencentCloudSDKException;
import com.tencentcloudapi.common.profile.ClientProfile;
import com.tencentcloudapi.common.profile.HttpProfile;
import com.tencentcloudapi.tmt.v20180321.TmtClient;
import com.tencentcloudapi.tmt.v20180321.models.TextTranslateRequest;
import com.tencentcloudapi.tmt.v20180321.models.TextTranslateResponse;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
public class TencentTranslateServiceImpl implements TencentTranslateService {

    private static final Logger logger = LoggerFactory.getLogger(TencentTranslateServiceImpl.class);

    private static final String TRANSLATE_FAILED_MESSAGE = "translate failed";

    private final TranslateConfig translateConfig;

    public TencentTranslateServiceImpl(TranslateConfig translateConfig) {
        this.translateConfig = translateConfig;
    }

    @Override
    public TranslateItemResult translateWord(String word) {
        TranslateItemResult result = new TranslateItemResult();
        result.setWord(word);
        try {
            result.setTranslatedText(doTranslate(word));
            result.setSuccess(true);
        } catch (Exception e) {
            logger.error("translate word failed, word={}", word, e);
            result.setSuccess(false);
            result.setMessage(TRANSLATE_FAILED_MESSAGE);
        }
        return result;
    }

    @Override
    public List<TranslateItemResult> translateBatch(List<String> words) {
        if (words == null) {
            return Collections.emptyList();
        }
        List<TranslateItemResult> results = new ArrayList<TranslateItemResult>();
        for (String word : words) {
            results.add(translateWord(word));
        }
        return results;
    }

    protected String doTranslate(String word) throws TencentCloudSDKException {
        if (StringUtils.isBlank(word)) {
            throw new IllegalArgumentException("word must not be blank");
        }

        Credential cred = new Credential(translateConfig.getTencent().getSecretId(), translateConfig.getTencent().getSecretKey());
        HttpProfile httpProfile = new HttpProfile();
        if (StringUtils.isNotBlank(translateConfig.getTencent().getEndpoint())) {
            httpProfile.setEndpoint(translateConfig.getTencent().getEndpoint());
        }
        ClientProfile clientProfile = new ClientProfile();
        clientProfile.setHttpProfile(httpProfile);

        TmtClient client = new TmtClient(cred, translateConfig.getTencent().getRegion(), clientProfile);

        TextTranslateRequest req = new TextTranslateRequest();
        req.setSourceText(word);
        req.setSource("en");
        req.setTarget("zh");
        req.setProjectId(0L);

        TextTranslateResponse resp = client.TextTranslate(req);
        return resp.getTargetText();
    }
}
