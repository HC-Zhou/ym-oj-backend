package com.yimohanser.ojweb.judge.service.impl;

import cn.hutool.json.JSONUtil;
import com.yimohanser.ojweb.common.ErrorCode;
import com.yimohanser.ojweb.exception.BusinessException;
import com.yimohanser.ojweb.judge.JudgeManager;
import com.yimohanser.ojweb.judge.codesandbox.CodeSandbox;
import com.yimohanser.ojweb.judge.codesandbox.CodeSandboxFactory;
import com.yimohanser.ojweb.judge.codesandbox.CodeSandboxProxy;
import com.yimohanser.ojweb.judge.service.JudgeService;
import com.yimohanser.ojweb.model.dto.execute.ExecuteCodeRequest;
import com.yimohanser.ojweb.model.dto.execute.ExecuteCodeResponse;
import com.yimohanser.ojweb.model.dto.judge.JudgeContext;
import com.yimohanser.ojweb.model.dto.question.JudgeCase;
import com.yimohanser.ojweb.model.dto.questionsubmit.DebugSubmitRequest;
import com.yimohanser.ojweb.model.dto.questionsubmit.JudgeInfo;
import com.yimohanser.ojweb.model.entity.Question;
import com.yimohanser.ojweb.model.entity.QuestionSubmit;
import com.yimohanser.ojweb.model.enums.JudgeInfoMessageEnum;
import com.yimohanser.ojweb.model.enums.QuestionSubmitStatusEnum;
import com.yimohanser.ojweb.service.QuestionService;
import com.yimohanser.ojweb.service.QuestionSubmitService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

@Service
public class JudgeServiceImpl implements JudgeService {

    @Resource
    private JudgeManager judgeManager;

    @Resource
    private QuestionSubmitService questionSubmitService;

    @Resource
    private QuestionService questionService;

    @Value("${codesandbox.type}")
    private String sandBoxType;

    @Override
    public QuestionSubmit doJudge(long questionSubmitId) {
        // 传入题目提交的id（获取题目，提交代码，语言）
        QuestionSubmit questionSubmit = questionSubmitService.getById(questionSubmitId);
        if (questionSubmit == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "提交信息不存在");
        }
        // 判断题目是否已经提交，避免重复提交判题
        if (!questionSubmit.getStatus().equals(QuestionSubmitStatusEnum.WAITING.getValue())) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "题目正在判题中");
        }
        Long questionId = questionSubmit.getQuestionId();
        Question question = questionService.getById(questionId);
        if (question == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "题目不存在");
        }
        // 修改判题状态
        QuestionSubmit questionSubmitUpdate = new QuestionSubmit();
        questionSubmitUpdate.setId(questionSubmitId);
        questionSubmitUpdate.setStatus(QuestionSubmitStatusEnum.RUNNING.getValue());
        boolean update = questionSubmitService.updateById(questionSubmitUpdate);
        if (!update) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "题目更新错误");
        }
        // 调用代码沙箱获取执行结果
        CodeSandbox codeSandBox = CodeSandboxFactory.newInstance(sandBoxType);
        codeSandBox = new CodeSandboxProxy(codeSandBox);
        String language = questionSubmit.getLanguage();
        String code = questionSubmit.getCode();
        String judgeCase = question.getJudgeCase();
        // 获取输入用例
        List<JudgeCase> judgeCases = JSONUtil.toList(judgeCase, JudgeCase.class);
        List<String> inputList = judgeCases.stream().map(JudgeCase::getInput).toList();
        ExecuteCodeRequest executeCodeRequest = ExecuteCodeRequest.builder()
                .code(code)
                .language(language)
                .inputList(inputList)
                .build();
        ExecuteCodeResponse executeCodeResponse = codeSandBox.executeCode(executeCodeRequest);
        // 调用判题策略
        JudgeContext judgeContext = JudgeContext.builder()
                .judgeInfo(executeCodeResponse.getJudgeInfo())
                .inputList(inputList)
                .outputList(executeCodeResponse.getOutputList())
                .judgeCaseList(judgeCases)
                .question(question)
                .questionSubmit(questionSubmit).build();
        JudgeInfo judgeInfo = judgeManager.doJudge(judgeContext);
        // 修改数据库中的判题结果
        questionSubmitUpdate = new QuestionSubmit();
        questionSubmitUpdate.setId(questionSubmitId);
        if (judgeInfo.getMessage().equals(JudgeInfoMessageEnum.ACCEPTED.getValue())) {
            questionSubmitUpdate.setStatus(QuestionSubmitStatusEnum.SUCCEED.getValue());
            Question questionUpdate = new Question();
            questionUpdate.setAcceptedNum(question.getAcceptedNum() + 1);
            questionUpdate.setId(questionId);
            update = questionService.updateById(questionUpdate);
            if (!update) {
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, "题目更新错误");
            }
        } else {
            questionSubmitUpdate.setStatus(QuestionSubmitStatusEnum.FAILED.getValue());
        }
        questionSubmitUpdate.setJudgeInfo(JSONUtil.toJsonStr(judgeInfo));
        update = questionSubmitService.updateById(questionSubmitUpdate);
        if (!update) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "题目状态更新错误");
        }
        questionSubmit = questionSubmitService.getById(questionSubmitId);
        return questionSubmit;
    }

    @Override
    public ExecuteCodeResponse debug(DebugSubmitRequest debugSubmitRequest) {
        List<String> inputList = debugSubmitRequest.getInputList();
        String language = debugSubmitRequest.getLanguage();
        String code = debugSubmitRequest.getCode();

        for (int i = 0; i < inputList.size(); i++) {
            if (inputList.get(i) == null) {
                inputList.set(i, "");
            }
        }

        // 调用代码沙箱获取执行结果
        CodeSandbox codeSandBox = CodeSandboxFactory.newInstance(sandBoxType);
        codeSandBox = new CodeSandboxProxy(codeSandBox);
        ExecuteCodeRequest executeCodeRequest = ExecuteCodeRequest.builder()
                .code(code)
                .language(language)
                .inputList(inputList)
                .build();

        return codeSandBox.executeCode(executeCodeRequest);
    }
}
