<template>
    <slot></slot>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue';
import _ from 'lodash'
import { onBeforeRouteLeave } from 'vue-router';
import { addListener, launch, removeListener, stop } from 'devtools-detector';

/************************变量定义相关***********************/
const emit = defineEmits<{
    (e: 'screenSwitch', content: string): void
    (e: 'hotkey', content: string): void
    (e: 'debug', content: string): void
}>()
const props = defineProps({
    screenSwitch: { type: [Boolean], required: false, default: true }, // 允许切屏
    hotkey: { type: [Boolean], required: false, default: true }, // 允许快捷键
    debug: { type: [Boolean], required: false, default: true }, // 允许浏览器调试
    // pageExit: { type: [Boolean], required: false, default: true }, // 允许页面退出
});

const fileDialogOpen = ref(false) // 文件选择框是否打开中（打开期间暂停blur切屏检测，但visibilitychange检测始终生效）
let fileDialogTimer: ReturnType<typeof setTimeout> | null = null

// 暂停切屏检测（打开文件选择框前调用）：仅暂停blur检测，切标签页/最小化仍会被visibilitychange检测到
function pauseScreenSwitch() {
    if (props.screenSwitch) return
    fileDialogOpen.value = true
    if (fileDialogTimer) clearTimeout(fileDialogTimer)
    fileDialogTimer = setTimeout(() => {
        fileDialogOpen.value = false
        fileDialogTimer = null
        emit('screenSwitch', '文件选择超时') // 超过30秒未完成文件选择，视为切屏作弊
    }, 30 * 1000) // 文件选择框最多豁免30秒
}

// 恢复切屏检测（文件选择框关闭后调用）
function resumeScreenSwitch() {
    fileDialogOpen.value = false
    if (fileDialogTimer) {
        clearTimeout(fileDialogTimer)
        fileDialogTimer = null
    }
}

defineExpose({ pauseScreenSwitch, resumeScreenSwitch })

/************************组件生命周期相关*********************/
onMounted(async () => {
    // 点击上传按钮时自动暂停切屏检测（文件选择框会使浏览器失焦，属于正常操作）
    document.addEventListener('click', handleUploadClick, true)

    // 文件选择框关闭时恢复检测：选择文件后change事件触发
    document.addEventListener('change', handleFileDialogClose, true)

    // 文件选择框关闭时恢复检测：取消选择后窗口重新获得焦点
    window.addEventListener('focus', handleWindowFocusForDialog)

    // if (!props.pageExit) {
    //     window.addEventListener('popstate', handlePopState)
    // }
})

onBeforeUnmount(() => {
    document.removeEventListener('click', handleUploadClick, true)
    document.removeEventListener('change', handleFileDialogClose, true)
    window.removeEventListener('focus', handleWindowFocusForDialog)
    resumeScreenSwitch()

    if (!props.hotkey) {
        document.removeEventListener('contextmenu', handleContextMenu)
        document.removeEventListener('keydown', handleKeyDown)
        document.removeEventListener('copy', handleCopy)
        document.removeEventListener('cut', handleCopy)
        document.removeEventListener('paste', handleCopy)
        document.removeEventListener('touchstart', handleTouch)
    }

    if (!props.debug) {
        stop()
        removeListener(handleDebug)
        document.body.classList.remove('anti-cheat-no-select')
    }

    // if (!props.pageExit) {
    //     window.removeEventListener('popstate', handlePopState)
    // }

    if (!props.screenSwitch) {
        window.removeEventListener('blur', handleWindowBlur)
        document.removeEventListener('visibilitychange', handleVisibilityChange)
    }

})

onBeforeRouteLeave(() => {
    // if (!props.pageExit) {
    //     console.log('不允许离开页面')
    //     return false
    // }
})

/************************事件相关*****************************/
const handleContextMenu = (e: MouseEvent) => {// 右键菜单
    emit('hotkey', '尝试右键菜单')
    e.preventDefault()
}

const handleKeyDown = (e: KeyboardEvent) => {// 快捷键
    if ((e.ctrlKey || e.metaKey) && ['c', 'x', 'v'].includes(e.key.toLowerCase())) {
        emit('hotkey', '尝试复制粘贴')
        e.preventDefault()
    }
    if (e.key === 'F12' || e.code === 'F12') {
        emit('hotkey', '尝试f12调试')
        e.preventDefault()
        return false
    }
    if (e.key === 'F5' || e.code === 'F5') {
        emit('hotkey', '尝试f5刷新')
        e.preventDefault()
        return false
    }
    if ((e.ctrlKey || e.metaKey) && e.shiftKey && e.code === 'KeyI') {
        emit('hotkey', '尝试ctrl+shift+i调试')
        e.preventDefault()
    }
}

