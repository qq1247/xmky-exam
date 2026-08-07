<template>
    <div class="exer-nav">
        <xmks-sub-nav :nav-list="navList" @go="$router.push('/exer-list')"></xmks-sub-nav>
    </div>
</template>
<script lang="ts" setup>
import XmksSubNav from '@/components/nav/xmks-sub-nav.vue'
import type { NavLink } from '@/ts/nav/nav'
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'

/************************变量定义相关***********************/
const route = useRoute();// 路由
const navList = ref<NavLink[]>([]);// 导航列表

/************************组件生命周期相关*********************/
onMounted(async () => {
    if (route.path.indexOf('/exer/add') !== -1) {
        navList.value.push(
            { 'title': '设置', 'url': `/exer/add` }
        );
    } if (route.path.indexOf('/exer/comment-nav/list') !== -1) {
        navList.value.push(
            
        );
    } else {
        navList.value.push(
            { 'title': '设置', 'url': `/exer/set/${route.params.id}` },
            { 'title': '统计', 'url': `/exer/statis/${route.params.id}` },
        );
    }
})

</script>
<style lang="scss" scoped>
.exer-nav {
    flex: 1;
    display: flex;
}
</style>
