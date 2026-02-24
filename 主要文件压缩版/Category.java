package com.examwall.backend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.util.List;

@Data
@TableName("category")
public class Category {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long parentId;
    private String name;
    private Integer sort;

    // 下面是新增的字段，用来存放子节点
    // @TableField(exist = false) 表示这个字段在数据库表里不存在，只是我们在代码里组装数据用的
    @TableField(exist = false)
    private List<Category> children;
}