package com.genesis.blog.webapp.dtos;

import java.io.Serializable;

public class FileUploadResult implements Serializable {

    private static final long serialVersionUID = 1902454165154932661L;

    private String errorCode;
    private String errorInfo;
    private String url;
    private String name;

    public FileUploadResult() {}

    public FileUploadResult(String errorCode, String errorInfo) {
        this.errorCode = errorCode;
        this.errorInfo = errorInfo;
    }

    public FileUploadResult(String errorCode, String errorInfo, String url) {
        this.errorCode = errorCode;
        this.errorInfo = errorInfo;
        this.url = url;
    }

    public FileUploadResult(String errorCode, String errorInfo, String url, String name) {
        this.errorCode = errorCode;
        this.errorInfo = errorInfo;
        this.url = url;
        this.name = name;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }

    public String getErrorInfo() {
        return errorInfo;
    }

    public void setErrorInfo(String errorInfo) {
        this.errorInfo = errorInfo;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }
}
