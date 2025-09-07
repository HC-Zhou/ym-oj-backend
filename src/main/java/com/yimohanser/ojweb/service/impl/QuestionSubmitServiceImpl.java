package com.yimohanser.ojweb.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yimohanser.ojweb.common.ErrorCode;
import com.yimohanser.ojweb.constant.CommonConstant;
import com.yimohanser.ojweb.exception.BusinessException;
import com.yimohanser.ojweb.exception.ThrowUtils;
import com.yimohanser.ojweb.judge.service.JudgeService;
import com.yimohanser.ojweb.mapper.QuestionSubmitMapper;
import com.yimohanser.ojweb.model.dto.execute.ExecuteCodeResponse;
import com.yimohanser.ojweb.model.dto.questionsubmit.DebugSubmitRequest;
import com.yimohanser.ojweb.model.dto.questionsubmit.QuestionSubmitAddRequest;
import com.yimohanser.ojweb.model.dto.questionsubmit.QuestionSubmitQueryRequest;
import com.yimohanser.ojweb.model.entity.Question;
import com.yimohanser.ojweb.model.entity.QuestionSubmit;
import com.yimohanser.ojweb.model.entity.User;
import com.yimohanser.ojweb.model.enums.BaseEnum;
import com.yimohanser.ojweb.model.enums.QuestionSubmitLanguageEnum;
import com.yimohanser.ojweb.model.enums.QuestionSubmitStatusEnum;
import com.yimohanser.ojweb.model.vo.QuestionSubmitVO;
import com.yimohanser.ojweb.model.vo.QuestionVO;
import com.yimohanser.ojweb.model.vo.QuestionWithSubmitStatusVO;
import com.yimohanser.ojweb.service.QuestionService;
import com.yimohanser.ojweb.service.QuestionSubmitService;
import com.yimohanser.ojweb.service.UserService;
import com.yimohanser.ojweb.utils.SqlUtils;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import cn.hutool.json.JSONUtil;
import com.yimohanser.ojweb.ws.WebSocketServer;

/**
 * @author Yimohanser
 * @description 针对表【question_submit(题目提交)】的数据库操作Service实现
 * @createDate 2023-08-07 20:58:53
 */
