package com.genesis.blog.webapp.service;

import com.genesis.blog.webapp.dtos.TranslateItemResult;

import java.util.List;

public interface TencentTranslateService {

    TranslateItemResult translateWord(String word);

    List<TranslateItemResult> translateBatch(List<String> words);
}
