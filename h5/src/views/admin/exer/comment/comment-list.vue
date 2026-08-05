<template>
    <div class="comment-list">
        <div class="comment-list__head">
            <el-form :model="queryForm" :inline="true" size="large" class="query">
                <el-form-item label="">
                    <el-input v-model="queryForm.userName" placeholder="请输入评论人" />
                </el-form-item>
                <el-form-item label="">
                    <el-input v-model="queryForm.content" placeholder="请输入评论内容" />
                </el-form-item>
                <el-form-item label="">
                    <el-input v-model="queryForm.questionTitle" placeholder="请输入题干" />
                </el-form-item>
                <el-form-item>
                    <el-button type="primary" class="query__btn" @click="query">查询</el-button>
                </el-form-item>
            </el-form>
        </div>
        <div class="comment-list__main">
            <el-table :data="listpage.list" size="large" row-key="id" height="calc(100vh - 320px)" class="table">
                <el-table-column type="expand">
                    <template #default="scope">
                        <div class="table__expand">
                            <div class="table__expand-item">
                                <span class="table__expand-label">试题题干：</span>
                                <span>{{ scope.row.questionTitle }}</span>
                            </div>
                            <div class="table__expand-item">
                                <span class="table__expand-label">评论内容：</span>
                                <span v-if="scope.row.replyUserName" class="table__reply">回复
                                    @{{ scope.row.replyUserName }}：</span>
                                <span>{{ scope.row.content }}</span>
                            </div>
                        </div>
                    </template>
                </el-table-column>
                <el-table-column prop="questionTitle" label="试题题干" align="center" min-width="260">
                    <template #default="scope">
                        <span class="table__ellipsis">{{ scope.row.questionTitle }}</span>
                    </template>
                </el-table-column>
                <el-table-column prop="content" label="评论内容" align="center" min-width="260">
                    <template #default="scope">
                        <span class="table__ellipsis">
                            <span v-if="scope.row.replyUserName" class="table__reply">回复
                                @{{ scope.row.replyUserName }}：</span>
                            <span>{{ scope.row.content }}</span>
                        </span>
                    </template>
                </el-table-column>
                <el-table-column prop="userName" label="评论人" align="center" width="" />
                <el-table-column prop="likeNum" label="点赞数" align="center" width="" />
                <el-table-column prop="createTime" label="评论时间" align="center" width="180" />
                <el-table-column prop="" label="操作" align="center" width="">
                    <template #default="scope">
                        <el-tooltip effect="dark" :content="delConfirmId === scope.row.id ? '再次点击确认删除' : '删除'">
                            <span class="iconfont icon-shanchu table__btn table__btn--warn"
                                :class="{ 'table__btn--confirm': delConfirmId === scope.row.id }"
                                @click="del(scope.row)"></span>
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
<script setup lang="ts">
import { commentListpage, commentDel } from '@/api/exam/comment'
import type { Listpage } from '@/ts/common/listpage'
import { ElMessage } from 'element-plus'
import { onMounted, reactive, ref } from 'vue'

/************************变量定义相关***********************/
const queryForm = reactive({// 查询表单
    userName: '',
    content: '',
    questionTitle: '',
})
const listpage = reactive<Listpage>({// 分页列表
    curPage: 1,
    pageSize: 10,
    total: 0,
    list: [],
})
const delConfirmId = ref<number | null>(null) // 删除二次确认的评论ID
const delLoading = ref(false) // 删除中（防重复点击）

/************************组件生命周期相关*********************/
onMounted(() => {
    query()
})

/************************事件相关*****************************/
// 查询
async function query() {
    delConfirmId.value = null
    const { data: { code, data } } = await commentListpage({
        ...queryForm,
        curPage: listpage.curPage,
        pageSize: listpage.pageSize,
    })

    if (code !== 200) {
        return
    }

    listpage.list = data.list
    listpage.total = data.total
}

// 删除（两次点击确认）
async function del(row: any) {
    if (delConfirmId.value !== row.id) {
        delConfirmId.value = row.id
        return
    }

    if (delLoading.value) {// 防重复点击
        return
    }

    delLoading.value = true
    try {
        const { data: { code } } = await commentDel({ id: row.id })
        if (code !== 200) {
            return
        }

        await query()
    } finally {
        delLoading.value = false
        delConfirmId.value = null
    }
}
</script>
<style lang="scss" scoped>
.comment-list {
    flex: 1;
    display: flex;
    flex-direction: column;
    padding: 30px 30px 30px 30px;

    .comment-list__head {
        display: flex;
        justify-content: flex-end;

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

    .comment-list__main {
        flex: 1;
        display: flex;
        flex-direction: column;
        align-items: center;
        justify-content: space-between;

        .table {

            .table__reply {
                color: #8F939C;
            }

            .table__ellipsis {
                display: block;
                overflow: hidden;
                text-overflow: ellipsis;
                white-space: nowrap;
                word-break: break-all;
            }

            .table__expand {
                padding: 16px 20px;
                line-height: 1.8;
                word-break: break-all;

                .table__expand-item {
                    margin-bottom: 10px;

                    &:last-child {
                        margin-bottom: 0;
                    }
                }

                .table__expand-label {
                    color: #8F939C;
                    font-weight: bold;
                }
            }

            .table__btn {
                color: #409EFF;
                cursor: pointer;
            }

            .table__btn--warn {
                color: #FF5D15;
            }

            .table__btn--confirm {
                font-size: 20px;
            }

            :deep(.el-table__inner-wrapper) {
                &::before {
                    height: 0px;
                }
            }
        }

        :deep(.pagination) {
            margin-top: 20px;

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
