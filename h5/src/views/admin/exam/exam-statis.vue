<template>
    <div class="exam-statis">
        <!-- <div class="exam-statis__head">
        </div> -->
        <el-scrollbar max-height="calc(100vh - 110px)" class="exam-statis__main">
            <div class="statis-data">
                <div class="statis-data__head">考试统计（{{ exam.name }}）</div>
                <div class="statis-data__main">
                    <span v-if="exam.markState !== 3" class="statis-data__msg">考试未结束</span>
                    <div v-if="exam.markState === 3" class="statis-num">
                        <div class="statis-num__head">统计信息</div>
                        <div class="statis-num__main">
                            <div class="statis-num__inner">
                                <span class="statis-num__label statis-num__label--green">应考人数</span>
                                <span class="statis-num__value statis-num__value--green">
                                    {{ statis.userNum }}<span class="statis-num__unit">人</span>
                                </span>
                            </div>
                            <div class="statis-num__inner">
                                <span class="statis-num__label statis-num__label--blue">未考人数</span>
                                <span class="statis-num__value statis-num__value--blue">
                                    {{ statis.missUserNum }}<span class="statis-num__unit">人</span>
                                </span>
                            </div>
                            <div class="statis-num__inner">
                                <span class="statis-num__label statis-num__label--red">挂科人数</span>
                                <span class="statis-num__value statis-num__value--red">
                                    {{ statis.failUserNum }}<span class="statis-num__unit">人</span>
                                </span>
                            </div>
                            <div class="statis-num__inner">
                                <span class="statis-num__label statis-num__label--green">最高分数</span>
                                <span class="statis-num__value statis-num__value--green">
                                    {{ statis.maxScore }}<span class="statis-num__unit">分</span>
                                </span>
                            </div>
                            <div class="statis-num__inner">
                                <span class="statis-num__label statis-num__label--blue">平均分数</span>
                                <span class="statis-num__value statis-num__value--blue">
                                    {{ statis.avgScore }}<span class="statis-num__unit">分</span>
                                </span>
                            </div>
                            <div class="statis-num__inner">
                                <span class="statis-num__label statis-num__label--red">最低分数</span>
                                <span class="statis-num__value statis-num__value--red">
                                    {{ statis.minScore }}<span class="statis-num__unit">分</span>
                                </span>
                            </div>
                        </div>
                    </div>
                    <div v-if="exam.markState === 3" class="statis-question">
                        <div class="statis-question__head">试题类型统计</div>
                        <div class="statis-question__main">
                            <div class="statis-question__inner">
                                <!-- <span class="statis-question__label">主观题：<span
                                        class="statis-question__value">13</span>道</span>
                                <span class="statis-question__label">客观题：<span
                                        class="statis-question__value">13</span>道</span> -->
                            </div>
                            <div class="statis-question__chart">
                                <v-chart :option="questionStatisOpts" />
                            </div>
                        </div>
                    </div>
                    <div v-if="exam.markState === 3" class="statis-score">
                        <div class="statis-score__head">分数段统计</div>
                        <div class="statis-score__main">
                            <v-chart :option="scoreStatisOpts" />
                        </div>
                    </div>
                </div>
            </div>
            <div v-if="exam.markState === 3" class="statis-row">
                <div class="other-data">
                    <div class="other-data__head">答题活跃度分析</div>
                    <div class="other-data__main">
                        <v-chart :option="answerActivityOpts" style="width: 100%; height: 260px;" />
                    </div>
                </div>
            </div>
            <div class="list-data">
                <div class="list-data__head">考试数据</div>
                <div class="list-data__main">
                    <el-tabs v-model="curTab" class="tabs">
                        <el-tab-pane label="考试排名" name="examRank">
                            <el-form :inline="true" size="large" class="query">
                                <el-form-item label="">
                                    <el-input v-model="examRankForm.userName" placeholder="请输入姓名" />
                                </el-form-item>
                                <el-form-item label="">
                                    <el-input v-model="examRankForm.orgName" placeholder="请输入机构名称" />
                                </el-form-item>
                                <el-form-item>
                                    <el-button type="primary" class="query__btn"
                                        @click="examRankQuery()">查询</el-button>
                                    <el-button v-if="exam.markState === 3" type="success"
                                        class="query__btn query__btn--secondary" @click="examRankExport">
                                        <span class="iconfont icon-xiazaimoban query__btn-icon"></span>
                                        <span class="query__btn-txt">排名导出</span>
                                    </el-button>
                                </el-form-item>
                            </el-form>
                            <el-table :data="examRankListpage.list" size="small" row-key="id" height="450px"
                                :row-class-name="setRowClassName" class="table">
                                <el-table-column prop="" label="排名" align="center">
                                    <template #default="scope">
                                        {{ scope.row.myExamNo || '-' }}
                                    </template>
                                </el-table-column>
                                <el-table-column prop="userName" label="姓名" align="center" />
                                <el-table-column prop="loginName" label="登录名" align="center" />
                                <el-table-column prop="orgName" label="机构" align="center">
                                    <template #default="scope">
                                        {{ scope.row.orgName || '-' }}
                                    </template>
                                </el-table-column>
                                <el-table-column prop="" label="分数" align="center">
                                    <template #default="scope">
                                        <span
                                            :style="{ color: scope.row.myExamAnswerState === 2 ? '#f56c6c' : '#67c23a' }">
                                            {{ scope.row.myExamTotalScore != null ? scope.row.myExamTotalScore : '-' }}
                                        </span>
                                    </template>
                                </el-table-column>
                                <el-table-column prop="" label="考试结果" align="center">
                                    <template #default="scope">{{ dictStore.getValue('ANSWER_STATE',
                                        scope.row.myExamAnswerState) }}</template>
                                </el-table-column>
                                <el-table-column prop="" label="考试状态" align="center">
                                    <template #default="scope">{{ dictStore.getValue('EXAM_STATE',
                                        scope.row.myExamState) }}</template>
                                </el-table-column>
                                <el-table-column prop="" label="阅卷状态" align="center">
                                    <template #default="scope">{{ dictStore.getValue('MARK_STATE',
                                        scope.row.myExamMarkState) }}</template>
                                </el-table-column>
                                <el-table-column prop="" label="答题用时" align="center">
                                    <template #default="scope">
                                        {{ diff(scope.row.myExamAnswerStartTime, scope.row.myExamAnswerEndTime) }}分钟
                                    </template>
                                </el-table-column>
                                <el-table-column prop="" label="操作" align="center" width="160">
                                    <template #default="scope">
                                        <el-button v-if="scope.row.myExamMarkState === 3" type="" link
                                            @click="toPaper(scope.row.examId, scope.row.userId)"
                                            class="table__link">预览</el-button>
                                        <el-button v-if="scope.row.myExamMarkState === 3" type="" link
                                            @click="toPDF(scope.row.examId, scope.row.userId)"
                                            class="table__link">导出PDF</el-button>
                                    </template>
                                </el-table-column>
                            </el-table>
                            <el-pagination v-model:current-page="examRankListpage.curPage"
                                v-model:page-size="examRankListpage.pageSize" :total="examRankListpage.total" background
                                layout="prev, pager, next" :hide-on-single-page="false" size="large" class="pagination"
                                @size-change="examRankQuery" @current-change="examRankQuery" @prev-click="examRankQuery"
                                @next-click="examRankQuery" />
                        </el-tab-pane>
                        <el-tab-pane label="错题分析" name="examWrongQuestion">
                            <div v-if="exam.markState !== 3" class="exam-not-end">考试未结束，暂无错题数据</div>
                            <template v-else>
                            <el-form :inline="true" size="large" class="query">
                                <el-form-item label="">
                                    <el-input v-model="examWrongQuestionForm.questionTitle" placeholder="请输入题干" />
                                </el-form-item>
                                <el-form-item>
                                    <el-button type="primary" class="query__btn"
                                        @click="examWrongQuestionQuery()">查询</el-button>
                                </el-form-item>
                            </el-form>
                            <el-table :data="examWrongQuestionListpage.list" size="small" row-key="questionTitle" height="450px"
                                class="table">
                                <el-table-column prop="questionTitle" label="题干" align="center" show-overflow-tooltip />
                                <el-table-column prop="wrongNum" label="答错次数" align="center" width="120" />
                            </el-table>
                            <el-pagination v-model:current-page="examWrongQuestionListpage.curPage"
                                v-model:page-size="examWrongQuestionListpage.pageSize" :total="examWrongQuestionListpage.total" background
                                layout="prev, pager, next" :hide-on-single-page="false" size="large" class="pagination"
                                @size-change="examWrongQuestionQuery" @current-change="examWrongQuestionQuery" @prev-click="examWrongQuestionQuery"
                                @next-click="examWrongQuestionQuery" />
                            </template>
                        </el-tab-pane>
                        <el-tab-pane label="作弊记录" name="examSxe">
                            <el-form :inline="true" size="large" class="query">
                                <el-form-item label="">
                                    <el-input v-model="examSxeForm.userName" placeholder="请输入姓名" />
                                </el-form-item>
                                <el-form-item>
                                    <el-button type="primary" class="query__btn"
                                        @click="examSxeQuery()">查询</el-button>
                                </el-form-item>
                            </el-form>
                            <el-table :data="examSxeListpage.list" size="small" row-key="id" height="450px"
                                class="table">
                                <el-table-column prop="userName" label="姓名" align="center" />
                                <el-table-column prop="loginName" label="登录名" align="center" />
                                <el-table-column prop="orgName" label="机构" align="center">
                                    <template #default="scope">
                                        {{ scope.row.orgName || '-' }}
                                    </template>
                                </el-table-column>
                                <el-table-column prop="" label="作弊类型" align="center">
                                    <template #default="scope">{{ dictStore.getValue('EXAM_SXES',
                                        scope.row.type) }}</template>
                                </el-table-column>
                                <el-table-column prop="content" label="作弊内容" align="center" show-overflow-tooltip />
                                <el-table-column prop="updateTime" label="记录时间" align="center" width="180" />
                            </el-table>
                            <el-pagination v-model:current-page="examSxeListpage.curPage"
                                v-model:page-size="examSxeListpage.pageSize" :total="examSxeListpage.total" background
                                layout="prev, pager, next" :hide-on-single-page="false" size="large" class="pagination"
                                @size-change="examSxeQuery" @current-change="examSxeQuery" @prev-click="examSxeQuery"
                                @next-click="examSxeQuery" />
                        </el-tab-pane>
                    </el-tabs>
                </div>
            </div>
        </el-scrollbar>
    </div>
