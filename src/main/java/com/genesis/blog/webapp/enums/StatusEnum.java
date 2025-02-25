package com.genesis.blog.webapp.enums;

public enum StatusEnum {

    NORMAL("1", "正常有效"),
    DELETED("2", "已删除"),
    OTHERS("3", "其他");

    private final String value;

    private final String desc;

    StatusEnum(String value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    public String getValue() {
        return this.value;
    }

    public String getDesc() {
        return this.desc;
    }

}
