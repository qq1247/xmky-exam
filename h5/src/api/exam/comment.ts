import request from '@/request'

export function commentListpage(parm: object) {
    return request.post('/comment/listpage', parm);
}
export function commentDel(parm: object) {
    return request.post('/comment/del', parm);
}
