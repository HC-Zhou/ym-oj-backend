package com.yimohanser.ojweb.judge.service;

import com.yimohanser.ojweb.model.dto.execute.ExecuteCodeResponse;
import com.yimohanser.ojweb.model.dto.questionsubmit.DebugSubmitRequest;
import com.yimohanser.ojweb.model.entity.QuestionSubmit;

/**
 * 判题服务
 */
public interface JudgeService {

    /**
     * 判题
     *
     * @param questionSubmitId
     * @return
     */
    QuestionSubmit doJudge(long questionSubmitId);

    /**
     * 调试
     *
     * @param debugSubmitRequest@return
     */
    ExecuteCodeResponse debug(DebugSubmitRequest debugSubmitRequest);
}
