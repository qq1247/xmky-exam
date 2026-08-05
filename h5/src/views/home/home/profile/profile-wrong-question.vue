<template>
    <div class="profile-wrong-question">
        <div class="profile-wrong-question__head">
            <div></div>
            <el-form :model="queryForm" :inline="true" size="large" class="query">
                <el-form-item label="">
                    <el-input v-model="queryForm.questionTitle" placeholder="请输入题干" />
                </el-form-item>
                <el-form-item label="">
                    <el-select v-model="queryForm.state" clearable placeholder="是否掌握" style="width: 194px;">
                        <el-option v-for="dict in dictStore.getList('STATE_YN')" :key="dict.dictKey"
                            :label="dict.dictValue" :value="parseInt(dict.dictKey)" />
                    </el-select>
                </el-form-item>
                <el-form-item>
                    <el-button type="primary" class="query__btn" @click="query">查询</el-button>
                </el-form-item>
            </el-form>
        </div>
        <div class="profile-wrong-question__main">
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
                <el-table-column prop="questionTitle" label="试题题干" align="left" width="340">
                    <template #default="scope">
                        <span
                            style="display: inline-block; width: 100%; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                            {{ escape2Html(scope.row.questionTitle) }}
                        </span>
                    </template>
                </el-table-column>
                <el-table-column prop="wrongNum" label="答错次数" align="center" />
                <el-table-column prop="firstWrongSource" label="首次来源" align="center" />
                <el-table-column prop="firstWrongTime" label="答错时间" align="center" />
                <el-table-column prop="lastWrongSource" label="最近来源" align="center" />
                <el-table-column prop="lastWrongTime" label="答错时间" align="center" />
                <el-table-column prop="state" label="是否掌握" align="center">
                    <template #default="scope">
                        {{ dictStore.getValue('STATE_YN', scope.row.state) }}
                    </template>
                </el-table-column>
                <el-table-column label="操作" align="center">
                    <template #default="scope">
                        <el-tooltip effect="dark" content="已掌握">
                            <span class="iconfont icon-lianxi-61 table__btn" v-if="scope.row.state == 2"
                                @click.stop="markAsMastered(scope.row)"></span>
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
import { myWrongQuestionListpage, myWrongQuestionDetail, myWrongQuestionMastered } from '@/api/my/my-wrong-question'
import { useDictStore } from '@/stores/dict'
import XmksQuestion from '@/components/question/xmks-question.vue'
import { escape2Html } from '@/util/htmlUtil'

/************************变量定义相关***********************/
const queryForm = reactive({
    questionTitle: '',
    state: null,
})
const listpage = reactive<Listpage>({
    curPage: 1,
    pageSize: 5,
    total: 0,
    list: [],
})
const dictStore = useDictStore()


/************************组件生命周期相关*********************/
onMounted(() => {
    query()
})


async function query() {
    const { data: { code, data } } = await myWrongQuestionListpage({
        ...queryForm,
        curPage: listpage.curPage,
        pageSize: listpage.pageSize,
    })

    if (code !== 200) {
        return
    }

    // 遍历每一条记录,加载错题详情
    const listWithDetails = await Promise.all(data.list.map(async (myWrongQuestion: any) => {
        console.log(myWrongQuestion, 666)
        const { data: { code: detailCode, data: detailData } } = await myWrongQuestionDetail({ questionId: myWrongQuestion.questionId })
        return {
            ...myWrongQuestion,
            questionDetail: detailCode === 200 ? detailData : null,
        }
    }))

    listpage.list = listWithDetails
    listpage.total = data.total
}

// 已掌握
async function markAsMastered(row: any) {
    const { data: { code } } = await myWrongQuestionMastered({ questionId: row.questionId })
    if (code !== 200) {
        return
    }
    query()
}

</script>
<style lang="scss" scoped>
.profile-wrong-question {
    flex: 1;
    display: flex;
    flex-direction: column;
    padding: 30px 30px 30px 30px;

    .profile-wrong-question__head {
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

    .profile-wrong-question__main {
        flex: 1;
        display: flex;
        flex-direction: column;
        align-items: center;
        justify-content: space-between;

        .table {

            .table__btn {
                color: #409EFF;
                cursor: pointer;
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

                // background-color: #F5F7FA;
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
