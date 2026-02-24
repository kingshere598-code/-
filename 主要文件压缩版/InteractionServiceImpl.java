package com.examwall.backend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.examwall.backend.entity.QuestionComment;
import com.examwall.backend.entity.QuestionCorrection;
import com.examwall.backend.mapper.QuestionCommentMapper;
import com.examwall.backend.mapper.QuestionCorrectionMapper;
import com.examwall.backend.service.InteractionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class InteractionServiceImpl implements InteractionService {

    // 注入的是小写的 commentMapper 实例
    @Autowired
    private QuestionCommentMapper commentMapper;

    @Autowired
    private QuestionCorrectionMapper correctionMapper;

    @Override
    public List<QuestionComment> getCommentsByQuestionId(Long questionId) {
        return commentMapper.selectList(new QueryWrapper<QuestionComment>().eq("question_id", questionId).orderByDesc("create_time"));
    }

    @Override
    public void addComment(QuestionComment comment) {
        commentMapper.insert(comment);
    }

    @Override
    public void submitCorrection(QuestionCorrection correction) {
        correctionMapper.insert(correction);
    }

    @Override
    public void deleteComment(Long id) {
        // 核心修复：使用小写的实例变量 commentMapper 来调用删除方法
        commentMapper.deleteById(id);
    }
    @Override
    public List<QuestionCorrection> getAllCorrections() {
        // 按照 ID 降序排列，最新的反馈在最前面
        return correctionMapper.selectList(new QueryWrapper<QuestionCorrection>().orderByDesc("id"));
    }

    @Override
    public void resolveCorrection(Long id) {
        // 处理完毕后直接删除该反馈记录
        correctionMapper.deleteById(id);
    }
}