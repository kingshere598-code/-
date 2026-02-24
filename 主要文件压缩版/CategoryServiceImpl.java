package com.examwall.backend.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.examwall.backend.entity.Category;
import com.examwall.backend.mapper.CategoryMapper;
import com.examwall.backend.service.CategoryService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service // 告诉 Spring 这是一个 Service 组件
public class CategoryServiceImpl extends ServiceImpl<CategoryMapper, Category> implements CategoryService {

    @Override
    public List<Category> getCategoryTree() {
        // 1. 查出数据库里所有的章节
        List<Category> allCategories = this.list();

        // 2. 过滤出所有的顶级节点（即 parentId 为 0 的节点），并为它们找子节点
        return allCategories.stream()
                .filter(category -> category.getParentId() == 0)
                .peek(category -> category.setChildren(getChildren(category, allCategories)))
                .collect(Collectors.toList());
    }

    // 递归查找子节点的方法
    private List<Category> getChildren(Category root, List<Category> all) {
        return all.stream()
                .filter(category -> category.getParentId().equals(root.getId()))
                .peek(category -> category.setChildren(getChildren(category, all)))
                .collect(Collectors.toList());
    }
}