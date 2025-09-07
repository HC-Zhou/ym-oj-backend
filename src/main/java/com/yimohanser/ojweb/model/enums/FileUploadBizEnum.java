package com.yimohanser.ojweb.model.enums;

/**
 * 文件上传业务类型枚举
 */
public enum FileUploadBizEnum implements BaseEnum<String> {

    USER_AVATAR("用户头像", "user_avatar");

    private final String text;
    private final String value;

    FileUploadBizEnum(String text, String value) {
        this.text = text;
        this.value = value;
    }

    @Override
    public String getValue() {
        return value;
    }

    @Override
    public String getText() {
        return text;
    }
}
