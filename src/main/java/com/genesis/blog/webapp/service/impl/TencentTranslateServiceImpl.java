package com.genesis.blog.webapp.service.impl;

import com.genesis.blog.webapp.config.TranslateConfig;
import com.genesis.blog.webapp.dtos.TranslateItemResult;
import com.genesis.blog.webapp.service.TencentTranslateService;
import com.tencentcloudapi.common.Credential;
import com.tencentcloudapi.common.exception.TencentCloudSDKException;
import com.tencentcloudapi.common.profile.ClientProfile;
import com.tencentcloudapi.common.profile.HttpProfile;
import com.tencentcloudapi.tmt.v20180321.TmtClient;
import com.tencentcloudapi.tmt.v20180321.models.TextTranslateBatchRequest;
import com.tencentcloudapi.tmt.v20180321.models.TextTranslateBatchResponse;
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

    /** translateBatch 单次允许的最大条数；与 TextTranslateBatch 单次请求条数上限保持一致。 */
    static final int MAX_BATCH_ITEMS = 100;

    /** TextTranslateBatch 单次请求总字符上限（腾讯云官方为 6000，预留 1000 字符余量）。 */
    private static final int MAX_BATCH_CHARS = 5000;

    private final TranslateConfig translateConfig;

    private volatile TmtClient cachedClient;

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
        if (words == null || words.isEmpty()) {
            return Collections.emptyList();
        }
        if (words.size() > MAX_BATCH_ITEMS) {
            throw new IllegalArgumentException("batch size exceeded");
        }
        List<TranslateItemResult> results = new ArrayList<TranslateItemResult>(words.size());
        for (String w : words) {
            TranslateItemResult r = new TranslateItemResult();
            r.setWord(w);
            results.add(r);
        }
        // 空白项直接标记失败，不进入批量请求；非空白项的原始下标收集到 indexes
        List<Integer> indexes = new ArrayList<Integer>(words.size());
        for (int i = 0; i < words.size(); i++) {
            if (StringUtils.isBlank(words.get(i))) {
                TranslateItemResult r = results.get(i);
                r.setSuccess(false);
                r.setMessage(TRANSLATE_FAILED_MESSAGE);
            } else {
                indexes.add(i);
            }
        }
        // 按 MAX_BATCH_ITEMS / MAX_BATCH_CHARS 双重上限做切片，每片一次 TextTranslateBatch 调用
        int sliceStart = 0;
        while (sliceStart < indexes.size()) {
            int sliceEnd = sliceStart;
            int chars = 0;
            while (sliceEnd < indexes.size()
                    && (sliceEnd - sliceStart) < MAX_BATCH_ITEMS) {
                int len = words.get(indexes.get(sliceEnd)).length();
                // 至少容纳一条，避免单条超长字符串永远无法被切出
                if (sliceEnd > sliceStart && chars + len > MAX_BATCH_CHARS) {
                    break;
                }
                chars += len;
                sliceEnd++;
            }
            translateSliceWithFallback(words, indexes, sliceStart, sliceEnd, results);
            sliceStart = sliceEnd;
        }
        return results;
    }

    private void translateSliceWithFallback(List<String> words, List<Integer> indexes,
                                            int sliceStart, int sliceEnd,
                                            List<TranslateItemResult> results) {
        List<String> slice = new ArrayList<String>(sliceEnd - sliceStart);
        for (int k = sliceStart; k < sliceEnd; k++) {
            slice.add(words.get(indexes.get(k)));
        }
        try {
            String[] translated = doTranslateBatch(slice);
            if (translated == null || translated.length != slice.size()) {
                throw new IllegalStateException("unexpected batch response size");
            }
            for (int k = sliceStart; k < sliceEnd; k++) {
                TranslateItemResult r = results.get(indexes.get(k));
                r.setTranslatedText(translated[k - sliceStart]);
                r.setSuccess(true);
            }
        } catch (Exception e) {
            // 整片失败时降级为逐条 TextTranslate，避免单个脏数据连累整片
            logger.warn("batch translate slice failed, fallback to per-item, size={}", sliceEnd - sliceStart, e);
            for (int k = sliceStart; k < sliceEnd; k++) {
                int origIdx = indexes.get(k);
                results.set(origIdx, translateWord(words.get(origIdx)));
            }
        }
    }

    protected String doTranslate(String word) throws TencentCloudSDKException {
        if (StringUtils.isBlank(word)) {
            throw new IllegalArgumentException("word must not be blank");
        }

        TextTranslateRequest req = new TextTranslateRequest();
        req.setSourceText(word);
        req.setSource("en");
        req.setTarget("zh");
        req.setProjectId(0L);

        TextTranslateResponse resp = tmtClient().TextTranslate(req);
        return resp.getTargetText();
    }

    protected String[] doTranslateBatch(List<String> words) throws TencentCloudSDKException {
        TextTranslateBatchRequest req = new TextTranslateBatchRequest();
        req.setSource("en");
        req.setTarget("zh");
        req.setProjectId(0L);
        req.setSourceTextList(words.toArray(new String[0]));

        TextTranslateBatchResponse resp = tmtClient().TextTranslateBatch(req);
        return resp.getTargetTextList();
    }

    /**
     * 懒加载 TmtClient 单例：构造客户端会复用 HTTP 连接，避免每次请求重复初始化与 SSL 握手。
     */
    private TmtClient tmtClient() {
        TmtClient c = cachedClient;
        if (c == null) {
            synchronized (this) {
                c = cachedClient;
                if (c == null) {
                    TranslateConfig.Tencent tencent = translateConfig.getTencent();
                    Credential cred = new Credential(tencent.getSecretId(), tencent.getSecretKey());
                    HttpProfile httpProfile = new HttpProfile();
                    if (StringUtils.isNotBlank(tencent.getEndpoint())) {
                        httpProfile.setEndpoint(tencent.getEndpoint());
                    }
                    ClientProfile clientProfile = new ClientProfile();
                    clientProfile.setHttpProfile(httpProfile);
                    c = new TmtClient(cred, tencent.getRegion(), clientProfile);
                    cachedClient = c;
                }
            }
        }
        return c;
    }

}
