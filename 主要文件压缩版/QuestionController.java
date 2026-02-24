package com.examwall.backend.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.examwall.backend.common.Result;
import com.examwall.backend.entity.Question;
import com.examwall.backend.service.QuestionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/question")
public class QuestionController {

    @Autowired
    private QuestionService questionService;

    // 原有的根据章节获取题目接口
    @GetMapping("/list/{categoryId}")
    public Result<List<Question>> getListByCategory(@PathVariable Long categoryId) {
        return Result.success(questionService.list(new QueryWrapper<Question>().eq("category_id", categoryId)));
    }

    // ================= 新增：管理员专用接口 =================

    /**
     * 获取全部题目（管理员用）
     */
    @GetMapping("/all")
    public Result<List<Question>> getAllQuestions() {
        // 修改：改为升序 (Asc)，让先录入的在前面，后录入的在后面
        return Result.success(questionService.list(new QueryWrapper<Question>().orderByAsc("id")));
    }

    /**
     * 新增或更新题目
     */
    @PostMapping("/save")
    public Result<String> saveQuestion(@RequestBody Question question) {
        questionService.saveOrUpdate(question);
        return Result.success("题目保存成功");
    }

    /**
     * 删除题目
     */
    @DeleteMapping("/delete/{id}")
    public Result<String> deleteQuestion(@PathVariable Long id) {
        questionService.removeById(id);
        return Result.success("题目删除成功");
    }

    @PostMapping("/import")
    public Result<String> importQuestions(@RequestParam("file") MultipartFile file) {
        try (BufferedReader br = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            boolean isFirstLine = true;
            List<Question> questions = new ArrayList<>();

            while ((line = br.readLine()) != null) {
                if (isFirstLine) { isFirstLine = false; continue; } // 跳过表头

                String[] cols = line.split(",", -1);
                if (cols.length < 9) continue; // 数据不完整则跳过

                Question q = new Question();
                try {
                    q.setCategoryId(Long.parseLong(cols[0].trim()));
                    q.setType(Integer.parseInt(cols[1].trim()));
                    q.setContent(cols[2].trim());
                    q.setOptionA(cols[3].trim());
                    q.setOptionB(cols[4].trim());
                    q.setOptionC(cols[5].trim());
                    q.setOptionD(cols[6].trim());
                    q.setAnswer(cols[7].trim());
                    q.setExplanation(cols[8].trim());

                    // ================= 新增：解析第 10 和 11 列视频数据 =================
                    if (cols.length >= 11) {
                        q.setVideoUrl(cols[9].trim());
                        String timestampStr = cols[10].trim();
                        if (!timestampStr.isEmpty()) {
                            q.setVideoTimestamp(Integer.parseInt(timestampStr));
                        }
                    }
                    // ===================================================================

                    questions.add(q);
                } catch (NumberFormatException e) {
                    continue;
                }
            }

            if (!questions.isEmpty()) {
                questionService.saveBatch(questions);
                return Result.success("成功导入 " + questions.size() + " 道题目");
            }
            return Result.error("未解析到有效题目数据");

        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("导入失败: 解析文件异常");
        }
    }

    /**
     * 新增：支持分页与关键字搜索的题目查询接口
     */
    @GetMapping("/page")
    public Result<Page<Question>> getQuestionPage(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String keyword) {

        Page<Question> page = new Page<>(current, size);
        QueryWrapper<Question> qw = new QueryWrapper<>();

        // 按章节筛选
        if (categoryId != null) {
            qw.eq("category_id", categoryId);
        }

        // 关键字模糊搜索（匹配题目正文或解析）
        if (StringUtils.hasText(keyword)) {
            qw.and(wrapper -> wrapper.like("content", keyword).or().like("explanation", keyword));
        }

        // 修改核心：按 ID 升序排列 (orderByAsc)，先录入的旧题目在前，新添加的题目顺延在最后面
        qw.orderByAsc("id");

        return Result.success(questionService.page(page, qw));
    }
}