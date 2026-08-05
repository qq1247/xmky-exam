<template>
	<view class="wrong-question">
		<view class="wrong-question__head">
			<uni-search-bar
				v-model="queryForm.questionTitle"
				bgColor="#fff"
				radius="10"
				placeholder="请输入题干"
				class="query"
				@confirm="
					() => {
						query(false);
					}
				"
				@cancel="
					() => {
						queryForm.questionTitle = '';
						query(false);
					}
				"
				@clear="
					() => {
						queryForm.questionTitle = '';
						query(false);
					}
				"
			></uni-search-bar>
			<!-- 			<view class="wrong-question__filter">
				<view class="wrong-question__filter-item" @click="showStatePicker = true">
					<text class="wrong-question__filter-text">{{ queryForm.state ? dictStore.getValue('STATE_YN', queryForm.state) : '是否掌握' }}</text>
					<uni-icons customPrefix="iconfont" type="icon-icon-top-05" color="#999" size="20rpx"></uni-icons>
				</view>
			</view> -->
		</view>
		<view class="wrong-question__main">
			<scroll-view scroll-y="true" class="wrong-question__scroll" :style="{ height: listHeight + 'px' }">
				<template v-for="(item, index) in listpage.list" :key="index">
					<!-- 错题卡片 -->
					<xmky-card :name="escape2Html(item.questionTitle)" :preTxt="(index + 1).toString().padStart(2, '0')" tag-name="错题">
						<template #content>
							<view class="wrong-question__info">
								<view class="wrong-question__row">
									<text class="wrong-question__label">答错次数:</text>
									<text class="wrong-question__value wrong-question__value--wrong">{{ item.wrongNum }}次</text>
								</view>
								<view class="wrong-question__row">
									<text class="wrong-question__label">首次来源:</text>
									<text class="wrong-question__value">{{ item.firstWrongSource || '-' }}</text>
								</view>
								<view class="wrong-question__row">
									<text class="wrong-question__label">首次答错:</text>
									<text class="wrong-question__value">{{ item.firstWrongTime || '-' }}</text>
								</view>
								<view class="wrong-question__row">
									<text class="wrong-question__label">最近来源:</text>
									<text class="wrong-question__value">{{ item.lastWrongSource || '-' }}</text>
								</view>
								<view class="wrong-question__row">
									<text class="wrong-question__label">最近答错:</text>
									<text class="wrong-question__value">{{ item.lastWrongTime || '-' }}</text>
								</view>
								<view class="wrong-question__row">
									<text class="wrong-question__label">是否掌握:</text>
									<text class="wrong-question__value" :class="item.state == 1 ? 'wrong-question__value--mastered' : 'wrong-question__value--unmastered'">
										{{ dictStore.getValue('STATE_YN', item.state) }}
									</text>
								</view>
							</view>
						</template>
						<template #opt>
							<view class="wrong-question__opt">
								<button type="primary" @click="toView(item.questionId)" class="wrong-question__btn">查看试题</button>
								<button v-if="item.state == 2" type="primary" @click="mastered(item)" class="wrong-question__btn">已掌握</button>
								<view v-else></view>
							</view>
						</template>
					</xmky-card>
				</template>
				<uni-load-more
					v-if="listpage.list?.length"
					:status="listpage.status"
					:contentText="{ contentdown: '点击加载更多', contentrefresh: '加载中', contentnomore: '没有更多数据了' }"
					@clickLoadMore="query(true)"
				></uni-load-more>
				<xmky-empty v-if="!listpage.list?.length"></xmky-empty>
			</scroll-view>
		</view>
		<view class="wrong-question__foot"></view>

		<!-- 是否掌握筛选弹窗 -->
		<uni-popup ref="statePickerRef" type="bottom" :is-mask-click="true" @maskClick="showStatePicker = false">
			<view class="wrong-question__picker">
				<view class="wrong-question__picker-title">选择是否掌握</view>
				<view class="wrong-question__picker-list">
					<view class="wrong-question__picker-item" @click="selectState('')">
						<text>全部</text>
					</view>
					<view v-for="dict in dictStore.getList('STATE_YN')" :key="dict.dictKey" class="wrong-question__picker-item" @click="selectState(parseInt(dict.dictKey))">
						<text>{{ dict.dictValue }}</text>
					</view>
				</view>
				<view class="wrong-question__picker-cancel" @click="showStatePicker = false">
					<text>取消</text>
				</view>
			</view>
		</uni-popup>
	</view>
</template>

<script lang="ts" setup>
import { ref, reactive, watch } from 'vue';
import { onLoad, onReady as onReadyApp } from '@dcloudio/uni-app';
import { Page } from '@/ts/page.d';
import { useDictStore } from '@/stores/dict';
import { myWrongQuestionListpage, myWrongQuestionMastered } from '@/api/my-wrong-question';
import { escape2Html } from '@/util/htmlUtil';

