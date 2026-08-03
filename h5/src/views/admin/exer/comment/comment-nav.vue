<template>
    <div class="comment-nav">
        <RouterView></RouterView>
    </div>
</template>
<script lang="ts" setup>
import { onMounted } from 'vue'

/************************变量定义相关***********************/

/************************组件生命周期相关*********************/
onMounted(async () => {

})

</script>
<style lang="scss" scoped>
.comment-nav {
    display: flex;

    background-color: #FFFFFF;
    border-radius: 15px 15px 15px 15px;
    margin-bottom: 20px;
    width: 1200px;
    margin: 30px auto;
}
</style>
