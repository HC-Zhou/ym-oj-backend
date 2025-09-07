package com.yimohanser.ojweb.judge;

import com.yimohanser.ojweb.judge.strategy.DefaultJudgeStrategy;
import com.yimohanser.ojweb.model.dto.judge.JudgeContext;
import com.yimohanser.ojweb.model.dto.judge.JudgeStrategy;
import com.yimohanser.ojweb.model.dto.questionsubmit.JudgeInfo;
import com.yimohanser.ojweb.model.entity.QuestionSubmit;
import org.springframework.stereotype.Service;

@Service
public class JudgeManager {

    /**
     * 执行判题
     *
     * @param judgeContext
     * @return
     */
    public JudgeInfo doJudge(JudgeContext judgeContext) {
        QuestionSubmit questionSubmit = judgeContext.getQuestionSubmit();
        String language = questionSubmit.getLanguage();
        JudgeStrategy strategy = new DefaultJudgeStrategy();
        return strategy.doJudge(judgeContext);
    }
}
