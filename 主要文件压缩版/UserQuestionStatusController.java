package com.examwall.backend.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.examwall.backend.common.Result;
import com.examwall.backend.entity.FavoriteFolder;
import com.examwall.backend.entity.Question;
import com.examwall.backend.entity.UserQuestionStatus;
import com.examwall.backend.service.FavoriteFolderService;
import com.examwall.backend.service.QuestionService;
import com.examwall.backend.service.UserQuestionStatusService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/user-question")
public class UserQuestionStatusController {

    @Autowired
    private UserQuestionStatusService statusService; // 核心 Service，变量名为 statusService

    @Autowired
    private QuestionService questionService;

    @Autowired
    private FavoriteFolderService folderService; // 文件夹 Service

    /**
     * 批量获取题目状态（用于前台渲染）
     */
    @GetMapping("/batch-status")
    public Result<List<UserQuestionStatus>> getBatchStatus(@RequestParam Long userId, @RequestParam List<Long> questionIds) {
        if (questionIds.isEmpty()) return Result.success(Collections.emptyList());
        QueryWrapper<UserQuestionStatus> qw = new QueryWrapper<>();
        qw.eq("user_id", userId).in("question_id", questionIds);
        return Result.success(statusService.list(qw));
    }

    /**
     * 获取错题本列表
     */
    @GetMapping("/wrong-list/{userId}")
    public Result<List<Question>> getWrongQuestions(@PathVariable Long userId) {
        QueryWrapper<UserQuestionStatus> qw = new QueryWrapper<>();
        qw.eq("user_id", userId).eq("is_wrong", 1);
        List<UserQuestionStatus> statusList = statusService.list(qw);
        if (statusList.isEmpty()) return Result.success(Collections.emptyList());
        List<Long> qIds = statusList.stream().map(UserQuestionStatus::getQuestionId).collect(Collectors.toList());
        return Result.success((List<Question>) questionService.listByIds(qIds));
    }

    /**
     * 获取收藏夹列表 (支持按文件夹筛选)
     * 合并了旧接口，增加了 folderId 参数支持
     */
    @GetMapping("/favorite-list/{userId}")
    public Result<List<Question>> getFavoriteList(@PathVariable Long userId,
                                                  @RequestParam(required = false, defaultValue = "0") Long folderId) {
        QueryWrapper<UserQuestionStatus> qw = new QueryWrapper<>();
        qw.eq("user_id", userId);

        // 核心逻辑：如果是0，代表查询默认文件夹；如果是具体ID，查具体文件夹
        // 注意：这里假设前端传0代表查看“默认文件夹”内的内容。
        // 如果想要“查看所有收藏”，前端需要传null或者后端逻辑微调，这里按“默认文件夹”处理
        qw.eq("folder_id", folderId);

        // 同时确保是收藏状态
        qw.eq("is_favorite", 1);

        List<UserQuestionStatus> statusList = statusService.list(qw);
        if (statusList.isEmpty()) return Result.success(Collections.emptyList());

        List<Long> qIds = statusList.stream().map(UserQuestionStatus::getQuestionId).collect(Collectors.toList());
        return Result.success((List<Question>) questionService.listByIds(qIds));
    }

    /**
     * 移除状态（移除错题 或 移除收藏）
     */
    @PostMapping("/remove-status")
    public Result<String> removeStatus(@RequestParam Long userId, @RequestParam Long questionId, @RequestParam Integer type) {
        UpdateWrapper<UserQuestionStatus> uw = new UpdateWrapper<>();
        uw.eq("user_id", userId).eq("question_id", questionId);
        if (type == 1) uw.set("is_wrong", 0);
        else if (type == 2) uw.set("is_favorite", 0);
        statusService.update(uw);
        return Result.success("移除成功");
    }

    /**
     * 加入错题本
     */
    @PostMapping("/mark-wrong")
    public Result<String> markAsWrong(@RequestParam Long userId, @RequestParam Long questionId) {
        UserQuestionStatus status = new UserQuestionStatus();
        status.setUserId(userId);
        status.setQuestionId(questionId);
        status.setIsWrong(1);
        statusService.saveOrUpdate(status, new UpdateWrapper<UserQuestionStatus>().eq("user_id", userId).eq("question_id", questionId));
        return Result.success("已成功加入错题本！");
    }

