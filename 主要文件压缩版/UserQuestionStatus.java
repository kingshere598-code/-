package com.examwall.backend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("user_question_status")
public class UserQuestionStatus {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long questionId;

    // 1:已掌握 0:未掌握
    private Integer isMastered;

    // 1:错题 0:非错题
    private Integer isWrong;

    // 1:已收藏 0:未收藏 (之前可能漏了这个)
    private Integer isFavorite;

    // 个人笔记
    private String personalNote;

    // ================= 核心修复：补上这个字段 =================
    // 收藏夹文件夹ID (0或null代表默认文件夹)
    private Long folderId;
    // ========================================================
}