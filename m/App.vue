<script>
// #ifdef MP-WEIXIN
import { BASE_URL } from '@/static/config-wx';
// #endif

export default {
	onLaunch: function () {
		// #ifdef H5
		uni.request({
			url: '/static/config.js?t=' + new Date().getTime(),
			success: (res) => {
				let SERVER = eval(res.data);
				// 规范化地址：去除尾部斜杠，配置时带不带斜杠都不影响使用
				uni.setStorageSync('BASE_URL', SERVER.BASE_URL.replace(/\/+$/, ''));
			},
			fail: (res) => {
				console.log('获取后台地址错误：' + res.errMsg);
			}
		});
		// #endif

		// #ifdef MP-WEIXIN
		// 规范化地址：去除尾部斜杠，配置时带不带斜杠都不影响使用
		uni.setStorageSync('BASE_URL', BASE_URL.replace(/\/+$/, ''));
		// #endif
	},
	onShow: function () {},
	onHide: function () {}
};
</script>

<style>
@import '@/static/font/iconfont.css';

uni-page-body,
page {
	height: 100%;
	background: #f3f6f9;
}
:not(not) {
	box-sizing: border-box;
}
</style>
