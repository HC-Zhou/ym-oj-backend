package com.yimohanser.ojweb.judge.strategy;

import cn.hutool.json.JSONUtil;
import com.yimohanser.ojweb.model.dto.judge.JudgeContext;
import com.yimohanser.ojweb.model.dto.judge.JudgeStrategy;
import com.yimohanser.ojweb.model.dto.question.JudgeCase;
import com.yimohanser.ojweb.model.dto.question.JudgeConfig;
import com.yimohanser.ojweb.model.dto.questionsubmit.JudgeInfo;
import com.yimohanser.ojweb.model.entity.Question;
import com.yimohanser.ojweb.model.enums.JudgeInfoMessageEnum;

import java.util.List;


/**
 * 判题策略
 *
 * @author huacong
 */
public class DefaultJudgeStrategy implements JudgeStrategy {

    private static final long MB = 1024 * 1024L;

    @Override
    public JudgeInfo doJudge(JudgeContext judgeContext) {
        JudgeInfo judgeInfo = judgeContext.getJudgeInfo();
        Long memory = judgeInfo.getMemory();
        Long time = judgeInfo.getTime();
        String message = judgeInfo.getMessage();
        Question question = judgeContext.getQuestion();
        String judgeConfig = question.getJudgeConfig();
        List<JudgeCase> judgeCases = judgeContext.getJudgeCaseList();
        List<String> inputList = judgeContext.getInputList();
        List<String> outputList = judgeContext.getOutputList();
        // 返回判题结果
        JudgeInfo judgeInfoResponse = new JudgeInfo();
        judgeInfoResponse.setMemory(memory);
        judgeInfoResponse.setTime(time);
        // 判断输入输出用例个数
        if (inputList.size() != outputList.size()) {
            judgeInfoResponse.setMessage(JudgeInfoMessageEnum.WRONG_ANSWER.getValue());
            return judgeInfoResponse;
        }
        // 判断输出用例与实际结果
        for (int i = 0; i < judgeCases.size(); i++) {
            JudgeCase judgeCase = judgeCases.get(i);
            if (!judgeCase.getOutput().equals(outputList.get(i))) {
                judgeInfoResponse.setMessage(JudgeInfoMessageEnum.WRONG_ANSWER.getValue());
                return judgeInfoResponse;
            }
        }
        // 判断题目限制
        JudgeConfig config = JSONUtil.toBean(judgeConfig, JudgeConfig.class);
        long memoryLimit = config.getMemoryLimit() * MB;
        Long timeLimit = config.getTimeLimit();
        if (memoryLimit < memory) {
            judgeInfoResponse.setMessage(JudgeInfoMessageEnum.MEMORY_LIMIT_EXCEEDED.getValue());
            return judgeInfoResponse;
        }
        if (timeLimit < time) {
            judgeInfoResponse.setMessage(JudgeInfoMessageEnum.OUTPUT_LIMIT_EXCEEDED.getValue());
            return judgeInfoResponse;
        }
        judgeInfoResponse.setMessage(JudgeInfoMessageEnum.ACCEPTED.getValue());
        return judgeInfoResponse;
    }
}