const handleCopy = (e: ClipboardEvent) => {// 复制
    emit('hotkey', '尝试复制粘贴')
    e.preventDefault()
}

const handleTouch = (e: TouchEvent) => {// 移动端长按
    emit('hotkey', '尝试长按页面')
    e.preventDefault()
}

const handleDebug = (debug: boolean) => {// 调试页面
    if (debug) {
        emit('debug', '尝试debug调试')
        window.location.replace('about:blank');
    }
}

// const handlePopState = () => { // 浏览器前进后退
//     console.log('禁止前进后退')
//     history.pushState(null, '', document.URL);
// };

const handleWindowBlur = () => {// 浏览器外点击
    if (fileDialogOpen.value) return // 文件选择框打开导致的失焦，不判定切屏
    if (document.visibilityState === 'visible') {
        handleScreenSwitch('visible')
    }
}
const handleVisibilityChange = () => {// 标签页切换
    if (document.visibilityState === 'hidden') {
        handleScreenSwitch('hidden')
    }
}

const handleScreenSwitch = _.debounce((type: string) => {// 切屏（防抖）
    if (type === 'visible') {
        emit('screenSwitch', '切屏离开')
    } else {
        emit('screenSwitch', '打开标签页')
    }
}, 2000)

const handleUploadClick = (e: MouseEvent) => {// 点击上传按钮，文件选择框即将打开
    if (props.screenSwitch) return
    const target = e.target as HTMLElement
    if (target.closest('.el-upload')) {
        pauseScreenSwitch()
    }
}

const handleFileDialogClose = (e: Event) => {// 文件选择框关闭（选择了文件）
    if ((e.target as HTMLElement)?.tagName === 'INPUT' && (e.target as HTMLInputElement).type === 'file') {
        resumeScreenSwitch()
    }
}

const handleWindowFocusForDialog = () => {// 文件选择框关闭（取消选择，窗口重新获得焦点）
    if (!fileDialogOpen.value) return
    setTimeout(() => {
        if (fileDialogOpen.value && document.hasFocus()) {
            resumeScreenSwitch()
        }
    }, 2000)
}

/************************监听相关（放到事件后面，没初始化）*****************************/
watch(
    () => props.hotkey,
    () => {
        if (!props.hotkey) {
            document.addEventListener('contextmenu', handleContextMenu)
            document.addEventListener('keydown', handleKeyDown)
            document.addEventListener('copy', handleCopy)
            document.addEventListener('cut', handleCopy)
            document.addEventListener('paste', handleCopy)
            document.addEventListener('touchstart', handleTouch)
        } else {
            document.removeEventListener('contextmenu', handleContextMenu)
            document.removeEventListener('keydown', handleKeyDown)
            document.removeEventListener('copy', handleCopy)
            document.removeEventListener('cut', handleCopy)
            document.removeEventListener('paste', handleCopy)
            document.removeEventListener('touchstart', handleTouch)
        }
    },
    { immediate: true }
);
watch(
    () => props.debug,
    () => {
        if (!props.debug) {
            addListener(isOpen => {
                handleDebug(isOpen)
            });
            launch();
            document.body.classList.add('anti-cheat-no-select') // 禁止选中文字，从根源上限制复制
        } else {
            stop()
            removeListener(handleDebug)
            document.body.classList.remove('anti-cheat-no-select')
        }
    },
    { immediate: true }
);
watch(
    () => props.screenSwitch,
    () => {
        if (!props.screenSwitch) {
            window.addEventListener('blur', handleWindowBlur)
            document.addEventListener('visibilitychange', handleVisibilityChange)
        } else {
            window.removeEventListener('blur', handleWindowBlur)
            document.removeEventListener('visibilitychange', handleVisibilityChange)
        }
    },
    { immediate: true }
);
</script>

<style>
.anti-cheat-no-select,
.anti-cheat-no-select * {
    user-select: none !important;
    -webkit-user-select: none !important;
}

.anti-cheat-no-select input,
.anti-cheat-no-select textarea {
    user-select: auto !important;
    -webkit-user-select: auto !important;
}
</style>