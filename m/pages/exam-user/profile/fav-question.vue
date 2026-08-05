<template>
	<view class="fav-question">
		<view class="fav-question__head">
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
		</view>
		<view class="fav-question__main">
			<scroll-view scroll-y="true" class="fav-question__scroll" :style="{ height: listHeight + 'px' }">
				<template v-for="(item, index) in listpage.list" :key="index">
					<!-- 收藏卡片 -->
					<xmky-card :name="escape2Html(item.questionTitle)" :preTxt="(index + 1).toString().padStart(2, '0')" tag-name="收藏">
						<template #content>
							<view class="fav-question__info">
								<view class="fav-question__row">
									<text class="fav-question__label">收藏来源:</text>
									<text class="fav-question__value">{{ item.favSource || '-' }}</text>
								</view>
								<view class="fav-question__row">
									<text class="fav-question__label">收藏时间:</text>
									<text class="fav-question__value">{{ item.favTime || '-' }}</text>
								</view>
							</view>
						</template>
						<template #opt>
							<view class="fav-question__opt">
								<button type="primary" @click="toView(item.questionId)" class="fav-question__btn">查看试题</button>
								<button type="warn" @click="fav(item)" class="fav-question__btn--warn">已掌握</button>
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
		<view class="fav-question__foot"></view>
	</view>
</template>

<script lang="ts" setup>
import { ref, reactive, watch } from 'vue';
import { onLoad, onReady as onReadyApp } from '@dcloudio/uni-app';
import { Page } from '@/ts/page.d';
import { useDictStore } from '@/stores/dict';
import { myFavQuestionListpage, myFavQuestionFav } from '@/api/my-fav-question';
import { escape2Html } from '@/util/htmlUtil';

/************************变量定义相关***********************/
const dictStore = useDictStore();
const queryForm = reactive({
	questionTitle: ''
});
const listpage = reactive<Page<any>>({
	curPage: 1,
	pageSize: 10,
	total: 0,
	list: [],
	status: 'more'
});
const listHeight = ref(0);

/************************组件生命周期相关*********************/
onLoad(() => {
	query(false);
});

onReadyApp(() => {
	uni.createSelectorQuery()
		.select('.fav-question__scroll')
		.boundingClientRect((data: any) => {
			listHeight.value = uni.getWindowInfo().windowHeight - data.top - 50;
		})
		.exec();
});

/************************事件相关*****************************/
// 收藏列表查询
async function query(append: boolean) {
	listpage.status = 'loading';
	listpage.curPage = append ? listpage.curPage + 1 : 1;

	let { data } = await myFavQuestionListpage({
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
	uni.navigateTo({ url: `/pages/exam-user/profile/fav-question-detail?questionId=${id}` });
}

// 取消收藏
async function fav(item: any) {
	const { code } = await myFavQuestionFav({ exerId: null, questionId: item.questionId });
	if (code === 200) {
		query(false);
	}
}
</script>

<style lang="scss" scoped>
.fav-question {
	display: flex;
	flex-direction: column;
	padding: 20rpx;
	.fav-question__head {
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
	}
	.fav-question__main {
		flex: 1;
		overflow: hidden;
		border-radius: 30rpx;
		.fav-question__scroll {
			padding-bottom: max(20px, env(safe-area-inset-bottom, 20px));
			.fav-question__info {
				.fav-question__row {
					display: flex;
					margin-bottom: 10rpx;
					.fav-question__label {
						font-size: 26rpx;
						color: #999;
						min-width: 140rpx;
					}
					.fav-question__value {
						font-size: 26rpx;
						color: #333;
						flex: 1;
					}
				}
			}
			.fav-question__opt {
				flex: 1;
				display: flex;
				justify-content: space-between;
				align-items: center;
				gap: 20rpx;
				.fav-question__btn {
					width: 180rpx;
					height: 66rpx;
					margin: initial;
					border-radius: 33rpx 33rpx 33rpx 33rpx;
					line-height: 66rpx;
					font-size: 30rpx;
					color: #fefeff;
					background: linear-gradient(to right, #04c7f2 0%, #259ff8 100%);
				}
				.fav-question__btn--warn {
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
</style>