    /**
     * 标记为“不会” (红条)
     */
    @PostMapping("/mark-unknown")
    public Result<String> markUnknown(@RequestParam Long userId, @RequestParam Long questionId) {
        UserQuestionStatus status = new UserQuestionStatus();
        status.setUserId(userId);
        status.setQuestionId(questionId);
        status.setIsWrong(1); // 不会即视为错题/待攻克
        status.setIsMastered(0); // 互斥清理
        statusService.saveOrUpdate(status, new UpdateWrapper<UserQuestionStatus>().eq("user_id", userId).eq("question_id", questionId));
        return Result.success("已标记为不会，加入错题本待攻克");
    }

    /**
     * 标记为“已掌握” (绿条)
     */
    @PostMapping("/mark-mastered")
    public Result<String> markMastered(@RequestParam Long userId, @RequestParam Long questionId) {
        UserQuestionStatus status = new UserQuestionStatus();
        status.setUserId(userId);
        status.setQuestionId(questionId);
        status.setIsMastered(1);
        status.setIsWrong(0); // 互斥清理
        statusService.saveOrUpdate(status, new UpdateWrapper<UserQuestionStatus>().eq("user_id", userId).eq("question_id", questionId));
        return Result.success("太棒了！该知识点已攻克");
    }

    /**
     * 添加收藏 (支持指定文件夹)
     * 替换了旧的 favorite 接口
     */
    @PostMapping("/favorite")
    public Result<String> addFavorite(@RequestParam Long userId,
                                      @RequestParam Long questionId,
                                      @RequestParam(defaultValue = "0") Long folderId) {
        // 先查询是否已存在记录，避免覆盖掉 isWrong 等其他状态
        QueryWrapper<UserQuestionStatus> qw = new QueryWrapper<>();
        qw.eq("user_id", userId).eq("question_id", questionId);
        UserQuestionStatus status = statusService.getOne(qw); // 使用 statusService

        if (status == null) {
            status = new UserQuestionStatus();
            status.setUserId(userId);
            status.setQuestionId(questionId);
            status.setIsWrong(0);
            status.setIsMastered(0);
        }

        status.setIsFavorite(1);      // 标记为收藏
        status.setFolderId(folderId); // 设置文件夹ID

        statusService.saveOrUpdate(status); // 使用 statusService

        return Result.success("收藏成功！");
    }

    /**
     * 保存笔记
     */
    @PostMapping("/save-note")
    public Result<String> saveNote(@RequestParam Long userId, @RequestParam Long questionId, @RequestParam String note) {
        UserQuestionStatus status = new UserQuestionStatus();
        status.setUserId(userId);
        status.setQuestionId(questionId);
        status.setPersonalNote(note);
        statusService.saveOrUpdate(status, new UpdateWrapper<UserQuestionStatus>().eq("user_id", userId).eq("question_id", questionId));
        return Result.success("笔记已同步至云端");
    }

    /**
     * 获取用户学习看板统计数据
     */
    @GetMapping("/stats/{userId}")
    public Result<Map<String, Object>> getUserStats(@PathVariable Long userId) {
        long mastered = statusService.count(new QueryWrapper<UserQuestionStatus>().eq("user_id", userId).eq("is_mastered", 1));
        long wrong = statusService.count(new QueryWrapper<UserQuestionStatus>().eq("user_id", userId).eq("is_wrong", 1));
        long favorite = statusService.count(new QueryWrapper<UserQuestionStatus>().eq("user_id", userId).eq("is_favorite", 1));
        long total = questionService.count();

        Map<String, Object> stats = new HashMap<>();
        stats.put("mastered", mastered);
        stats.put("wrong", wrong);
        stats.put("favorite", favorite);
        stats.put("total", total);
        return Result.success(stats);
    }

    // === 文件夹相关接口 ===

    /**
     * 获取用户的文件夹列表
     */
    @GetMapping("/folder/list/{userId}")
    public Result<List<FavoriteFolder>> getUserFolders(@PathVariable Long userId) {
        return Result.success(folderService.list(new QueryWrapper<FavoriteFolder>().eq("user_id", userId)));
    }

    /**
     * 创建新文件夹
     */
    @PostMapping("/folder/create")
    public Result<String> createFolder(@RequestBody FavoriteFolder folder) {
        folder.setCreateTime(new Date());
        folderService.save(folder);
        return Result.success("文件夹创建成功");
    }
}