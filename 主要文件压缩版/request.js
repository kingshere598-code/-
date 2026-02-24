import axios from 'axios'
import { message } from 'ant-design-vue'

const request = axios.create({
    baseURL: 'http://localhost:8080', // 确保是你的后端地址
    timeout: 10000
})

// 核心修复：请求拦截器，在每次请求头里带上 JWT Token
request.interceptors.request.use(config => {
    const token = localStorage.getItem('accessToken');
    if (token) {
        // 企业级规范格式：Bearer + 空格 + Token
        config.headers['Authorization'] = 'Bearer ' + token;
    }
    return config;
}, error => {
    return Promise.reject(error);
});

// 响应拦截器
request.interceptors.response.use(response => {
    let res = response.data;
    if (typeof res === 'string') { res = res ? JSON.parse(res) : res; }
    
    if (res.code === '200' || res.code === 200) {
        return res.data;
    } else {
        message.error(res.msg || '请求失败');
        return Promise.reject(res.msg);
    }
}, error => {
    // 拦截 401 和 403 (未登录、无权限或 Token 失效)
    if (error.response && (error.response.status === 401 || error.response.status === 403)) {
        message.error('登录状态已过期或无权限，请重新登录！');
        localStorage.removeItem('user');
        localStorage.removeItem('accessToken');
        localStorage.removeItem('refreshToken');
        setTimeout(() => { window.location.href = '/'; }, 1000); // 踢回首页
    } else {
        message.error(error.message || '网络异常');
    }
    return Promise.reject(error);
});

export default request;