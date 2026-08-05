<template>
    <view class="wrong-question-detail">
        <view class="wrong-question-detail__main">
            <view class="toolbar">
                <button class="toolbar__type" type="primary">{{ dictStore.getValue('QUESTION_TYPE',
                    question?.questionType) }}题</button>
            </view>
            <scroll-view scroll-y="true" class="question__scroll" :style="{ height: scrollHeight + 'px' }">
                <xmky-question v-if="question" :type="question.questionType" :title="question.title"
                    :img-ids="question.imgFileIds || []" :video-id="question.videoFileId"
                    :options="question.options || []" :answers="question.answers || []" :mark-type="question.markType"
                    :score="question.score" :analysis="question.analysis" :answer-show="true" :user-answer-show="false"
                    :analysis-show="true" :editable="false" display="paper">
                    <template #title-pre>
                        <text>{{ 1 }}、</text>
                    </template>
                    <template #title-post>
                        <text>（{{ question.score }}分）</text>
                    </template>
                    <template #foot>
                        <view class="question-doc">
                            <view class="question-doc__title-wrap">
                                <view class="question-doc__title-icon"></view>
                                <view class="question-doc__title-icon1"></view>
                                <text class="question-doc__title">参考资料</text>
                            </view>
                            <view v-for="(docSummary, index) in question.docSummaryList" :key="index">
                                <view class="question-doc__name">
                                    {{ docSummary.title }}
                                </view>
                                <view v-for="(summary, index) in docSummary.summaryList" :key="index" v-html="summary"
                                    class="question-doc__content"></view>
                            </view>
                        </view>
                    </template>
                </xmky-question>
            </scroll-view>
        </view>
    </view>
</template>

<script lang="ts" setup>
import { reactive, ref } from 'vue';
import { onLoad, onReady } from '@dcloudio/uni-app';
import { myWrongQuestionQuestion } from '@/api/my-wrong-question';
import { useDictStore } from '@/stores/dict';
import XmkyQuestion from '@/components/xmky-question/xmky-question.vue';

/************************变量定义相关***********************/
const dictStore = useDictStore();
const question = ref<any>(null);
const scrollHeight = ref(0); // 列表沾满剩余空间

/************************组件生命周期相关*********************/
onLoad(async (options) => {
    if (options.questionId) {
        await loadDetail(parseInt(options.questionId));
    }
});

onReady(() => {
    uni.createSelectorQuery()
        .select('.question__scroll')
        .boundingClientRect((data: any) => {
            scrollHeight.value = uni.getWindowInfo().windowHeight - data.top - 20;
        })
        .exec();
});
// 加载错题详情
async function loadDetail(questionId: number) {
    const { code, data } = await myWrongQuestionQuestion({ questionId });

    if (code === 200) {
        question.value = data;
    }
}
</script>

<style lang="scss" scoped>
.wrong-question-detail {
    min-height: 100vh;
    background-color: #fff;

    .wrong-question-detail__main {

        .toolbar {
            display: flex;
            justify-content: flex-start;
            align-items: flex-start;
            margin: 0rpx 30rpx 20rpx 30rpx;
            padding-top: 30rpx;

            .toolbar__type {
                align-self: flex-start;
                margin-left: 0;
                margin-right: 20rpx;
                width: auto;
                min-width: 154rpx;
                height: 54rpx;
                line-height: 54rpx;
                font-size: 32rpx;
                color: #1ea1ee;
                border-radius: 50px;
                background: linear-gradient(to right, rgba(4, 183, 242, 0.15) 0%, rgba(0, 125, 252, 0.15) 100%);
                margin-right: 20rpx;

                &::after {
                    border-radius: initial;
                    border: initial;
                }
            }
        }

        .question__scroll {
            padding-bottom: max(20px, env(safe-area-inset-bottom, 20px));
            padding: 0rpx 30rpx;
            .question-doc {
				margin-top: 20rpx;
				.question-doc__title-wrap {
					position: relative;
					.question-doc__title-icon {
						position: absolute;
						left: 0rpx;
						top: 10rpx;
						width: 20rpx;
						height: 20rpx;
						border-radius: 50%;
						background: #2979ff;
					}
					.question-doc__title-icon1 {
						position: absolute;
						left: 12rpx;
						top: 10rpx;
						width: 20rpx;
						height: 20rpx;
						border-radius: 50%;
						background: #2979ff;
						opacity: 0.6;
					}
					.question-doc__title {
						margin-left: 50rpx;
						font-weight: bold;
						font-size: 36rpx;
						color: #303133;
					}
				}

				.question-doc__name {
					display: inline-block;
					margin-top: 20rpx;
					line-height: 60rpx;
					font-size: 34rpx;
					color: #303133;
				}
				.question-doc__content {
					display: inline-block;
					font-size: 30rpx;
					line-height: 40rpx;
					color: #999999;
					:deep(rich-text) {
						mark {
							background-color: initial;
							color: red;
						}
					}
					:deep(mark) {
						background-color: initial;
						color: red;
					}
				}
			}
        }
    }
}
</style>
