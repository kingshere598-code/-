package com.examwall.backend.service;

import com.examwall.backend.entity.QuestionComment;
import com.examwall.backend.entity.QuestionCorrection;
import java.util.List;

public interface InteractionService {
    List<QuestionComment> getCommentsByQuestionId(Long questionId);
    void addComment(QuestionComment comment);
    void submitCorrection(QuestionCorrection correction);

    // ================= 新增：删除评论的接口声明 =================
    void deleteComment(Long id);
    List<QuestionCorrection> getAllCorrections();
    void resolveCorrection(Long id);
}