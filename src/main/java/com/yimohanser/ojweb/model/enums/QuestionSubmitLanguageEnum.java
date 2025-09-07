package com.yimohanser.ojweb.model.enums;

/**
 * 题目提交编程语言枚举
 */
public enum QuestionSubmitLanguageEnum implements BaseEnum<String> {

    JAVA("java", "java"),
    CPLUSPLUS("cpp", "cpp"),
    GOLANG("go", "go");

    private final String text;
    private final String value;

    QuestionSubmitLanguageEnum(String text, String value) {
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
