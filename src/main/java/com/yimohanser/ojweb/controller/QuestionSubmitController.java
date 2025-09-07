package com.yimohanser.ojweb.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yimohanser.ojweb.common.BaseResponse;
import com.yimohanser.ojweb.common.ErrorCode;
import com.yimohanser.ojweb.common.ResultUtils;
import com.yimohanser.ojweb.exception.BusinessException;
import com.yimohanser.ojweb.model.dto.questionsubmit.DebugSubmitRequest;
import com.yimohanser.ojweb.model.dto.questionsubmit.QuestionSubmitAddRequest;
import com.yimohanser.ojweb.model.dto.questionsubmit.QuestionSubmitQueryRequest;
import com.yimohanser.ojweb.model.entity.QuestionSubmit;
import com.yimohanser.ojweb.model.entity.User;
import com.yimohanser.ojweb.model.vo.QuestionSubmitVO;
import com.yimohanser.ojweb.service.QuestionSubmitService;
import com.yimohanser.ojweb.service.UserService;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

/**
 * 题目提交接口
 * @author huacong
 */
@RestController
@RequestMapping("/question_submit")
//@Api(tags = "题目提交接口")
@Slf4j
public class QuestionSubmitController {

    @Resource
    private QuestionSubmitService questionSubmitService;

    @Resource
    private UserService userService;

    /**
     * 提交题目
     *
     * @param questionSubmitAddRequest 题目提交请求参数
     * @param request                  HTTP请求对象
     * @return 提交记录的 id
     */
    @PostMapping("/")
    @ApiOperation("提交题目")
    public BaseResponse<Long> doQuestionSubmit(@RequestBody QuestionSubmitAddRequest questionSubmitAddRequest,
            HttpServletRequest request) {
        if (questionSubmitAddRequest == null || questionSubmitAddRequest.getQuestionId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userService.getLoginUser();
        long questionSubmitId = questionSubmitService.doQuestionSubmit(questionSubmitAddRequest, loginUser);
        return ResultUtils.success(questionSubmitId);
    }

    /**
     * 分页获取题目提交列表（除了管理员外，普通用户只能看到非答案、提交代码等公开信息）
     *
     * @param questionSubmitQueryRequest 查询请求参数
     * @param request                    HTTP请求对象
     * @return 分页的题目提交VO列表
     */
    @PostMapping("/list/page")
    @ApiOperation("分页获取题目提交列表")
    public BaseResponse<Page<QuestionSubmitVO>> listQuestionSubmitByPage(@RequestBody QuestionSubmitQueryRequest questionSubmitQueryRequest,
                                                                         HttpServletRequest request) {
        if (questionSubmitQueryRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userService.getLoginUser();
        questionSubmitQueryRequest.setUserId(loginUser.getId());
        long current = questionSubmitQueryRequest.getCurrent();
        long size = questionSubmitQueryRequest.getPageSize();
        Page<QuestionSubmit> questionSubmitPage = questionSubmitService.page(new Page<>(current, size), 
                questionSubmitService.getQueryWrapper(questionSubmitQueryRequest));
        Page<QuestionSubmitVO> questionSubmitVOPage = questionSubmitService.getQuestionSubmitVOPage(questionSubmitPage, loginUser);
        return ResultUtils.success(questionSubmitVOPage);
    }

    @PostMapping("/debug")
    @ApiOperation("案例调试")
    public BaseResponse<Boolean> debugSubmit(@RequestBody DebugSubmitRequest debugSubmitRequest,
            HttpServletRequest request) {
        if (debugSubmitRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        questionSubmitService.debugSubmit(debugSubmitRequest, userService.getLoginUser());
        return ResultUtils.success(true);
    }
}
