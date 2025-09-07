package com.yimohanser.ojweb.judge.codesandbox.impl;


import com.yimohanser.ojweb.judge.codesandbox.CodeSandbox;
import com.yimohanser.ojweb.model.dto.execute.ExecuteCodeRequest;
import com.yimohanser.ojweb.model.dto.execute.ExecuteCodeResponse;
import com.yimohanser.ojweb.model.dto.questionsubmit.JudgeInfo;
import com.yimohanser.ojweb.model.enums.JudgeInfoMessageEnum;
import com.yimohanser.ojweb.model.enums.QuestionSubmitStatusEnum;

import java.util.List;

/**
 * 远程代码沙箱
 */
public class DefaultCodeSandbox implements CodeSandbox {

    @Override
    public ExecuteCodeResponse executeCode(ExecuteCodeRequest executeCodeRequest) {
        System.out.println("远程代码沙箱");
        List<String> inputList = executeCodeRequest.getInputList();
        ExecuteCodeResponse executeCodeResponse = new ExecuteCodeResponse();
        executeCodeResponse.setOutputList(inputList);
        executeCodeResponse.setMessage("测试执行成功");
        executeCodeResponse.setStatus(QuestionSubmitStatusEnum.SUCCEED.getValue());
        JudgeInfo judgeInfo = new JudgeInfo();
        judgeInfo.setMessage(JudgeInfoMessageEnum.ACCEPTED.getText());
        judgeInfo.setMemory(100L);
        judgeInfo.setTime(100L);
        executeCodeResponse.setJudgeInfo(judgeInfo);
        return executeCodeResponse;
    }
}
