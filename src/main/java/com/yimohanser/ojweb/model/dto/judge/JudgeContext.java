package com.yimohanser.ojweb.model.dto.judge;


import com.yimohanser.ojweb.model.dto.question.JudgeCase;
import com.yimohanser.ojweb.model.dto.questionsubmit.JudgeInfo;
import com.yimohanser.ojweb.model.entity.Question;
import com.yimohanser.ojweb.model.entity.QuestionSubmit;
import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 上下文（用于定义在策略中传递的参数）
 */
@Builder
@Data
public class JudgeContext {

    private JudgeInfo judgeInfo;

    private List<String> inputList;

    private List<String> outputList;

    private List<JudgeCase> judgeCaseList;

    private Question question;

    private QuestionSubmit questionSubmit;

}
