import request from '@/request'
import type { AxiosRequestConfig } from 'axios';

export function examListpage(parm: object) {
    return request.post('/exam/listpage', parm);
}
export function examAdd(parm: object) {
    return request.post('/exam/add', parm);
}
export function examEdit(parm: object) {
    return request.post('/exam/edit', parm);
}
export function examDel(parm: object) {
    return request.post('/exam/del', parm);
}
export function examGet(parm: object) {
    return request.post('/exam/get', parm);
}
export function examCopy(parm: object) {
    return request.post('/exam/copy', parm);
}
export function examPublish(data?: object | string, config?: AxiosRequestConfig<object> | undefined) {
    return request.post('/exam/publish', data, config);
}
export function examPause(parm: object) {
    return request.post('/exam/pause', parm);
}
export function examTime(parm: object) {
    return request.post('/exam/time', parm);
}
export function examScore(parm: object) {
    return request.post('/exam/score', parm);
}
export function examRank(parm: object) {
    return request.post('/exam/rank', parm);
}
export function examMarkUserList(parm: object) {
    return request.post('/exam/mark-user-list', parm);
}
export function examAssist(parm: object) {
    return request.post('/exam/assist', parm);
}
export function examPreviewPaper(data?: object | string, config?: AxiosRequestConfig<object> | undefined) {
    return request.post('/exam/preview-paper', data, config);
}
export function examPaper(parm: object) {
    return request.post('/exam/paper', parm);
}
export function examUserAdd(parm: object) {
    return request.post('/exam/user-add', parm);
}
export function examExamGet(parm: object) {
    return request.post('/exam/exam-get', parm);
}
export function examUser(parm: object) {
    return request.post('/exam/user', parm);
}