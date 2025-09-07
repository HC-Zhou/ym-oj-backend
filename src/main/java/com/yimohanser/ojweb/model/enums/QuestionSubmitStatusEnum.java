package com.yimohanser.ojweb.model.enums;

/**
 * 题目提交枚举
 */
public enum QuestionSubmitStatusEnum implements BaseEnum<Integer> {

    // -1 - 未提交、0 - 待判题、1 - 判题中、2 - 成功、3 - 失败
    NOTSUBMIT("未提交", -1),
    WAITING("等待中", 0),
    RUNNING("判题中", 1),
    SUCCEED("成功", 2),
    FAILED("失败", 3);


    private final String text;
    private final Integer value;

    QuestionSubmitStatusEnum(String text, Integer value) {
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
