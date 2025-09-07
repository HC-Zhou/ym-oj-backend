package com.yimohanser.ojweb.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yimohanser.ojweb.model.dto.questionsubmit.DebugSubmitRequest;
import com.yimohanser.ojweb.model.dto.questionsubmit.QuestionSubmitAddRequest;
import com.yimohanser.ojweb.model.dto.questionsubmit.QuestionSubmitQueryRequest;
import com.yimohanser.ojweb.model.entity.Question;
import com.yimohanser.ojweb.model.entity.QuestionSubmit;
import com.baomidou.mybatisplus.extension.service.IService;
import com.yimohanser.ojweb.model.entity.User;
import com.yimohanser.ojweb.model.vo.QuestionSubmitVO;
import com.yimohanser.ojweb.model.vo.QuestionWithSubmitStatusVO;

/**
 * @author Yimohanser
 * @description 针对表【question_submit(题目提交)】的数据库操作Service
 * @createDate 2023-08-07 20:58:53
 */
public interface QuestionSubmitService extends IService<QuestionSubmit> {

    /**
     * 案例调试
     *
     * @param debugSubmitRequest
     * @param user
     * @return
     */
    void debugSubmit(DebugSubmitRequest debugSubmitRequest, User user);

    /**
     * 题目提交
     *
     * @param questionSubmitAddRequest 题目提交信息
     * @param user                     登录用户
     * @return
     */
    long doQuestionSubmit(QuestionSubmitAddRequest questionSubmitAddRequest, User user);

    /**
     * 获取查询条件
     *
     * @param questionSubmitQueryRequest
     * @return
     */
    QueryWrapper<QuestionSubmit> getQueryWrapper(QuestionSubmitQueryRequest questionSubmitQueryRequest);

    /**
     * 获取题目封装
     *
     * @param questionSubmit
     * @param user
     * @return
     */
    QuestionSubmitVO getQuestionSubmitVO(QuestionSubmit questionSubmit, User user);

    /**
     * 分页获取题目封装
     *
     * @param questionSubmitPage
     * @param user
     * @return
     */
    Page<QuestionSubmitVO> getQuestionSubmitVOPage(Page<QuestionSubmit> questionSubmitPage, User user);


    /**
     * 分页获取题目（用户答题状态）封装
     *
     * @param questionPage
     * @param user
     * @return
     */
    Page<QuestionWithSubmitStatusVO> getQuestionWithSubmitStatusVOPage(Page<Question> questionPage, User user);
}
