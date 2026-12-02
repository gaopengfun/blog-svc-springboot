package com.genesis.blog.webapp.exception;

/**
 * 资源不存在（例如按 id 编辑/删除一篇已被删除的文章）。
 */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}