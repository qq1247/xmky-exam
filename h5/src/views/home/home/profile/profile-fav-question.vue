<template>
    <div class="profile-fav-question">
        <div class="profile-fav-question__head">
            <div></div>
            <el-form :model="queryForm" :inline="true" size="large" class="query">
                <el-form-item label="">
                    <el-input v-model="queryForm.questionTitle" placeholder="请输入题干" />
                </el-form-item>
                <el-form-item>
                    <el-button type="primary" class="query__btn" @click="query">查询</el-button>
                </el-form-item>
            </el-form>
        </div>
        <div class="profile-fav-question__main">
            <el-table :data="listpage.list" size="large" row-key="id" class="table" height="calc(100vh - 460px)">
                <el-table-column type="expand">
                    <template #default="scope">
                        <div class="question-expand">
                            <xmks-question :type="scope.row.questionDetail.questionType"
                                :title="scope.row.questionDetail.title"
                                :img-ids="scope.row.questionDetail.imgFileIds || []"
                                :video-id="scope.row.questionDetail.videoFileId"
                                :options="scope.row.questionDetail.options || []"
                                :answers="scope.row.questionDetail.answers || []"
                                :mark-type="scope.row.questionDetail.markType" :score="scope.row.questionDetail.score"
                                :analysis="scope.row.questionDetail.analysis" :answer-show="true"
                                :user-answer-show="false" :analysis-show="true" :editable="false" display="paper">
                                <template #title-pre>
                                    {{ ((listpage.curPage - 1) * listpage.pageSize) + scope.$index + 1 }}、</template>
                                <template #foot>
                                    <div class="question__doc">
                                        <div class="question__doc-title">参考资料</div>
                                        <ul v-for="(docSummary, index) in scope.row.questionDetail.docSummaryList"
                                            :key="index">
                                            <li>
                                                {{ docSummary.title }}
                                            </li>
                                            <li v-for="(summary, index) in docSummary.summaryList" :key="index"
                                                v-html="summary">
                                            </li>
                                        </ul>
                                    </div>
                                </template>
                            </xmks-question>
                        </div>
                    </template>
                </el-table-column>
                <el-table-column prop="questionTitle" label="试题题干" align="left" width="760">
                    <template #default="scope">
                        <span
                            style="display: inline-block; width: 100%; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                            {{ escape2Html(scope.row.questionTitle) }}
                        </span>
                    </template>
                </el-table-column>
                <el-table-column prop="favSource" label="收藏来源" align="center" />
                <el-table-column prop="favTime" label="收藏时间" align="center" />
                <el-table-column label="操作" align="center">
                    <template #default="scope">
                        <el-tooltip effect="dark" content="已掌握">
                            <span class="iconfont icon-lianxi-61 table__btn"
                                @click.stop="mastered(scope.row)"></span>
                        </el-tooltip>
                    </template>
                </el-table-column>
            </el-table>
            <el-pagination v-model:current-page="listpage.curPage" v-model:page-size="listpage.pageSize"
                :total="listpage.total" background layout="prev, pager, next" :hide-on-single-page="true" size="large"
                class="pagination" @size-change="query" @current-change="query" @prev-click="query"
                @next-click="query" />
        </div>
    </div>
</template>
<script lang="ts" setup>
import { reactive, onMounted } from 'vue'
import type { Listpage } from '@/ts/common/listpage'
import { myFavQuestionListpage, myFavQuestionDetail, myFavQuestionFav } from '@/api/my/my-fav-question'
import XmksQuestion from '@/components/question/xmks-question.vue'
import { escape2Html } from '@/util/htmlUtil'

/************************变量定义相关***********************/
const queryForm = reactive({
    questionTitle: '',
})
const listpage = reactive<Listpage>({
    curPage: 1,
    pageSize: 5,
    total: 0,
    list: [],
})


/************************组件生命周期相关*********************/
onMounted(() => {
    query()
})


async function query() {
    const { data: { code, data } } = await myFavQuestionListpage({
        ...queryForm,
        curPage: listpage.curPage,
        pageSize: listpage.pageSize,
    })

    if (code !== 200) {
        return
    }

    // 遍历每一条记录,加载试题详情
    const listWithDetails = await Promise.all(data.list.map(async (myFavQuestion: any) => {
        const { data: { code: detailCode, data: detailData } } = await myFavQuestionDetail({ questionId: myFavQuestion.questionId })
        return {
            ...myFavQuestion,
            questionDetail: detailCode === 200 ? detailData : null,
        }
    }))

    listpage.list = listWithDetails
    listpage.total = data.total
}

// 已掌握
async function mastered(row: any) {
    const { data: { code } } = await myFavQuestionFav({ exerId: null, questionId: row.questionId })
    if (code !== 200) {
        return
    }
    query()
}

</script>
<style lang="scss" scoped>
.profile-fav-question {
    flex: 1;
    display: flex;
    flex-direction: column;
    padding: 30px 30px 30px 30px;

    .profile-fav-question__head {
        display: flex;
        justify-content: space-between;

        .query {
            .el-form-item {
                &:last-child {
                    margin-right: 0px;
                }

                .query__btn {
                    height: 40px;
                    padding: 0px 30px;
                    border-radius: 6px;
                    border: 0px;
                    color: #FFFFFF;
                    font-size: 16px;
                    background-image: linear-gradient(to right, #04C7F2, #259FF8);
                }
            }
        }
    }

    .profile-fav-question__main {
        flex: 1;
        display: flex;
        flex-direction: column;
        align-items: center;
        justify-content: space-between;

        .table {

            .table__btn {
                color: #409EFF;
                cursor: pointer;
                font-size: 20px;

                &:hover {
                    opacity: 0.7;
                }
            }

            :deep(.el-table__inner-wrapper) {
                &::before {
                    height: 0px;
                }
            }

            // 展开行的样式
            :deep(.el-table__expand-column) {
                width: 40px;
            }

            .question-expand {
                padding: 0px 20px;

                .question__doc {
                    display: flex;
                    flex-direction: column;
                    min-height: 50px;
                    margin-top: 20px;
                    padding: 10px 20px 5px 20px;
                    position: relative;
                    border: 1px solid #E5E5E5;

                    .question__doc-title {
                        position: absolute;
                        left: 15px;
                        top: -8px;
                        padding: 0px 10px;
                        background-color: #FFFFFF;
                        font-size: 14px;
                        color: #999999;
                    }
                }
            }
        }

        :deep(.pagination) {

            .btn-prev,
            .btn-next {
                width: 38px;
                height: 38px;

                .el-icon {
                    font-size: 20px;
                }
            }

            .el-pager {
                li {
                    width: 38px;
                    height: 38px;
                    border-radius: 4px 4px 4px 4px;
                    font-size: 16px;

                    &.is-active {
                        background-image: linear-gradient(to right, #04C7F2, #259FF8);
                    }
                }
            }

        }
    }
}
</style>
