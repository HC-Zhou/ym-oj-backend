package com.yimohanser.ojweb.model.enums;

/**
 * 题目难度枚举
 */
public enum QuestionDifficultyEnum implements BaseEnum<Integer> {

    // 0 - 困难，1 - 中等，2 - 简单
    HARD("困难", 0),
    MEDIUM("中等", 1),
    LOW("简单", 2);

    private final String text;
    private final Integer value;

    QuestionDifficultyEnum(String text, Integer value) {
        this.text = text;
        this.value = value;
    }

    @Override
    public Integer getValue() {
        return value;
    }

    @Override
    public String getText() {
        return text;
    }
}
