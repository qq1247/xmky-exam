<template>
    <xmks-watermark v-if="sxes.includes(5)"
        :lines="[paperName, `${userStore.name}${loginName ? '(' + loginName + ')' : ''}`]"></xmks-watermark>
    <div v-loading="load.loading" :element-loading-text="load.text"
        element-loading-background="rgba(122, 122, 122, 0.8)" class="preview-paper">
        <div class="preview-paper__main">
            <div class="paper-toolbar">
                <el-alert v-if="genType === 2" type="warning" :closable="false" class="paper-toolbar__alert">
                    试题由系统按规则从题库随机抽取，预览仅为其中一种可能的组卷结果
                </el-alert>
                <el-button type='' class="paper-toolbar__btn"
                    :class="{ 'paper-toolbar__btn--active': toolbars.answerShow }"
                    @click="toolbars.answerShow = !toolbars.answerShow">
                    <span class="iconfont icon-icon-03 paper-toolbar__btn-icon"></span>
                    <span class="paper-toolbar__btn-txt">{{ toolbars.answerShow ? '隐藏标准答案' : '显示标准答案' }}</span>
                </el-button>
                <el-button type='' class="paper-toolbar__btn"
                    :class="{ 'paper-toolbar__btn--active': toolbars.analysisShow }"
                    @click="toolbars.analysisShow = !toolbars.analysisShow">
                    <span class="iconfont icon-icon-06 paper-toolbar__btn-icon"></span>
                    <span class="paper-toolbar__btn-txt">{{ toolbars.analysisShow ? '隐藏解析' : '显示解析' }}</span>
                </el-button>
            </div>
            <div class="paper__wrap">
                <div class="answer-sheet">
                    <el-divider class="answer-sheet_title">
                        答题卡
                    </el-divider>
                    <el-scrollbar height="calc(100vh - 300px)" class="answer-sheet__wrap">
                        <div class="answer-sheet">
                            <template v-for="(examQuestion, index) in examQuestions" :key="index">
                                <div v-if="examQuestion.type === 1" @click="scrollView(index)"
                                    class="answer-sheet__chapter">
                                    {{ examQuestion.chapterName }}
                                </div>
                                <div v-else @click="scrollView(index)" class="answer-sheet__question">
                                    {{ examQuestion.no }}
                                </div>
                            </template>
                        </div>
                    </el-scrollbar>
                </div>
                <el-scrollbar height="calc(100vh - 155px)" class="paper">
                    <div class="total-score">
                        <div class="total-score__inner">
                            <span class="total-score__value">{{ totalScore }}</span>
                            <span class="total-score__unit">分</span>
                        </div>
                        <span class="iconfont icon-defen total-score__icon"></span>
                    </div>
                    <div class="paper__name">{{ paperName }}</div>
                    <template v-for="(examQuestion, index) in examQuestions" :key="index">
                        <div v-if="examQuestion.type === 1" :id="`q${index}`" class="paper-chapter">
                            <span class="paper-chapter__name">{{ examQuestion.chapterName }}</span>
                            <span v-if="examQuestion.chapterTxt" class="paper-chapter__desc">
                                {{ examQuestion.chapterTxt }}
                            </span>
                        </div>
                        <xmks-question v-else :id="`q${index}`" :type="examQuestion.questionType as number"
                            :title="examQuestion.title as string" :img-ids="examQuestion.imgFileIds"
                            :video-id="examQuestion.videoFileId" :options="examQuestion.options"
                            :answers="examQuestion.answers" :markType="examQuestion.markType as number"
                            :score="examQuestion.score as number" :scores="examQuestion.scores"
                            :analysis="examQuestion.analysis" :userAnswers="[]" :userScore="null"
                            :answer-show="toolbars.answerShow" :user-answer-show="false"
                            :analysisShow="toolbars.analysisShow" display="paper" :editable="false" class="_question">
                            <template #title-pre>{{ examQuestion.no }}、</template>
                        </xmks-question>
                    </template>
                </el-scrollbar>
            </div>
        </div>
    </div>
</template>
<script lang="ts" setup>
import { onMounted, reactive, ref } from 'vue'
import XmksQuestion from '@/components/question/xmks-question.vue'
import XmksWatermark from '@/components/xmks-watermark.vue'
import { examPreviewPaper } from '@/api/exam/exam'
import { userGet } from '@/api/base/user'
import { ElMessage } from 'element-plus'
import http from '@/request'
import { useUserStore } from '@/stores/user'

/************************变量定义相关***********************/
const examQuestions = ref<any[]>([])// 试卷
const paperName = ref('')// 试卷名称
const totalScore = ref(0)// 总分
const genType = ref(1)// 组卷方式
const sxes = ref<number[]>([])// 防作弊设置
const logoUrl = ref(`${http.defaults.baseURL}login/logo`)// logo链接
const userStore = useUserStore()// 用户缓存
const loginName = ref('') // 登录账号（水印显示）

const toolbars = reactive({// 工具栏
    answerShow: false,
    analysisShow: false,
})
const load = reactive({// 加载
    loading: false,
    text: '',
})

/************************组件生命周期相关*********************/
onMounted(async () => {
    const cache = sessionStorage.getItem('preview-paper-data')
    if (!cache) {
        ElMessage.error('预览数据不存在，请从考试发布页面打开')
        return
    }

    const params = JSON.parse(cache)
    paperName.value = params.paperName
    totalScore.value = params.totalScore
    genType.value = params.genType
    sxes.value = (params.sxes || []).map((s: any) => Number(s))

    document.title = `${paperName.value} - 试卷预览`
    const favicon = document.querySelector('link[rel="icon"]') as HTMLLinkElement
    if (favicon) {
        favicon.href = logoUrl.value
    }

    userQuery() // 查询登录账号（水印显示）
    await paperQuery(params)
})

