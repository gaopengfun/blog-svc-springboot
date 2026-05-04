package com.genesis.blog.webapp.dtos;

public class TranslateResponse<T> {

    private boolean success;

    private String message;

    private T data;

    public static <T> TranslateResponse<T> ok(T data) {
        TranslateResponse<T> response = new TranslateResponse<T>();
        response.setSuccess(true);
        response.setData(data);
        return response;
    }

    public static <T> TranslateResponse<T> fail(String message) {
        TranslateResponse<T> response = new TranslateResponse<T>();
        response.setSuccess(false);
        response.setMessage(message);
        return response;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }
}
