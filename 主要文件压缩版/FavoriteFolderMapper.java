package com.examwall.backend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.examwall.backend.entity.FavoriteFolder;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface FavoriteFolderMapper extends BaseMapper<FavoriteFolder> {
    // MyBatis-Plus 已内置基础 CRUD，无需手写 SQL
}