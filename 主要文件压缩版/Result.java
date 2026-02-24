package com.examwall.backend.common;

import lombok.Data;

@Data
public class Result<T> {
    private Integer code; // 状态码：200表示成功，500表示失败
    private String message; // 提示信息
    private T data; // 真正要返回的数据

    // 成功时的快捷方法
    public static <T> Result<T> success(T data) {
        Result<T> result = new Result<>();
        result.setCode(200);
        result.setMessage("操作成功");
        result.setData(data);
        return result;
    }

    public static <T> Result<T> success() {
        return success(null);
    }

    // 失败时的快捷方法
    public static <T> Result<T> error(String message) {
        Result<T> result = new Result<>();
        result.setCode(500);
        result.setMessage(message);
        return result;
    }
}