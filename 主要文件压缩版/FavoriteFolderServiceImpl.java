package com.examwall.backend.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.examwall.backend.entity.FavoriteFolder;
import com.examwall.backend.mapper.FavoriteFolderMapper;
import com.examwall.backend.service.FavoriteFolderService;
import org.springframework.stereotype.Service;

@Service
public class FavoriteFolderServiceImpl extends ServiceImpl<FavoriteFolderMapper, FavoriteFolder> implements FavoriteFolderService {
    // 继承 ServiceImpl 后，自动拥有 save, update, remove, getOne, list 等所有方法
}