</template>

<script lang="ts" setup>
import { reactive, ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import type { Exam } from '@/ts/exam/exam'
import { examGet } from '@/api/exam/exam'
import { useDictStore } from '@/stores/dict'
import { CanvasRenderer } from 'echarts/renderers'
import { PieChart } from 'echarts/charts'
import { TitleComponent, TooltipComponent, LegendComponent } from 'echarts/components'
import VChart from 'vue-echarts'
import { use } from 'echarts/core'
import * as echarts from 'echarts'
import { BarChart, LineChart } from 'echarts/charts';
import { GridComponent, DataZoomComponent } from 'echarts/components';
import { reportExamRankListpage, reportExamStatis, reportPaperExportPdf, reportRankExportPdf, reportExamSxeListpage, reportExamWrongQuestionListpage, reportExamAnswerStatis } from '@/api/report/report'
import { diff } from '@/util/timeUtil'
import type { Listpage } from '@/ts/common/listpage'
import { ElMessage } from 'element-plus'

/************************变量定义相关***********************/
use([CanvasRenderer, PieChart, TitleComponent, TooltipComponent, LegendComponent, BarChart, LineChart, GridComponent, DataZoomComponent]);
const route = useRoute()// 路由
const dictStore = useDictStore()// 字典缓存
const curTab = ref('examRank') // 当前标签页（默认考试排名）
const statis = reactive({// 统计信息
    userNum: 0,// 应考人数
    missUserNum: 0,// 未考人数
    failUserNum: 0,// 挂科人数
    questionNum: 0,// 试题数量
    objectiveQuestionNum: 0,// 客观题数
    avgScore: 0,// 最高分数
    minScore: 0,// 最低分数
    maxScore: 0,// 平均分数
    sdScore: 0,// 标准差值
})

const examRankForm = reactive({// 考试排名查询表单
    examId: route.params.id,
    userName: '',
    orgName: '',
})

const examRankListpage = reactive<Listpage>({// 考试排名分页列表
    curPage: 1,
    pageSize: 100,
    total: 0,
    list: [],
})
const examSxeForm = reactive({// 作弊记录查询表单
    userName: '',
})
const examSxeListpage = reactive<Listpage>({// 作弊记录分页列表
    curPage: 1,
    pageSize: 10,
    total: 0,
    list: [],
})
const examWrongQuestionForm = reactive({// 错题分析查询表单
    questionTitle: '',
})
const examWrongQuestionListpage = reactive<Listpage>({// 错题分析分页列表
    curPage: 1,
    pageSize: 10,
    total: 0,
    list: [],
})
const exam = reactive<Exam>({
    id: null,
    name: '',
    paperName: '',
    startTime: '',
    endTime: '',
    markStartTime: '',
    markEndTime: '',
    markState: null,
    scoreState: null,
    rankState: null,
    passScore: null,
    totalScore: null,
    markType: null,
    genType: null,
    loginType: null,
    sxes: [],
    state: null,
    userNum: null,
    limitMinute: null,
    retakeNum: null
})
const questionStatisOpts = ref({// 试题统计数据
    title: {
        text: '',
        left: 'center',
    },
    tooltip: {
        trigger: 'item',
        formatter: '{a} <br/>{b} : {c} ({d}%)',
    },
    series: [
        {
            name: '试题统计',
            type: 'pie',
            radius: '100%',
            center: ['50%', '50%'],
            data: [

            ],
            emphasis: {
                itemStyle: {
                    shadowBlur: 10,
                    shadowOffsetX: 0,
                    shadowColor: 'rgba(0, 0, 0, 0.5)',
                },
            },
            color: [
                '#4692D8', '#06BCE3', '#978CEC', '#DD8CEC', '#85e3a4'
            ],
        },
    ],
})
const scoreStatisOpts = ref({// 分数统计数据
    tooltip: {
        trigger: 'axis',
        axisPointer: {
            type: 'shadow'
        },
        formatter: '{a} <br/>{b}分 ({c}人)',
    },
    grid: {
        left: '3%',
        right: '4%',
        bottom: '3%',
        containLabel: true
    },
    xAxis: [
        {
            type: 'category',
            data: ['<20', '<40', '<60', '<80', '<=100'],
            axisTick: {
                alignWithLabel: true
            }
        }
    ],
    yAxis: [
        {
            type: 'value'
        }
    ],
    series: [
        {
            name: '分数段统计',
            type: 'bar',
            barWidth: '8',
            data: [

            ],
            itemStyle: {
                color: {
                    type: 'linear',
                    x: 0,
                    y: 0,
                    x2: 1,
                    y2: 1,
                    colorStops: [{
                        offset: 0, color: '#04C7F2'
                    }, {
                        offset: 1, color: '#259FF8'
                    }],
                },
                borderRadius: [4, 4, 0, 0]
            }
        }
    ]
})

const answerActivityOpts = ref({// 答题活跃度统计（折线图）
    backgroundColor: 'transparent',
    tooltip: {
        trigger: 'axis',
        axisPointer: {
            type: 'cross'
        },
        formatter: (params: any) => {
            let result = params[0].axisValue + '<br/>'
            for (const item of params) {
                result += `${item.marker}${item.seriesName}：${item.value} 次<br/>`
            }
            return result
        }
    },
    legend: {
        data: ['答题次数', '进入考试人数', '交卷人数'],
        top: 0,
        textStyle: {
            color: '#333'
        }
    },
    grid: {
        left: '3%',
        right: '4%',
        bottom: '3%',
        top: '12%',
        containLabel: true
    },
    dataZoom: [
        {
            type: 'inside',
            xAxisIndex: [0],
            start: 0,
            end: 100,
            zoomOnMouseWheel: true,
            moveOnMouseMove: true
        }
    ],
    xAxis: [
        {
            type: 'category',
            data: [],
            axisLine: { lineStyle: { color: 'rgba(0, 0, 0, 0.3)' } },
            axisTick: { lineStyle: { color: 'rgba(0, 0, 0, 0.3)' } },
            axisLabel: {
                color: '#333',
                rotate: 45,
                interval: 'auto',
                formatter: (value: string) => {
                    return value
                }
            }
        }
    ],
    yAxis: [
        {
            type: 'value',
            name: '人数/次数',
            min: 0,
            axisLine: { lineStyle: { color: 'rgba(0, 0, 0, 0.3)' } },
            axisTick: { lineStyle: { color: 'rgba(0, 0, 0, 0.3)' } },
            axisLabel: { color: '#333' },
            splitLine: { lineStyle: { color: 'rgba(0, 0, 0, 0.1)' } }
        }
    ],
    series: [
        {
            name: '答题次数',
            type: 'line',
            smooth: true,
            symbol: 'circle',
            symbolSize: 6,
            lineStyle: {
                width: 3,
                color: '#4692D8'
            },
            itemStyle: {
                color: '#4692D8'
            },
            emphasis: {
                itemStyle: {
                    color: '#4692D8',
                    borderColor: '#fff',
                    borderWidth: 2
                }
            },
            data: []
        },
        {
            name: '进入考试人数',
            type: 'line',
            smooth: true,
            symbol: 'circle',
            symbolSize: 6,
            lineStyle: {
                width: 3,
                color: '#85e3a4'
            },
            itemStyle: {
                color: '#85e3a4'
            },
            emphasis: {
                itemStyle: {
                    color: '#85e3a4',
                    borderColor: '#fff',
                    borderWidth: 2
                }
            },
            data: []
        },
        {
            name: '交卷人数',
            type: 'line',
            smooth: true,
            symbol: 'circle',
            symbolSize: 6,
            lineStyle: {
                width: 3,
                color: '#DD8CEC'
            },
            itemStyle: {
                color: '#DD8CEC'
            },
            emphasis: {
                itemStyle: {
                    color: '#DD8CEC',
                    borderColor: '#fff',
                    borderWidth: 2
                }
            },
            data: []
        }
    ]
})


/************************组件生命周期相关*********************/
onMounted(async () => {
    examRankQuery()// 考试未结束也允许查看
    examSxeQuery()// 考试作弊列表
    await examQuery() // 这里保持同步，下面用到
    if (exam.markState === 3) {
        examWrongQuestionQuery()// 错题分析列表（考试结束后才查询）
        await examStatisQuery()
        answerActivityQuery()
    }
})

/************************事件相关*****************************/

// 考试查询
async function examQuery() {
    const { data: { data } } = await examGet({ id: route.params.id })
    exam.id = data.id
    exam.name = data.name
    exam.genType = data.genType
    exam.markType = data.markType
    exam.loginType = data.loginType
    exam.startTime = data.startTime
    exam.endTime = data.endTime
    exam.limitMinute = data.limitMinute
    exam.markStartTime = data.markStartTime
    exam.markEndTime = data.markEndTime
    exam.markState = data.markState
    exam.scoreState = data.scoreState
    exam.rankState = data.rankState
    exam.passScore = data.passScore
    exam.totalScore = data.totalScore
    exam.sxes = data.sxes
    exam.userNum = data.userNum
    exam.state = data.state
    exam.retakeNum = data.retakeNum

}
// 考试统计查询
async function examStatisQuery() {
    const { data: { data } } = await reportExamStatis({
        examId: route.params.id
    })
    statis.userNum = data.userNum
    statis.missUserNum = data.missUserNum
    statis.failUserNum = data.failUserNum
    statis.questionNum = data.questionNum
    statis.objectiveQuestionNum = data.objectiveQuestionNum
    statis.avgScore = data.avgScore
    statis.minScore = data.minScore
    statis.maxScore = data.maxScore
    statis.sdScore = data.sdScore

    questionStatisOpts.value.series[0].data = data.questionTypeList
    scoreStatisOpts.value.xAxis[0].data = data.scoreGradeList.map((scoreGrade: any) => scoreGrade.name)
    scoreStatisOpts.value.series[0].data = data.scoreGradeList.map((scoreGrade: any) => scoreGrade.value)
}

// 排名查询
async function examRankQuery() {
    const { data: { code, data } } = await reportExamRankListpage({
        ...examRankForm,
        curPage: examRankListpage.curPage,
        pageSize: examRankListpage.pageSize,
    })

    if (code !== 200) {
        return
    }

    examRankListpage.list = data.list
    examRankListpage.total = data.total
}

// 作弊记录查询
async function examSxeQuery() {
    const { data: { code, data } } = await reportExamSxeListpage({
        examId: route.params.id,
        userName: examSxeForm.userName,
        curPage: examSxeListpage.curPage,
        pageSize: examSxeListpage.pageSize,
    })

    if (code !== 200) {
        return
    }

    examSxeListpage.list = data.list
    examSxeListpage.total = data.total
}

// 错题分析查询
async function examWrongQuestionQuery() {
    const { data: { code, data } } = await reportExamWrongQuestionListpage({
        examId: route.params.id,
        questionTitle: examWrongQuestionForm.questionTitle,
        curPage: examWrongQuestionListpage.curPage,
        pageSize: examWrongQuestionListpage.pageSize,
    })

    if (code !== 200) {
        return
    }

    examWrongQuestionListpage.list = data.list
    examWrongQuestionListpage.total = data.total
}

// 答题活跃度统计
async function answerActivityQuery() {
    const { data: { data: activityData } } = await reportExamAnswerStatis({
        examId: route.params.id
    })
    answerActivityOpts.value.xAxis[0].data = activityData.timeLabels || []
    answerActivityOpts.value.series[0].data = activityData.answerCounts || []
    answerActivityOpts.value.series[1].data = activityData.entryCounts || []
    answerActivityOpts.value.series[2].data = activityData.submitCounts || []
}

// 考试排名导出
async function examRankExport() {
    let downloadLink = null;
    let objectUrl = null;
    try {
        ElMessage.info('正在生成PDF，请稍后...')
        const data = await reportRankExportPdf({ examId: examRankForm.examId, userName: examRankForm.userName, orgName: examRankForm.orgName }, { responseType: 'blob' })
        objectUrl = URL.createObjectURL(data.data)

        const downloadLink = document.createElement('a');
        downloadLink.download = decodeURIComponent(data.headers['content-disposition'].substr(20)) // attachment; filename="example.pdf
        downloadLink.style.display = 'none'
        downloadLink.href = objectUrl;
        downloadLink.click();
        URL.revokeObjectURL(downloadLink.href);
        ElMessage.success('下载完成')
    } catch (error) {
        ElMessage.error('生成PDF失败：请联系管理员安装wkhtmltopdf')
    } finally {
        if (downloadLink) {
            document.removeChild(downloadLink);
            downloadLink = null;
        }
        if (objectUrl) {
            URL.revokeObjectURL(objectUrl);
            objectUrl = null;
        }
    }

}

function toPaper(examId: number, examUserId: number) {
    window.open(`/paper/${examId}/${examUserId}`, '_blank')
}

async function toPDF(examId: number, userId: number) {
    let downloadLink = null;
    let objectUrl = null;
    try {
        ElMessage.info('正在生成PDF，请稍后...')
        const data = await reportPaperExportPdf({ examId, userId }, { responseType: 'blob' })
        objectUrl = URL.createObjectURL(data.data)

        const downloadLink = document.createElement('a');
        downloadLink.download = decodeURIComponent(data.headers['content-disposition'].substr(20))
        downloadLink.style.display = 'none'
        downloadLink.href = objectUrl;
        downloadLink.click();
        URL.revokeObjectURL(downloadLink.href);
        ElMessage.success('下载完成')
    } catch (error) {
        ElMessage.error('生成PDF失败：请联系管理员安装wkhtmltopdf')
    } finally {
        if (downloadLink) {
            document.removeChild(downloadLink);
            downloadLink = null;
        }
        if (objectUrl) {
            URL.revokeObjectURL(objectUrl);
            objectUrl = null;
        }
    }
}

function setRowClassName({ rowIndex }: { rowIndex: number }) {
    if (rowIndex < 3 && examRankListpage.curPage === 1) {
        return `row${rowIndex + 1}`;
    }
    return '';
}
</script>

<style lang="scss" scoped>
.exam-statis {
    display: flex;
    flex-direction: column;
    width: 1200px;
    margin: 20px 0px;

    .exam-statis__main {
        border-radius: 15px 15px 15px 15px;

        .statis-data {
            padding: 30px;
            border-radius: 15px 15px 15px 15px;
            background-color: #FFFFFF;

            .statis-data__head {
                font-size: 20px;
                color: #333333;
                line-height: 45px;
                border-bottom: 1px solid #F2F2F2;
            }

            .statis-data__main {
                display: flex;

                .statis-data__msg {
                    line-height: 50px;
                }

                .statis-num {
                    display: flex;
                    flex-direction: column;
                    width: 400px;

                    .statis-num__head {
                        font-size: 16px;
                        color: #333333;
                        line-height: 45px;
                        position: relative;
                        padding-left: 15px;

                        &::before {
                            content: '';
                            position: absolute;
                            display: inline-block;
                            width: 4px;
                            height: 16px;
                            background: #1EA1EE;
                            border-radius: 2px 2px 2px 2px;
                            left: 0px;
                            top: 50%;
                            transform: translateY(-50%);

                        }
                    }

                    .statis-num__main {
                        display: grid;
                        grid-template-columns: repeat(3, 1fr);
                        grid-template-rows: repeat(2, 1fr);
                        border-radius: 15px 15px 15px 15px;
                        overflow: hidden;
                        gap: 10px 0px;
                        height: 234px;

                        .statis-num__inner {
                            display: flex;
                            flex-direction: column;
                            align-items: center;
                            justify-content: center;

                            background: #F2F6F9;
                            position: relative;

                            &::after {
                                content: "";
                                position: absolute;
                                display: block;
                                right: 0;
                                width: 1px;
                                height: 50px;
                                background-color: #E5E5E5;
                            }

                            &:last-child {
                                &::after {
                                    display: none;
                                }
                            }

                            &:nth-last-child(4) {
                                &::after {
                                    display: none;
                                }
                            }

                            .statis-num__label {
                                font-size: 12px;
                                color: #999999;
                                position: relative;
                                margin: 10px 0px;

                                &::before {
                                    content: "";
                                    position: absolute;
                                    display: block;
                                    left: -12px;
                                    top: 50%;
                                    transform: translateY(-50%);
                                    width: 6px;
                                    height: 6px;
                                    border-radius: 50%;
                                }

                                &.statis-num__label--green {
                                    &::before {
                                        background-color: #18BC37;
                                    }
                                }

                                &.statis-num__label--blue {
                                    &::before {
                                        background-color: #1EA1EE;
                                    }
                                }

                                &.statis-num__label--red {
                                    &::before {
                                        background-color: #E43D33;
                                    }
                                }
                            }

                            .statis-num__value {
                                font-weight: bold;
                                font-size: 24px;
                                color: #18BC37;

                                &.statis-num__value--green {
                                    color: #18BC37
                                }

                                &.statis-num__value--blue {
                                    color: #1EA1EE
                                }

                                &.statis-num__value--red {
                                    color: #E43D33
                                }


                                .statis-num__unit {
                                    color: #999999;
                                    font-size: 10px;
                                }
                            }
                        }
                    }
                }

                .statis-question {
                    display: flex;
                    flex-direction: column;
                    width: 400px;
                    padding: 0px 40px 0px 40px;

                    .statis-question__head {
                        font-size: 16px;
                        color: #333333;
                        line-height: 45px;
                        position: relative;
                        padding-left: 15px;

                        &::before {
                            content: '';
                            position: absolute;
                            display: inline-block;
                            width: 4px;
                            height: 16px;
                            background: #1EA1EE;
                            border-radius: 2px 2px 2px 2px;
                            left: 0px;
                            top: 50%;
                            transform: translateY(-50%);

                        }
                    }

                    .statis-question__main {
                        flex: 1;
                        display: flex;
                        flex-direction: column;

                        .statis-question__inner {
                            display: flex;
                            margin-bottom: 20px;

                            .statis-question__label {
                                font-size: 12px;
                                color: #999999;
                                margin-right: 50px;

                                .statis-question__value {
                                    margin-right: 2px;
                                    font-size: 16px;
                                    color: #1EA1EE;
                                }
                            }
                        }

                        .statis-question__chart {
                            padding: 10px;
                            flex: 1;
                            display: flex;
                            justify-content: center;
                            align-items: center;
                        }
                    }
                }

                .statis-score {
                    flex: 1;
                    display: flex;
                    flex-direction: column;

                    .statis-score__head {
                        font-size: 16px;
                        color: #333333;
                        line-height: 45px;
                        position: relative;
                        padding-left: 15px;

                        &::before {
                            content: '';
                            position: absolute;
                            display: inline-block;
                            width: 4px;
                            height: 16px;
                            background: #1EA1EE;
                            border-radius: 2px 2px 2px 2px;
                            left: 0px;
                            top: 50%;
                            transform: translateY(-50%);

                        }
                    }

                    .statis-score__main {
                        flex: 1;
                    }

                }
            }
        }

        .statis-row {
            display: flex;
            gap: 20px;
            margin-top: 20px;

            .other-data {
                flex: 1;
                padding: 30px;
                border-radius: 15px;
                background-color: #FFFFFF;

                .other-data__head {
                    font-size: 16px;
                    color: #333333;
                    line-height: 45px;
                    position: relative;
                    padding-left: 15px;

                    &::before {
                        content: '';
                        position: absolute;
                        display: inline-block;
                        width: 4px;
                        height: 16px;
                        background: #1EA1EE;
                        border-radius: 2px 2px 2px 2px;
                        left: 0px;
                        top: 50%;
                        transform: translateY(-50%);
                    }
                }

                .other-data__main {
                    width: 100%;
                }
            }
        }

        .list-data {
            padding: 30px;
            border-radius: 15px 15px 15px 15px;
            background-color: #FFFFFF;
            margin-top: 20px;

            .list-data__head {
                font-size: 16px;
                color: #333333;
                line-height: 45px;
                position: relative;
                padding-left: 15px;

                &::before {
                    content: '';
                    position: absolute;
                    display: inline-block;
                    width: 4px;
                    height: 16px;
                    background: #1EA1EE;
                    border-radius: 2px 2px 2px 2px;
                    left: 0px;
                    top: 50%;
                    transform: translateY(-50%);

                }
            }

            .list-data__main {
                :deep(.tabs) {
                    .el-tab-pane {
                        display: flex;
                        flex-direction: column;
                        align-items: center;


                        .el-tabs__item {
                            &.is-active {
                                color: #1EA1EE;
                            }
                        }

                        .el-tabs__active-bar {
                            background-color: #1EA1EE;
                        }

                        .el-tabs__nav-wrap {
                            &:after {
                                width: initial;
                            }
                        }

                        .table {
                            .el-table__header-wrapper {
                                border-radius: 6px 6px 6px 6px;
                                border: initial;

                                th {
                                    height: 48px;
                                    background: linear-gradient(to bottom, #D4EEFE 0%, #E8F4FC 100%);
                                }
                            }

                            .el-table__body-wrapper {
                                .el-table__row {
                                    height: 38px;

                                    &.row1 {
                                        background: #FFFBED;
                                    }

                                    &.row2 {
                                        background: #E7F8F9;
                                    }

                                    &.row3 {
                                        background: #FEF0EA;
                                    }

                                    .table__link {
                                        font-size: 14px;
                                        color: #1EA1EE;
                                    }
                                }
                            }
                        }

                        .pagination {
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

                    .exam-not-end {
                        align-self: center;
                        padding: 60px 0px;
                        font-size: 16px;
                        color: #999999;
                    }

                    .query {
                        align-self: flex-start;

                        .query__btn {
                            height: 40px;
                            padding: 0px 30px;
                            border-radius: 6px;
                            border: 0px;
                            font-size: 16px;
                            color: #FFFFFF;
                            background-image: linear-gradient(to right, #04C7F2, #259FF8);
                        }

                        .query__btn--secondary {
                            padding: 0px 25px;
                            border: 1px solid #04C7F2;
                            background-image: linear-gradient(to right, #FFFFFF, #FFFFFF);
                            margin-left: 10px;

                            .query__btn-icon {
                                color: #04C7F2;
                            }

                            .query__btn-txt {
                                color: #04C7F2;
                            }
                        }
                    }
                }
            }
        }
    }

}
</style>