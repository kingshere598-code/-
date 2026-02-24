package com.examwall.backend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("user") // 对应数据库中的 user 表
public class User {

    @TableId(type = IdType.AUTO) // 告诉 MyBatis-Plus 这是主键，且是自增的
    private Long id;

    private String username;
    private String password;

    private String nickname; // 独立出的昵称字段
    private String avatar;   // 头像 (记得数据库里是 LONGTEXT 类型)
    private String phone;    // 手机号

    private Integer role;    // 角色 (0-普通用户, 1-管理员)
}