@Service
public class QuestionSubmitServiceImpl extends ServiceImpl<QuestionSubmitMapper, QuestionSubmit>
        implements QuestionSubmitService {

    @Resource
    private QuestionService questionService;

    @Resource
    private UserService userService;

    @Resource
    @Lazy
    private JudgeService judgeService;

    /**
     * 调试提交
     */
    @Override
    public void debugSubmit(DebugSubmitRequest debugSubmitRequest, User user) {
        if (debugSubmitRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        CompletableFuture.runAsync(() -> {
            ExecuteCodeResponse executeCodeResponse = judgeService.debug(debugSubmitRequest);
            try {
                String sid = debugSubmitRequest.getSid();
                if (StringUtils.isNotBlank(sid)) {
                    WebSocketServer.sendToSid(sid, JSONUtil.toJsonStr(executeCodeResponse));
                }
            } catch (Exception e) {
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, "调试提交失败");
            }
        });
    }

    /**
     * 提交题目
     *
     * @param questionSubmitAddRequest
     * @return
     */
    @Override
    public long doQuestionSubmit(QuestionSubmitAddRequest questionSubmitAddRequest, User user) {
        String language = questionSubmitAddRequest.getLanguage();
        String code = questionSubmitAddRequest.getCode();
        Long questionId = questionSubmitAddRequest.getQuestionId();
        // 判断提交代码和语言选择参数是否为空
        if (StringUtils.isAnyBlank(language, code)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        // 判断是否正在运行的提交
        QuestionSubmit exists = query()
                .eq("userId", user.getId())
                .eq("status", QuestionSubmitStatusEnum.RUNNING.getValue())
                .eq("questionId", questionId).one();
        if (exists != null) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "请勿重复提交");
        }
        // 判断编程语言是否合法
        QuestionSubmitLanguageEnum languageEnum = BaseEnum.getEnumByValue(QuestionSubmitLanguageEnum.class, language);
        if (languageEnum == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "程序语言错误");
        }
        // 判断题目是否存在
        Question question = questionService.getById(questionId);
        if (question == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "题目不存在");
        }
        QuestionSubmit questionSubmit = new QuestionSubmit();
        BeanUtils.copyProperties(questionSubmitAddRequest, questionSubmit);
        questionSubmit.setUserId(user.getId());
        questionSubmit.setStatus(QuestionSubmitStatusEnum.WAITING.getValue());
        questionSubmit.setJudgeInfo("{}");
        boolean saved = this.save(questionSubmit);
        ThrowUtils.throwIf(!saved, ErrorCode.SYSTEM_ERROR, "保存失败");
        Long questionSubmitId = questionSubmit.getId();
        // 更新题目提交数
        Question questionUpdate = new Question();
        questionUpdate.setSubmitNum(question.getSubmitNum() + 1);
        questionUpdate.setId(questionId);
        boolean update = questionService.updateById(questionUpdate);
        ThrowUtils.throwIf(!update, ErrorCode.SYSTEM_ERROR, "更新失败");
        // 执行判题服务
        CompletableFuture.runAsync(() -> {
            QuestionSubmit doneJudge = judgeService.doJudge(questionSubmitId);
            String sid = questionSubmitAddRequest.getSid();
            if (StringUtils.isNotBlank(sid)) {
                WebSocketServer.sendToSid(questionSubmitAddRequest.getSid(), JSONUtil.toJsonStr(doneJudge));
            }
        });
        return questionSubmitId;
    }


    /**
     * 获取查询包装类（用户根据哪些字段查询，根据前端传来的请求对象，得到 mybatis 框架支持的查询 QueryWrapper 类）
     *
     * @param questionSubmitQueryRequest
     * @return
     */
    @Override
    public QueryWrapper<QuestionSubmit> getQueryWrapper(QuestionSubmitQueryRequest questionSubmitQueryRequest) {
        QueryWrapper<QuestionSubmit> queryWrapper = new QueryWrapper<>();
        if (questionSubmitQueryRequest == null) {
            return queryWrapper;
        }
        Long questionId = questionSubmitQueryRequest.getQuestionId();
        String language = questionSubmitQueryRequest.getLanguage();
        Integer status = questionSubmitQueryRequest.getStatus();
        Long userId = questionSubmitQueryRequest.getUserId();
        String sortField = questionSubmitQueryRequest.getSortField();
        String sortOrder = questionSubmitQueryRequest.getSortOrder();
        // 拼接查询条件
        queryWrapper.eq(ObjectUtils.isNotEmpty(questionId), "questionId", questionId);
        queryWrapper.eq(StringUtils.isNotEmpty(language), "language", language);
        queryWrapper.eq(ObjectUtils.isNotEmpty(status), "status", status);
        queryWrapper.eq(ObjectUtils.isNotEmpty(userId), "userId", userId);
        queryWrapper.orderBy(SqlUtils.validSortField(sortField), sortOrder.equals(CommonConstant.SORT_ORDER_ASC), sortField);
        return queryWrapper;
    }

    @Override
    public QuestionSubmitVO getQuestionSubmitVO(QuestionSubmit questionSubmit, User user) {
        QuestionSubmitVO questionSubmitVO = QuestionSubmitVO.objToVo(questionSubmit);
        if (questionSubmit == null) {
            return questionSubmitVO;
        }
        // 脱敏：仅本人和管理员能看见自己（提交 userId 和登录用户 id 不同）提交的代码
        Long submitUserId = questionSubmit.getUserId();
        if (!submitUserId.equals(user.getId()) || !userService.isAdmin(user)) {
            questionSubmitVO.setCode(null);
        }
        return questionSubmitVO;
    }

    @Override
    public Page<QuestionSubmitVO> getQuestionSubmitVOPage(Page<QuestionSubmit> questionSubmitPage, User user) {
        List<QuestionSubmit> questionSubmitList = questionSubmitPage.getRecords();
        Page<QuestionSubmitVO> questionSubmitVOPage = new Page<>(
                questionSubmitPage.getCurrent(), questionSubmitPage.getSize(), questionSubmitPage.getTotal()
        );
        if (CollectionUtils.isEmpty(questionSubmitList)) {
            return questionSubmitVOPage;
        }
        List<QuestionSubmitVO> submitVOList = questionSubmitList.stream()
                .map(questionSubmit ->
                        getQuestionSubmitVO(questionSubmit, user)
                ).toList();
        questionSubmitVOPage.setRecords(submitVOList);
        return questionSubmitVOPage;
    }

    /**
     * 分页获取题目（包含用户提交状态）封装
     *
     * @param questionPage 题目分页数据
     * @param user         当前登录用户
     * @return 包含提交状态的题目分页数据
     */
    @Override
    public Page<QuestionWithSubmitStatusVO> getQuestionWithSubmitStatusVOPage(Page<Question> questionPage, User user) {
        // 用户未登录，直接返回未提交状态
        if (user == null || user.getId() == null) {
            Page<QuestionVO> questionVOPage = questionService.getQuestionVOPage(questionPage, null);
            List<QuestionWithSubmitStatusVO> questionWithSubmitStatusVOList = questionVOPage.getRecords().stream().map(questionVO -> {
                QuestionWithSubmitStatusVO questionWithSubmitStatusVO = new QuestionWithSubmitStatusVO();
                BeanUtil.copyProperties(questionVO, questionWithSubmitStatusVO);
                questionWithSubmitStatusVO.setSubmitStatus(QuestionSubmitStatusEnum.NOTSUBMIT.getValue());
                return questionWithSubmitStatusVO;
            }).toList();
            Page<QuestionWithSubmitStatusVO> page = new Page<>(questionPage.getCurrent(), questionPage.getSize(), questionPage.getTotal());
            page.setRecords(questionWithSubmitStatusVOList);
            return page;
        }
        List<Question> questionList = questionPage.getRecords();
        Page<QuestionWithSubmitStatusVO> questionWithSubmitStatusVOPage = new Page<>(questionPage.getCurrent(), questionPage.getSize(), questionPage.getTotal());
        // 题目列表为空，直接返回空页面
        if (CollectionUtils.isEmpty(questionList)) {
            return questionWithSubmitStatusVOPage;
        }
        // 获取题目ID集合
        Set<Long> questionIdSet = questionList.stream().map(Question::getId).collect(Collectors.toSet());
        // 查询用户对应题目的提交记录
        List<QuestionSubmit> questionSubmitList = this.list(
                new LambdaQueryWrapper<QuestionSubmit>()
                        .in(QuestionSubmit::getQuestionId, questionIdSet)
                        .eq(QuestionSubmit::getUserId, user.getId())
        );
        // 构建题目ID到提交状态的映射
        Map<Long, Integer> questionIdSubmitStatusMap = buildQuestionIdSubmitStatusMap(questionSubmitList);
        // 关联用户信息
        Set<Long> userIdSet = questionList.stream().map(Question::getUserId).collect(Collectors.toSet());
        Map<Long, List<User>> userIdUserListMap = userService.listByIds(userIdSet).stream()
                .collect(Collectors.groupingBy(User::getId));
        // 填充信息
        List<QuestionWithSubmitStatusVO> questionVOList = questionList.stream().map(question -> {
                    QuestionWithSubmitStatusVO questionVO = QuestionWithSubmitStatusVO.objToVo(question);
                    Long userId = question.getUserId();
                    User createUser = null;
                    if (userIdUserListMap.containsKey(userId)) {
                        createUser = userIdUserListMap.get(userId).get(0);
                    }
                    questionVO.setUserVO(userService.getUserVO(createUser));
                    // 设置提交状态
                    Long questionId = question.getId();
                    questionVO.setSubmitStatus(questionIdSubmitStatusMap.getOrDefault(questionId, QuestionSubmitStatusEnum.NOTSUBMIT.getValue()));
                    return questionVO;
                }
        ).toList();
        questionWithSubmitStatusVOPage.setRecords(questionVOList);
        return questionWithSubmitStatusVOPage;
    }

    /**
     * 构建题目ID到提交状态的映射
     *
     * @param questionSubmitList 题目提交记录列表
     * @return 题目ID到提交状态的映射
     */
    private Map<Long, Integer> buildQuestionIdSubmitStatusMap(List<QuestionSubmit> questionSubmitList) {
        Map<Long, Integer> questionIdSubmitStatusMap = new HashMap<>();
        if (CollectionUtils.isEmpty(questionSubmitList)) {
            return questionIdSubmitStatusMap;
        }
        Map<Long, List<QuestionSubmit>> questionSubmitMap = questionSubmitList.stream()
                .collect(Collectors.groupingBy(QuestionSubmit::getQuestionId));
        for (Map.Entry<Long, List<QuestionSubmit>> entry : questionSubmitMap.entrySet()) {
            Long questionId = entry.getKey();
            List<QuestionSubmit> submits = entry.getValue();

            Set<Integer> submitStatusSet = submits.stream()
                    .map(QuestionSubmit::getStatus)
                    .collect(Collectors.toSet());
            // 优先级判断：成功 > 等待中 > 判题中 > 失败 > 未提交
            if (submitStatusSet.contains(QuestionSubmitStatusEnum.SUCCEED.getValue())) {
                questionIdSubmitStatusMap.put(questionId, QuestionSubmitStatusEnum.SUCCEED.getValue());
            } else if (submitStatusSet.contains(QuestionSubmitStatusEnum.WAITING.getValue())) {
                questionIdSubmitStatusMap.put(questionId, QuestionSubmitStatusEnum.WAITING.getValue());
            } else if (submitStatusSet.contains(QuestionSubmitStatusEnum.RUNNING.getValue())) {
                questionIdSubmitStatusMap.put(questionId, QuestionSubmitStatusEnum.RUNNING.getValue());
            } else if (submitStatusSet.contains(QuestionSubmitStatusEnum.FAILED.getValue())) {
                questionIdSubmitStatusMap.put(questionId, QuestionSubmitStatusEnum.FAILED.getValue());
            } else {
                questionIdSubmitStatusMap.put(questionId, QuestionSubmitStatusEnum.NOTSUBMIT.getValue());
            }
        }
        return questionIdSubmitStatusMap;
    }
}




