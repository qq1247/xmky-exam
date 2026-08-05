import request from '@/request'

export function myFavQuestionListpage(parm: object) {
    return request.post('/my-fav-question/listpage', parm);
}

export function myFavQuestionDetail(parm: object) {
    return request.post('/my-fav-question/question', parm);
}

export function myFavQuestionFav(parm: object) {
    return request.post('/my-fav-question/fav', parm);
}
