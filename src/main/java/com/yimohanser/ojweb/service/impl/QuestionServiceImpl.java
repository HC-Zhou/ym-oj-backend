package com.yimohanser.ojweb.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.gson.Gson;
import com.yimohanser.ojweb.common.ErrorCode;
import com.yimohanser.ojweb.constant.CommonConstant;
import com.yimohanser.ojweb.exception.BusinessException;
import com.yimohanser.ojweb.exception.ThrowUtils;
import com.yimohanser.ojweb.model.dto.question.*;
import com.yimohanser.ojweb.model.entity.*;
import com.yimohanser.ojweb.model.enums.QuestionSubmitStatusEnum;
import com.yimohanser.ojweb.model.vo.QuestionVO;
import com.yimohanser.ojweb.model.vo.QuestionWithSubmitStatusVO;
import com.yimohanser.ojweb.model.vo.UserVO;
import com.yimohanser.ojweb.service.QuestionService;
import com.yimohanser.ojweb.mapper.QuestionMapper;
import com.yimohanser.ojweb.service.QuestionSubmitService;
import com.yimohanser.ojweb.service.UserService;
import com.yimohanser.ojweb.utils.SqlUtils;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.*;
import java.util.stream.Collectors;


/**
 * @author Yimohanser
 * @description 针对表【question(题目)】的数据库操作Service实现
 * @createDate 2025-08-07 20:58:00
 */
