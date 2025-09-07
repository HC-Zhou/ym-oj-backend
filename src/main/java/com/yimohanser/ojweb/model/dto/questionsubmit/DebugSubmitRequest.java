package com.yimohanser.ojweb.model.dto.questionsubmit;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 创建请求
 */
@Data
public class DebugSubmitRequest implements Serializable {

    /**
     * 编程语言
     */
    private String language;

    /**
     * 用户代码
     */
    private String code;

    /**
     * 测试样例
     */
    private List<String> inputList;

    /**
     * WebSocket 会话标识
     */
    private String sid;

    private static final long serialVersionUID = 1L;
}