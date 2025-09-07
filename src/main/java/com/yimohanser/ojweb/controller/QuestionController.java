package com.yimohanser.ojweb.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yimohanser.ojweb.annotation.AuthCheck;
import com.yimohanser.ojweb.common.BaseResponse;
import com.yimohanser.ojweb.common.DeleteRequest;
import com.yimohanser.ojweb.common.ErrorCode;
import com.yimohanser.ojweb.common.ResultUtils;
import com.yimohanser.ojweb.constant.UserConstant;
import com.yimohanser.ojweb.exception.BusinessException;
import com.yimohanser.ojweb.exception.ThrowUtils;
import com.yimohanser.ojweb.model.dto.question.*;
import com.yimohanser.ojweb.model.entity.Question;
import com.yimohanser.ojweb.model.entity.QuestionSubmit;
import com.yimohanser.ojweb.model.entity.User;
import com.yimohanser.ojweb.model.vo.QuestionVO;
import com.yimohanser.ojweb.model.vo.QuestionWithSubmitStatusVO;
import com.yimohanser.ojweb.service.QuestionService;
import com.yimohanser.ojweb.service.QuestionSubmitService;
import com.yimohanser.ojweb.service.UserService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

/**
 * 题目接口
 */
@RestController
@RequestMapping("/question")
@Slf4j
//@Api(tags = "题目管理接口")
public class QuestionController {

    @Resource
    private QuestionService questionService;

    @Resource
    private QuestionSubmitService questionSubmitService;

    @Resource
    private UserService userService;

    // region 增删改查

    /**
     * 创建题目
     *
     * @param questionAddRequest 创建题目的请求参数
     * @param request            HTTP请求对象
     * @return 返回创建成功的题目ID
     */
    @PostMapping("/add")
    @ApiOperation(value = "创建题目", notes = "用户创建一个新的题目")
    public BaseResponse<Long> addQuestion(@RequestBody QuestionAddRequest questionAddRequest, HttpServletRequest request) {
        User loginUser = userService.getLoginUser();
        ThrowUtils.throwIf(ObjectUtils.isEmpty(loginUser), ErrorCode.NOT_LOGIN_ERROR);
        Long questionId = questionService.addQuestion(questionAddRequest, loginUser);
        return ResultUtils.success(questionId);
    }