@Service
public class QuestionServiceImpl extends ServiceImpl<QuestionMapper, Question>
        implements QuestionService {

    @Resource
    private UserService userService;

    private final static Gson GSON = new Gson();

    /**
     * 校验题目是否合法
     *
     * @param question
     * @param add
     */
    @Override
    public void validQuestion(Question question, boolean add) {
        if (question == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        String title = question.getTitle();
        String content = question.getContent();
        String tags = question.getTags();
        String answer = question.getAnswer();
        Integer difficulty = question.getDifficulty();
        String judgeConfig = question.getJudgeConfig();
        String judgeCase = question.getJudgeCase();
        // 创建时，参数不能为空
        if (add) {
            ThrowUtils.throwIf(StringUtils.isAnyBlank(title, content, tags), ErrorCode.PARAMS_ERROR);
            ThrowUtils.throwIf(ObjectUtils.isEmpty(difficulty), ErrorCode.PARAMS_ERROR);
        }
        // 有参数则校验
        if (StringUtils.isNotBlank(title) && title.length() > 80) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "标题过长");
        }
        if (StringUtils.isNotBlank(content) && content.length() > 8192) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "内容过长");
        }
        if (StringUtils.isNotBlank(answer) && answer.length() > 8192) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "答案过长");
        }
        if (StringUtils.isNotBlank(judgeConfig) && judgeConfig.length() > 8192) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "判题配置过长");
        }
        if (StringUtils.isNotBlank(judgeCase) && judgeCase.length() > 8192) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "判题用例过长");
        }
    }

    /**
     * 获取查询包装类（用户根据哪些字段查询，根据前端传来的请求对象，得到 mybatis 框架支持的查询 QueryWrapper 类）
     *
     * @param questionQueryRequest
     * @return
     */
    @Override
    public QueryWrapper<Question> getQueryWrapper(QuestionQueryRequest questionQueryRequest) {
        QueryWrapper<Question> queryWrapper = new QueryWrapper<>();
        if (questionQueryRequest == null) {
            return queryWrapper;
        }
        Long id = questionQueryRequest.getId();
        Long userId = questionQueryRequest.getUserId();
        Integer difficulty = questionQueryRequest.getDifficulty();
        String title = questionQueryRequest.getTitle();
        String content = questionQueryRequest.getContent();
        List<String> tagList = questionQueryRequest.getTags();
        String sortOrder = questionQueryRequest.getSortOrder();
        String sortField = questionQueryRequest.getSortField();
        // 拼接查询条件
        queryWrapper.eq(ObjectUtils.isNotEmpty(id), "id", id);
        queryWrapper.eq(ObjectUtils.isNotEmpty(userId), "userId", userId);
        queryWrapper.eq(ObjectUtils.isNotEmpty(difficulty), "difficulty", difficulty);
        queryWrapper.like(ObjectUtils.isNotEmpty(title), "title", title);
        queryWrapper.like(ObjectUtils.isNotEmpty(content), "content", content);
        if (CollectionUtils.isNotEmpty(tagList)) {
            for (String tag : tagList) {
                queryWrapper.like("tags", "\"" + tag + "\"");
            }
        }
        queryWrapper.eq("isDelete", false);
        queryWrapper.orderBy(SqlUtils.validSortField(sortField),
                sortOrder.equals(CommonConstant.SORT_ORDER_ASC),
                sortField);
        return queryWrapper;
    }

    @Override
    public QuestionVO getQuestionVO(Question question, HttpServletRequest request) {
        QuestionVO questionVO = QuestionVO.objToVo(question);
        Long userId = question.getUserId();
        User user = null;
        if (userId != null && userId > 0) {
            user = userService.getById(userId);
        }
        UserVO userVO = userService.getUserVO(user);
        questionVO.setUserVO(userVO);
        return questionVO;
    }

    @Override
    public Page<QuestionVO> getQuestionVOPage(Page<Question> questionPage, HttpServletRequest request) {
        List<Question> questionList = questionPage.getRecords();
        Page<QuestionVO> questionVOPage = new Page<>(questionPage.getCurrent(), questionPage.getSize(), questionPage.getTotal());
        if (CollectionUtils.isEmpty(questionList)) {
            return questionVOPage;
        }
        // 关联用户信息
        Set<Long> userIdSet = questionList.stream().map(Question::getUserId).collect(Collectors.toSet());
        // 获取关联用户映射（UserId->User）
        Map<Long, List<User>> userIdUserListMap = userService.listByIds(userIdSet).stream().collect(Collectors.groupingBy(User::getId));
        // 填充信息
        List<QuestionVO> questionVOList = questionList.stream().map(question -> {
                    QuestionVO questionVO = QuestionVO.objToVo(question);
                    Long userId = question.getUserId();
                    User user = null;
                    if (userIdUserListMap.containsKey(userId)) {
                        user = userIdUserListMap.get(userId).get(0);
                    }
                    questionVO.setUserVO(userService.getUserVO(user));
                    return questionVO;
                }
        ).toList();
        questionVOPage.setRecords(questionVOList);
        return questionVOPage;
    }

    @Override
    public Long addQuestion(Question question, User user) {
        // 校验题目参数是否为空
        if (question == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        String tags = question.getTags();
        String judgeConfig = question.getJudgeConfig();
        String judgeCase = question.getJudgeCase();
        // 将标签、判题配置和判题用例转换为 JSON 字符串存储
        if (StringUtils.isNotBlank(tags)) {
            question.setTags(GSON.toJson(tags));
        }
        if (StringUtils.isNotBlank(judgeConfig)) {
            question.setJudgeConfig(GSON.toJson(judgeConfig));
        }
        if (StringUtils.isNotBlank(judgeCase)) {
            question.setJudgeCase(GSON.toJson(judgeCase));
        }
        // 验证参数合法性
        validQuestion(question, true);
        question.setUserId(user.getId());
        boolean saved = save(question);
        ThrowUtils.throwIf(!saved, ErrorCode.OPERATION_ERROR);
        return question.getId();
    }

    @Override
    public Long addQuestion(QuestionAddRequest questionAddRequest, User user) {
        if (questionAddRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        Question question = new Question();
        BeanUtils.copyProperties(questionAddRequest, question);
        List<String> tags = questionAddRequest.getTags();
        List<JudgeCase> judgeCase = questionAddRequest.getJudgeCase();
        JudgeConfig judgeConfig = questionAddRequest.getJudgeConfig();
        // 将标签、判题配置和判题用例转换为 JSON 字符串存储
        if (tags != null) {
            question.setTags(GSON.toJson(tags));
        }
        if (judgeConfig != null) {
            question.setJudgeConfig(GSON.toJson(judgeConfig));
        }
        if (judgeCase != null) {
            question.setJudgeCase(GSON.toJson(judgeCase));
        }
        // 验证参数合法性
        validQuestion(question, true);
        question.setUserId(user.getId());
        boolean saved = save(question);
        ThrowUtils.throwIf(!saved, ErrorCode.OPERATION_ERROR);
        return question.getId();
    }

    /**
     * 根据题目 ID 删除题目
     *
     * @param questionId 题目 ID
     * @param user       当前登录用户
     * @return 是否删除成功
     */
    @Override
    public boolean deleteQuestionById(Long questionId, User user) {
        // 参数校验
        if (questionId == null || questionId <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        // 查询题目是否存在
        Question question = getById(questionId);
        if (question == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
        }
        // 权限校验：只有题目创建者或管理员可以删除题目
        if (!question.getUserId().equals(user.getId()) && !userService.isAdmin(user)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
        // 执行删除操作
        return removeById(questionId);
    }

    @Override
    public boolean updateQuestion(Question updateQuestion, User user) {
        // 参数校验
        if (updateQuestion == null || updateQuestion.getId() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        // 查询题目是否存在
        Question question = this.getById(updateQuestion.getId());
        ThrowUtils.throwIf(ObjectUtils.isEmpty(question), ErrorCode.NOT_FOUND_ERROR);
        if (!question.getUserId().equals(user.getId()) && !userService.isAdmin(user)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
        // 格式转换
        String tags = updateQuestion.getTags();
        String judgeConfig = updateQuestion.getJudgeConfig();
        String judgeCase = updateQuestion.getJudgeCase();
        if (StringUtils.isNotBlank(tags)) {
            updateQuestion.setTags(GSON.toJson(tags));
        }
        if (StringUtils.isNotBlank(judgeConfig)) {
            updateQuestion.setJudgeConfig(GSON.toJson(judgeConfig));
        }
        if (StringUtils.isNotBlank(judgeCase)) {
            updateQuestion.setJudgeCase(GSON.toJson(judgeCase));
        }
        question.setTitle(updateQuestion.getTitle());
        question.setContent(updateQuestion.getContent());
        question.setTags(updateQuestion.getTags());
        question.setAnswer(updateQuestion.getAnswer());
        question.setJudgeConfig(updateQuestion.getJudgeConfig());
        question.setJudgeCase(updateQuestion.getJudgeCase());
        question.setDifficulty(updateQuestion.getDifficulty());
        validQuestion(question, false);
        boolean result = updateById(question);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        return result;
    }

    @Override
    public boolean updateQuestion(QuestionUpdateRequest questionUpdateRequest, User user) {
        // 参数校验
        if (questionUpdateRequest == null || questionUpdateRequest.getId() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        // 查询题目是否存在
        Question question = this.getById(questionUpdateRequest.getId());
        ThrowUtils.throwIf(ObjectUtils.isEmpty(question), ErrorCode.NOT_FOUND_ERROR);
        if (!question.getUserId().equals(user.getId()) && !userService.isAdmin(user)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
        // 格式转换
        List<String> tags = questionUpdateRequest.getTags();
        JudgeConfig judgeConfig = questionUpdateRequest.getJudgeConfig();
        List<JudgeCase> judgeCase = questionUpdateRequest.getJudgeCase();
        if (tags != null) {
            question.setTags(GSON.toJson(tags));
        }
        if (judgeConfig != null) {
            question.setJudgeConfig(GSON.toJson(judgeConfig));
        }
        if (judgeCase != null) {
            question.setJudgeCase(GSON.toJson(judgeCase));
        }
        question.setTitle(questionUpdateRequest.getTitle());
        question.setContent(questionUpdateRequest.getContent());
        question.setAnswer(questionUpdateRequest.getAnswer());
        question.setDifficulty(questionUpdateRequest.getDifficulty());
        validQuestion(question, false);
        boolean result = updateById(question);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        return result;
    }


    @Override
    public Question getQuestionById(Long questionId) {
        if (questionId == null || questionId <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        return getById(questionId);
    }
}




