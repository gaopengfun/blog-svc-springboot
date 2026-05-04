package com.genesis.blog.webapp.dtos;

import java.util.List;

public class TranslateBatchRequest {

    private List<String> words;

    public List<String> getWords() {
        return words;
    }

    public void setWords(List<String> words) {
        this.words = words;
    }
}
