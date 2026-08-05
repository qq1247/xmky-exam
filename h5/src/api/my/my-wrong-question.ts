import request from '@/request'

export function myWrongQuestionListpage(parm: object) {
    return request.post('/my-wrong-question/listpage', parm);
}

export function myWrongQuestionDetail(parm: object) {
    return request.post('/my-wrong-question/question', parm);
}

export function myWrongQuestionMastered(parm: object) {
    return request.post('/my-wrong-question/mastered', parm);
}
