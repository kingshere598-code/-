package com.examwall.backend.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.examwall.backend.common.Result;
import com.examwall.backend.entity.User;
import com.examwall.backend.service.UserService;
import com.examwall.backend.utils.JwtUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/user")
public class UserController {

    @Autowired
    private UserService userService;
    @Autowired
    private JwtUtils jwtUtils;

    @PostMapping("/register")
    public Result<User> register(@RequestBody User user) {
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("username", user.getUsername());
        if (userService.getOne(queryWrapper) != null) {
            return Result.error("该账号已被注册！");
        }

        // 注册时，默认让 昵称 = 登录账号
        if (user.getNickname() == null || user.getNickname().isEmpty()) {
            user.setNickname(user.getUsername());
        }

        user.setRole(0);
        userService.save(user);
        user.setPassword(null);
        return Result.success(user);
    }

    // 修改您的 login 方法，将 User 包装进包含 Token 的 Map 中返回
    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody User user) {
        // （保留您原本的查库校验逻辑）
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("username", user.getUsername()).eq("password", user.getPassword());
        User dbUser = userService.getOne(queryWrapper);
        if (dbUser == null) {
            return Result.error("用户名或密码错误");
        }

        // 核心：签发双 Token
        String accessToken = jwtUtils.generateAccessToken(dbUser.getUsername(), dbUser.getId(), dbUser.getRole());
        String refreshToken = jwtUtils.generateRefreshToken(dbUser.getUsername());

        // 将 User 信息和 Token 一起返回给前端
        Map<String, Object> data = new java.util.HashMap<>();
        data.put("user", dbUser);
        data.put("accessToken", accessToken);
        data.put("refreshToken", refreshToken);

        return Result.success(data);
    }

    /**
     * 核心修复：更安全的用户信息更新
     */
    @PostMapping("/update")
    public Result<User> update(@RequestBody User user) {
        if (user.getId() == null) {
            return Result.error("用户ID不能为空");
        }

        // 【安全拦截】：强制将 username 和 password 设为 null
        // 这样 mybatis-plus 的 updateById 就绝对不会去更新这两个极其敏感的字段！
        user.setUsername(null);
        user.setPassword(null);

        boolean success = userService.updateById(user);

        if (success) {
            // 更新成功后，重新查出最新数据返回给前端
            User updatedUser = userService.getById(user.getId());
            updatedUser.setPassword(null);
            return Result.success(updatedUser);
        } else {
            return Result.error("更新失败，找不到该用户");
        }
    }
    // ================= 管理员专属的用户管理接口 =================

    /**
     * 1. 获取所有用户列表
     */
    @GetMapping("/list")
    public Result<List<User>> getAllUsers() {
        return Result.success(userService.list());
    }

    /**
     * 2. 管理员修改用户信息（最高权限，可改密码和角色）
     */
    @PostMapping("/admin/update")
    public Result<User> adminUpdateUser(@RequestBody User user) {
        // 直接使用 MyBatis-Plus 的 updateById 进行全量更新
        userService.updateById(user);
        return Result.success(user);
    }

    /**
     * 3. 强制删除用户
     */
    @DeleteMapping("/delete/{id}")
    public Result<String> deleteUser(@PathVariable Long id) {
        userService.removeById(id);
        return Result.success("用户删除成功");
    }

}