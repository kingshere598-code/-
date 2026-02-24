package com.examwall.backend.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

@Data
public class QuestionExcelDTO {
    // 这里的文字必须和 Excel 表头的文字一模一样！
    @ExcelProperty("所属章节ID")
    private Long categoryId;

    @ExcelProperty("题目内容")
    private String content;

    @ExcelProperty("标准答案")
    private String answer;

    @ExcelProperty("详细解析")
    private String explanation;

    @ExcelProperty("视频链接")
    private String videoUrl;

    @ExcelProperty("空降秒数")
    private Integer videoTimestamp;
}