package com.yimohanser.ojweb.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yimohanser.ojweb.model.dto.question.QuestionAddRequest;
import com.yimohanser.ojweb.model.dto.question.QuestionQueryRequest;
import com.yimohanser.ojweb.model.dto.question.QuestionUpdateRequest;
import com.yimohanser.ojweb.model.entity.Question;
import com.baomidou.mybatisplus.extension.service.IService;
import com.yimohanser.ojweb.model.entity.User;
import com.yimohanser.ojweb.model.vo.QuestionVO;
import com.yimohanser.ojweb.model.vo.QuestionWithSubmitStatusVO;

import javax.servlet.http.HttpServletRequest;

/**
* @author Yimohanser
* @description 针对表【question(题目)】的数据库操作Service
* @createDate 2025-08-07 20:58:00
 */
public interface QuestionService extends IService<Question> {

    /**
     * 校验
     *
     * @param question
     * @param add
     */
    void validQuestion(Question question, boolean add);

    /**
     * 获取查询条件
     *
     * @param questionQueryRequest
     * @return
     */
    QueryWrapper<Question> getQueryWrapper(QuestionQueryRequest questionQueryRequest);
    
    /**
     * 获取题目封装
     *
     * @param question
     * @param request
     * @return
     */
    QuestionVO getQuestionVO(Question question, HttpServletRequest request);

    /**
     * 分页获取题目封装
     *
     * @param questionPage
     * @param request
     * @return
     */
    Page<QuestionVO> getQuestionVOPage(Page<Question> questionPage, HttpServletRequest request);

    /**
     * 添加题目
     *
     * @param question
     * @param user
     * @return
     */
    Long addQuestion(Question question, User user);

    /**
     * 添加题目
     *
     * @param question
     * @param user
     * @return
     */
    Long addQuestion(QuestionAddRequest question, User user);

    /**
     * 删除题目
     *
     * @param questionId
     * @param user
     * @return
     */
    boolean deleteQuestionById(Long questionId, User user);

    /**
     * 更新题目
     *
     * @param question
     * @param user
     * @return
     */
    boolean updateQuestion(Question question, User user);

    /**
     * 更新题目
     *
     * @param questionUpdateRequest
     * @param user
     * @return
     */
    boolean updateQuestion(QuestionUpdateRequest questionUpdateRequest, User user);

    /**
     * 根据 id 获取题目
     *
     * @param questionId
     * @return
     */
    Question getQuestionById(Long questionId);
}
