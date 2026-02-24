package com.examwall.backend.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.examwall.backend.entity.Category;
import java.util.List;

public interface CategoryService extends IService<Category> {
    // 自定义一个方法：获取树形结构的目录
    List<Category> getCategoryTree();
}