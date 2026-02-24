package com.examwall.backend.controller;

import com.examwall.backend.common.Result;
import com.examwall.backend.entity.Category;
import com.examwall.backend.service.CategoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/category")
public class CategoryController {

    @Autowired
    private CategoryService categoryService;

    // 原有的获取树形结构接口
    @GetMapping("/tree")
    public Result<List<Category>> getTree() {
        // 此处应有您之前写好的构建树形结构的代码
        // 省略具体实现，保持您原有的逻辑不变即可
        return Result.success(categoryService.getCategoryTree());
    }

    // ================= 新增：管理员专用接口 =================

    /**
     * 新增或更新章节
     */
    @PostMapping("/save")
    public Result<String> saveCategory(@RequestBody Category category) {
        // 如果是新增顶级目录，parentId 默认为 0
        if (category.getParentId() == null) {
            category.setParentId(0L);
        }
        categoryService.saveOrUpdate(category);
        return Result.success("章节保存成功");
    }

    /**
     * 删除章节
     */
    @DeleteMapping("/delete/{id}")
    public Result<String> deleteCategory(@PathVariable Long id) {
        categoryService.removeById(id);
        return Result.success("章节删除成功");
    }
}