/************************变量定义相关***********************/
const dictStore = useDictStore();
const queryForm = reactive({
	questionTitle: '',
	state: ''
});
const listpage = reactive<Page<any>>({
	curPage: 1,
	pageSize: 10,
	total: 0,
	list: [],
	status: 'more'
});
const listHeight = ref(0);
const showStatePicker = ref(false);
const statePickerRef = ref(null);

/************************组件生命周期相关*********************/
onLoad(() => {
	query(false);
});

onReadyApp(() => {
	uni.createSelectorQuery()
		.select('.wrong-question__scroll')
		.boundingClientRect((data: any) => {
			listHeight.value = uni.getWindowInfo().windowHeight - data.top - 50;
		})
		.exec();
});

// 监听筛选弹窗显示
watch(showStatePicker, (val) => {
	if (val && statePickerRef.value) {
		statePickerRef.value.open();
	} else if (!val && statePickerRef.value) {
		statePickerRef.value.close();
	}
});

/************************事件相关*****************************/
// 错题列表查询
async function query(append: boolean) {
	listpage.status = 'loading';
	listpage.curPage = append ? listpage.curPage + 1 : 1;

	let { data } = await myWrongQuestionListpage({
		...queryForm,
		curPage: listpage.curPage,
		pageSize: listpage.pageSize
	});

	if (append) {
		data.list.length && listpage.list.push(...data.list);
	} else {
		listpage.list = data.list;
	}
	listpage.total = data.total;
	listpage.status = listpage.list.length < listpage.total ? 'more' : 'no-more';
}

// 试题预览
function toView(id: number) {
	uni.navigateTo({ url: `/pages/exam-user/profile/wrong-question-detail?questionId=${id}` });
}

// 选择是否掌握
function selectState(state: number | string) {
	queryForm.state = state;
	showStatePicker.value = false;
	query(false);
}

// 已掌握
async function mastered(item: any) {
	const res = await myWrongQuestionMastered({ questionId: item.questionId });
	if (res.code === 200) {
		query(false);
	}
}
</script>

<style lang="scss" scoped>
.wrong-question {
	display: flex;
	flex-direction: column;
	padding: 20rpx;
	.wrong-question__head {
		:deep(.query) {
			padding: 0px;
			margin-bottom: 10rpx;
			// #ifdef MP-WEIXIN
			.uni-searchbar {
				padding: 0px;
				margin-bottom: 10rpx;
			}
			// #endif
			.uni-searchbar__box {
				height: 86rpx;
			}
		}
		/* 		.wrong-question__filter {
			display: flex;
			justify-content: flex-end;
			margin-bottom: 10rpx;
			.wrong-question__filter-item {
				display: flex;
				align-items: center;
				padding: 10rpx 20rpx;
				background-color: #fff;
				border-radius: 8rpx;
				.wrong-question__filter-text {
					font-size: 28rpx;
					color: #666;
					margin-right: 10rpx;
				}
			}
		} */
	}
	.wrong-question__main {
		flex: 1;
		overflow: hidden;
		border-radius: 30rpx;
		.wrong-question__scroll {
			padding-bottom: max(20px, env(safe-area-inset-bottom, 20px));
			.wrong-question__info {
				.wrong-question__row {
					display: flex;
					margin-bottom: 10rpx;
					.wrong-question__label {
						font-size: 26rpx;
						color: #999;
						min-width: 140rpx;
					}
					.wrong-question__value {
						font-size: 26rpx;
						color: #333;
						flex: 1;
						&.wrong-question__value--wrong {
							color: #fe7068;
							font-weight: bold;
						}
						&.wrong-question__value--mastered {
							color: #18bc38;
						}
						&.wrong-question__value--unmastered {
							color: #ff5d15;
						}
					}
				}
			}
			.wrong-question__opt {
				flex: 1;
				display: flex;
				justify-content: space-between;
				align-items: center;
				.wrong-question__btn {
					width: 180rpx;
					height: 66rpx;
					margin: initial;
					border-radius: 33rpx 33rpx 33rpx 33rpx;
					line-height: 66rpx;
					font-size: 30rpx;
					color: #fefeff;
					background: linear-gradient(to right, #04c7f2 0%, #259ff8 100%);
				}
			}
		}
	}
}

.wrong-question__picker {
	background-color: #fff;
	border-radius: 20rpx 20rpx 0 0;
	padding: 20rpx;
	.wrong-question__picker-title {
		font-size: 32rpx;
		font-weight: bold;
		text-align: center;
		padding: 20rpx 0;
		border-bottom: 1px solid #eee;
	}
	.wrong-question__picker-list {
		max-height: 600rpx;
		overflow-y: auto;
		.wrong-question__picker-item {
			padding: 30rpx 20rpx;
			text-align: center;
			border-bottom: 1px solid #f5f5f5;
			font-size: 30rpx;
			&:active {
				background-color: #f5f5f5;
			}
		}
	}
	.wrong-question__picker-cancel {
		padding: 30rpx 0;
		text-align: center;
		color: #0d9df6;
		font-size: 30rpx;
		margin-top: 20rpx;
		border-top: 1px solid #eee;
		&:active {
			background-color: #f5f5f5;
		}
	}
}
</style>