    /**
     * 删除题目
     *
     * @param deleteRequest 删除题目的请求参数，包含要删除的题目ID
     * @param request       HTTP请求对象
     * @return 返回删除结果，true表示删除成功，false表示删除失败
     */
    @PostMapping("/delete")
    @ApiOperation(value = "删除题目", notes = "根据题目ID删除指定题目")
    public BaseResponse<Boolean> deleteQuestion(@RequestBody DeleteRequest deleteRequest, HttpServletRequest request) {
        if (deleteRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userService.getLoginUser();
        ThrowUtils.throwIf(ObjectUtils.isEmpty(loginUser), ErrorCode.NOT_LOGIN_ERROR);
        boolean result = questionService.deleteQuestionById(deleteRequest.getId(), loginUser);
        return ResultUtils.success(result);
    }

//    /**
//     * 更新（仅管理员）
//     *
//     * @param questionUpdateRequest
//     * @return
//     */
//    @PostMapping("/update")
//    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
//    public BaseResponse<Boolean> updateQuestion(@RequestBody QuestionUpdateRequest questionUpdateRequest) {
//        Question question = new Question();
//        BeanUtils.copyProperties(questionUpdateRequest, question);
//        User loginUser = userService.getLoginUser();
//        boolean result = questionService.updateQuestion(question, loginUser);
//        return ResultUtils.success(result);
//    }

    /**
     * 根据ID获取题目信息
     *
     * @param id      题目ID
     * @param request HTTP请求对象
     * @return 返回题目详细信息
     */
    @GetMapping("/get/vo")
    @ApiOperation(value = "根据ID获取题目信息", notes = "根据题目ID获取题目的详细信息")
    public BaseResponse<QuestionVO> getQuestionVOById(long id, HttpServletRequest request) {
        Question question = questionService.getQuestionById(id);
        QuestionVO questionVO = questionService.getQuestionVO(question, request);
        return ResultUtils.success(questionVO);
    }

    /**
     * 分页获取题目列表（封装类）
     *
     * @param questionQueryRequest 查询条件
     * @param request              HTTP请求对象
     * @return 返回分页的题目列表
     */
    @PostMapping("/list/page/vo")
    @ApiOperation(value = "分页获取题目列表（封装类）", notes = "根据查询条件分页获取题目列表（封装类）")
    public BaseResponse<Page<QuestionVO>> listQuestionVOByPage(@RequestBody QuestionQueryRequest questionQueryRequest,
                                                               HttpServletRequest request) {
        if (questionQueryRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        long current = questionQueryRequest.getCurrent();
        long size = questionQueryRequest.getPageSize();
        ThrowUtils.throwIf(size > 20, ErrorCode.PARAMS_ERROR);
        Page<Question> page = questionService.page(
                new Page<>(current, size), questionService.getQueryWrapper(questionQueryRequest)
        );
        Page<QuestionVO> questionVOPage = questionService.getQuestionVOPage(page, request);
        return ResultUtils.success(questionVOPage);
    }

    /**
     * 分页获取题目列表（封装类）
     *
     * @param questionQueryRequest 查询条件
     * @param request              HTTP请求对象
     * @return 返回分页的题目列表
     */
    @PostMapping("/list/page/vo/submit_status")
    @ApiOperation(value = "分页获取题目（答题状态）列表（封装类）", notes = "根据查询条件分页获取题目（答题状态）列表（封装类）")
    public BaseResponse<Page<QuestionWithSubmitStatusVO>> listQuestionSubmitStatusVOByPage(@RequestBody QuestionQueryRequest questionQueryRequest,
                                                                                           HttpServletRequest request) {
        if (questionQueryRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        long current = questionQueryRequest.getCurrent();
        long size = questionQueryRequest.getPageSize();
        ThrowUtils.throwIf(size > 20, ErrorCode.PARAMS_ERROR);
        Page<Question> page = questionService.page(
                new Page<>(current, size), questionService.getQueryWrapper(questionQueryRequest)
        );
        User loginUser = userService.getLoginUser();
        Page<QuestionWithSubmitStatusVO> questionWithSubmitStatusVOPage = questionSubmitService.getQuestionWithSubmitStatusVOPage(page, loginUser);
        return ResultUtils.success(questionWithSubmitStatusVOPage);
    }

    /**
     * 分页获取当前用户创建的资源列表
     *
     * @param questionQueryRequest 查询条件
     * @param request              HTTP请求对象
     * @return 返回分页的题目列表
     */
    @PostMapping("/my/list/page/vo")
    @ApiOperation(value = "分页获取当前用户创建的资源列表", notes = "根据查询条件分页获取当前用户创建的题目列表")
    public BaseResponse<Page<Question>> listMyQuestionVOByPage(@RequestBody QuestionQueryRequest questionQueryRequest,
                                                               HttpServletRequest request) {
        if (questionQueryRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userService.getLoginUser();
        questionQueryRequest.setUserId(loginUser.getId());
        long current = questionQueryRequest.getCurrent();
        long size = questionQueryRequest.getPageSize();
        ThrowUtils.throwIf(size > 20, ErrorCode.PARAMS_ERROR);
        Page<Question> page = questionService.page(
                new Page<>(current, size), questionService.getQueryWrapper(questionQueryRequest)
        );
        return ResultUtils.success(page);
    }

    /**
     * 分页获取题目列表（仅管理员）
     *
     * @param questionQueryRequest 查询条件
     * @param request              HTTP请求对象
     * @return 返回分页的题目列表
     */
    @PostMapping("/list/page")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @ApiOperation(value = "分页获取题目列表（仅管理员）", notes = "管理员根据查询条件分页获取题目列表")
    public BaseResponse<Page<Question>> listQuestionByPage(@RequestBody QuestionQueryRequest questionQueryRequest,
                                                           HttpServletRequest request) {
        if (questionQueryRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        long current = questionQueryRequest.getCurrent();
        long size = questionQueryRequest.getPageSize();
        Page<Question> page = questionService.page(
                new Page<>(current, size), questionService.getQueryWrapper(questionQueryRequest)
        );
        return ResultUtils.success(page);
    }

    // endregion

    /**
     * 编辑题目（用户）
     *
     * @param questionUpdateRequest 编辑题目的请求参数
     * @param request               HTTP请求对象
     * @return 返回编辑结果，true表示编辑成功，false表示编辑失败
     */
    @PostMapping("/edit")
    @ApiOperation(value = "编辑题目（用户）", notes = "用户编辑自己的题目")
    public BaseResponse<Boolean> editQuestion(@RequestBody QuestionUpdateRequest questionUpdateRequest, HttpServletRequest request) {
        User loginUser = userService.getLoginUser();
        boolean result = questionService.updateQuestion(questionUpdateRequest, loginUser);
        return ResultUtils.success(result);
    }
}
