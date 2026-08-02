<template>
	<view class="xmky-watermark">
		<view v-for="(row, rowIndex) in rows" :key="rowIndex" class="xmky-watermark__row">
			<view v-for="(col, colIndex) in cols" :key="colIndex" class="xmky-watermark__item">
				<text v-for="(line, lineIndex) in lines" :key="lineIndex" class="xmky-watermark__text">{{ line }}</text>
				<text v-if="dynamic" class="xmky-watermark__text">{{ time }}</text>
			</view>
		</view>
	</view>
</template>

<script setup lang="ts">
import { ref, onMounted, onBeforeUnmount } from 'vue';

/************************变量定义相关***********************/
const props = defineProps({
	lines: { type: Array as () => string[], required: true }, // 水印内容行（如：考试名称、考生姓名+账号）
	dynamic: { type: Boolean, required: false, default: true } // 是否显示动态时间
});

const time = ref(''); // 当前时间
const rows = ref(8); // 行数
const cols = ref(3); // 列数
let timer: ReturnType<typeof setInterval> | null = null;

/************************事件相关*****************************/
// 刷新时间
function refreshTime() {
	const now = new Date();
	const date = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`;
	const hms = `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}:${String(now.getSeconds()).padStart(2, '0')}`;
	time.value = `${date} ${hms}`;
}

/************************组件生命周期相关*********************/
onMounted(() => {
	refreshTime();
	if (props.dynamic) {
		timer = setInterval(refreshTime, 1000); // 每秒刷新时间戳
	}
});

onBeforeUnmount(() => {
	if (timer) {
		clearInterval(timer);
		timer = null;
	}
});
</script>

<style lang="scss" scoped>
.xmky-watermark {
	position: fixed;
	top: 0;
	left: 0;
	right: 0;
	bottom: 0;
	z-index: 999;
	display: flex;
	flex-direction: column;
	justify-content: space-around;
	pointer-events: none; // H5生效；小程序端水印元素无事件绑定，对答题操作影响极小

	.xmky-watermark__row {
		display: flex;
		justify-content: space-around;

		.xmky-watermark__item {
			display: flex;
			flex-direction: column;
			align-items: center;
			transform: rotate(-25deg);

			.xmky-watermark__text {
				font-size: 24rpx;
				color: rgba(0, 0, 0, 0.15); // 需保证手机拍照可见
				white-space: nowrap;
				line-height: 36rpx;
			}
		}
	}
}
</style>
