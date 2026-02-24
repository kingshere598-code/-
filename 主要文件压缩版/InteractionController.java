package com.examwall.backend.controller;

import com.examwall.backend.common.Result;
import com.examwall.backend.entity.QuestionComment;
import com.examwall.backend.entity.QuestionCorrection;
import com.examwall.backend.service.InteractionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/interaction")
public class InteractionController {

    @Autowired
    private InteractionService interactionService;

    // 1. 获取某题的所有评论
    @GetMapping("/comments/{questionId}")
    public Result<List<QuestionComment>> getComments(@PathVariable Long questionId) {
        return Result.success(interactionService.getCommentsByQuestionId(questionId));
    }

    // 2. 发表评论
    @PostMapping("/comment")
    public Result<String> addComment(@RequestBody QuestionComment comment) {
        interactionService.addComment(comment);
        return Result.success("评论发表成功");
    }

    // ================= 核心修复：找回丢失的用户提交纠错接口 =================
    @PostMapping("/correct")
    public Result<String> submitCorrection(@RequestBody QuestionCorrection correction) {
        interactionService.submitCorrection(correction);
        return Result.success("感谢反馈，管理员会火速处理");
    }
    // ======================================================================

    // 4. 管理员获取所有纠错反馈
    @GetMapping("/corrections")
    public Result<List<QuestionCorrection>> getAllCorrections() {
        return Result.success(interactionService.getAllCorrections());
    }

    // 5. 管理员标记纠错为已处理（删除记录）
    @DeleteMapping("/correction/{id}")
    public Result<String> resolveCorrection(@PathVariable Long id) {
        interactionService.resolveCorrection(id);
        return Result.success("反馈已处理");
    }

    // 6. 删除评论
    @DeleteMapping("/comment/{id}")
    public Result<String> deleteComment(@PathVariable Long id) {
        interactionService.deleteComment(id);
        return Result.success("删除成功");
    }
}