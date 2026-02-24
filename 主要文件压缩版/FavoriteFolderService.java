package com.examwall.backend.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.examwall.backend.entity.FavoriteFolder;

public interface FavoriteFolderService extends IService<FavoriteFolder> {
    // 如果后续有复杂的业务逻辑（比如递归删除文件夹下的收藏），可以在这里定义方法
}