import axios from 'axios'
import { API_BASE_URL } from './config'
import { clearUser } from './session'

// 创建一个axios对象出来
const request = axios.create({
    baseURL: API_BASE_URL,
    timeout: 5000,
    withCredentials: true
})

// request 拦截器
// 可以自请求发送前对请求做一些处理
// 比如统一加token，对请求参数统一加密
request.interceptors.request.use(config => {
    config.headers['Content-Type'] = 'application/json;charset=utf-8';

    return config
}, error => {
    return Promise.reject(error)
});

// response 拦截器
// 可以在接口响应后统一处理结果
request.interceptors.response.use(
    response => {
        // response.data即为后端返回的Result
        let res = response.data;
        // 兼容服务端返回的字符串数据
        if (typeof res === 'string') {
            res = res ? JSON.parse(res) : res
        }
        if (res && res.code === '-1' && /token|请先登录|未登录/.test(res.msg || '')) {
            clearUser()
            if (window.location.pathname !== '/login') window.location.assign('/login')
        }
        return res;
    },
    error => {
        if (error.response && (error.response.status === 401 || error.response.status === 403)) {
            clearUser()
            if (window.location.pathname !== '/login') window.location.assign('/login')
        }
        return Promise.reject(error)
    }
)


export default request