/************************事件相关*****************************/
// 用户查询（水印显示登录账号）
async function userQuery() {
    const { data: { data } } = await userGet({})
    loginName.value = data.loginName
}

// 试卷查询
async function paperQuery(params: any) {
    load.text = '正在生成预览试卷...'
    load.loading = true

    try {
        const { data: { code, msg, data } } = await examPreviewPaper(JSON.stringify({
            genType: params.genType,
            sxes: params.sxes,
            examQuestions: params.examQuestions,
            examRules: params.examRules,
        }), { headers: { 'Content-Type': 'application/json' } })

        if (code !== 200) {
            ElMessage.error(msg || '预览失败')
            return
        }

        examQuestions.value = data
    } finally {
        load.loading = false
    }
}

// 滚动预览
function scrollView(index: number) {
    (document.querySelector(`#q${index}`) as HTMLElement).scrollIntoView(true)
}
</script>
<style lang="scss" scoped>
.preview-paper {
    display: flex;
    flex-direction: column;
    width: 1200px;
    margin: 20px auto 20px auto;
    background-color: #ffffff;
    border-radius: 15px 15px 15px 15px;

    .preview-paper__main {
        flex: 1;
        display: flex;
        flex-direction: column;
        margin: 20px 20px 20px 20px;
        border: 1px solid #E5E5E5;

        .paper-toolbar {
            display: flex;
            justify-content: flex-end;
            align-items: center;
            border-bottom: 1px solid #E5E5E5;
            height: 50px;
            padding: 0px 10px;

            .paper-toolbar__alert {
                flex: 1;
                margin-right: 15px;

                :deep(.el-alert__content) {
                    font-size: 13px;
                }
            }

            .paper-toolbar__btn {
                padding: 0px 0px;
                margin: 0px 10px;
                border: 0px;
                position: relative;

                &:hover {
                    color: #999999;
                }

                &::after {
                    content: '';
                    position: absolute;
                    width: 1px;
                    height: 20px;
                    background-color: #CCCCCC;
                    right: -10px;
                    top: 50%;
                    transform: translateY(-50%)
                }

                &:last-child::after {
                    display: none;
                }

                .paper-toolbar__btn-icon {
                    font-size: 16px;
                }

                .paper-toolbar__btn-txt {
                    margin-left: 2px;
                    font-size: 14px;
                    color: #999999;
                    line-height: 45px;
                }

                &.paper-toolbar__btn--active {
                    .paper-toolbar__btn-icon {
                        color: #1EA1EE;
                    }

                    .paper-toolbar__btn-txt {
                        color: #1EA1EE;
                    }
                }
            }
        }

        .paper__wrap {
            display: flex;

            .answer-sheet {
                display: flex;
                flex-direction: column;
                width: 220px;
                border-right: 1px solid #E5E5E5;

                .answer-sheet_title {
                    margin: 40px 0px 10px 0px;

                    .el-divider__text {
                        font-size: 16px;
                        color: #303133;
                    }
                }

                :deep(.answer-sheet__wrap) {
                    .el-scrollbar__view {
                        display: flex;
                        justify-content: center;

                        .answer-sheet {
                            display: flex;
                            flex-direction: row;
                            flex-wrap: wrap;
                            padding: 10px 0px 10px 10px;

                            .answer-sheet__chapter {
                                flex: 1 0 100%;
                                font-size: 14px;
                                color: #303133;
                                margin: 15px 0px 5px 0px;
                                cursor: pointer;
                            }

                            .answer-sheet__question {
                                display: flex;
                                justify-content: center;
                                align-items: center;
                                width: 28px;
                                height: 28px;
                                margin: 5px 5px 5px 0px;
                                border-radius: 6px 6px 6px 6px;
                                font-size: 12px;
                                color: #8F939C;
                                background-color: #F5F5F5;
                                border: 1px solid #CCCCCC;
                                cursor: pointer;
                            }
                        }
                    }
                }
            }

            :deep(.paper) {
                flex: 1;
                margin-top: 20px;

                .el-scrollbar__view {
                    display: flex;
                    flex-direction: column;
                    padding: 10px 10px 10px 10px;
                    position: relative;

                    .paper__name {
                        display: flex;
                        justify-content: center;
                        text-align: center;
                        font-size: 24px;
                        color: #303133;
                        line-height: 45px;
                    }

                    .paper-chapter {
                        display: flex;
                        flex-direction: column;

                        .paper-chapter__name {
                            margin-top: 10px;
                            font-size: 16px;
                            color: #303133;
                            line-height: 30px;
                        }

                        .paper-chapter__desc {
                            margin-top: 5px;
                            font-size: 14px;
                            color: #999999;
                            line-height: 22px;
                        }
                    }

                    ._question {
                        margin-top: 15px;
                    }

                    .total-score {
                        display: flex;
                        flex-direction: column;
                        align-items: center;
                        position: absolute;
                        right: 50px;
                        top: 10px;
                        z-index: 1;

                        .total-score__inner {
                            display: flex;
                            align-items: flex-end;

                            .total-score__value {
                                font-weight: bold;
                                font-size: 36px;
                                color: #FF0000;
                                line-height: 45px;
                            }

                            .total-score__unit {
                                color: #FF0000;
                                font-size: 14px;
                                line-height: 30px;
                            }
                        }

                        .total-score__icon {
                            font-size: 88px;
                            text-align: center;
                            color: #FF0000;
                            line-height: 20px;
                        }
                    }
                }
            }
        }
    }
}
</style>
