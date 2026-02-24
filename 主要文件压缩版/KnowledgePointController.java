package com.examwall.backend.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.examwall.backend.common.Result;
import com.examwall.backend.entity.KnowledgePoint;
import com.examwall.backend.service.KnowledgePointService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/knowledge")
public class KnowledgePointController {

    @Autowired
    private KnowledgePointService knowledgeService;

    @GetMapping("/list/{categoryId}")
    public Result<List<KnowledgePoint>> getList(@PathVariable Long categoryId) {
        return Result.success(knowledgeService.list(new QueryWrapper<KnowledgePoint>().eq("category_id", categoryId)));
    }

    @PostMapping("/save")
    public Result<String> save(@RequestBody KnowledgePoint kp) {
        knowledgeService.saveOrUpdate(kp);
        return Result.success("知识点保存成功");
    }

    @DeleteMapping("/delete/{id}")
    public Result<String> delete(@PathVariable Long id) {
        knowledgeService.removeById(id);
        return Result.success("删除成功");
    }
}