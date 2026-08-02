<template>
    <!-- 水印挂载到body，不在Vue模板内渲染，增加审查元素移除难度 -->
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, watch } from 'vue'

/************************变量定义相关***********************/
const props = defineProps({
    lines: { type: Array as () => string[], required: true }, // 水印内容行（如：考试名称、考生姓名+账号）
    dynamic: { type: Boolean, required: false, default: true }, // 是否显示动态时间
    opacity: { type: Number, required: false, default: 0.15 }, // 透明度（需保证手机拍照可见）
    fontSize: { type: Number, required: false, default: 14 }, // 字号
    angle: { type: Number, required: false, default: -25 }, // 倾斜角度
    gap: { type: Number, required: false, default: 100 }, // 水印间距
})

let watermarkEl: HTMLDivElement | null = null
let timer: ReturnType<typeof setInterval> | null = null
let observer: MutationObserver | null = null
let guardActive = false // 防止observer回调中重复挂载

/************************事件相关*****************************/
// Canvas生成水印平铺单元
function generateWatermark(texts: string[]): string {
    const canvas = document.createElement('canvas')
    const ctx = canvas.getContext('2d')!

    // 计算单元尺寸：根据文字长度自适应
    ctx.font = `${props.fontSize}px Microsoft YaHei`
    const maxWidth = Math.max(...texts.map(text => ctx.measureText(text).width))
    const unitWidth = Math.ceil(maxWidth + props.gap)
    const unitHeight = Math.ceil(texts.length * (props.fontSize + 6) + props.gap)

    canvas.width = unitWidth
    canvas.height = unitHeight

    ctx.font = `${props.fontSize}px Microsoft YaHei`
    ctx.fillStyle = `rgba(0, 0, 0, ${props.opacity})`
    ctx.textAlign = 'center'
    ctx.textBaseline = 'middle'

    // 旋转绘制
    ctx.translate(unitWidth / 2, unitHeight / 2)
    ctx.rotate((props.angle * Math.PI) / 180)
    texts.forEach((text, i) => {
        const offsetY = (i - (texts.length - 1) / 2) * (props.fontSize + 6)
        ctx.fillText(text, 0, offsetY)
    })

    return canvas.toDataURL()
}

// 渲染水印
function render() {
    if (!watermarkEl) return
    const now = new Date()
    const date = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`
    const time = `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}:${String(now.getSeconds()).padStart(2, '0')}`
    const texts = props.dynamic ? [...props.lines, `${date} ${time}`] : [...props.lines]
    watermarkEl.style.backgroundImage = `url(${generateWatermark(texts)})`
}

// 挂载水印元素到body
function mount() {
    if (watermarkEl && document.body.contains(watermarkEl)) return
    watermarkEl = document.createElement('div')
    watermarkEl.setAttribute('id', 'exam-watermark')
    Object.assign(watermarkEl.style, {
        position: 'fixed',
        top: '0',
        left: '0',
        width: '100vw',
        height: '100vh',
        pointerEvents: 'none',
        zIndex: '9999',
        backgroundRepeat: 'repeat',
        userSelect: 'none',
    })
    render()
    document.body.appendChild(watermarkEl)
}

// 防删除保护：MutationObserver监控body子节点变化，水印被删除或篡改时立即重建
function setupGuard() {
    observer = new MutationObserver((mutations) => {
        if (guardActive) return
        guardActive = true
        for (const mutation of mutations) {
            for (const node of Array.from(mutation.removedNodes)) {
                if (node === watermarkEl) {
                    watermarkEl = null
                    mount()
                    break
                }
            }
        }
        // 检测样式篡改
        if (watermarkEl && document.body.contains(watermarkEl)) {
            if (watermarkEl.style.display === 'none' || watermarkEl.style.visibility === 'hidden' || watermarkEl.style.opacity === '0') {
                watermarkEl.style.display = ''
                watermarkEl.style.visibility = ''
                watermarkEl.style.opacity = ''
                render()
            }
        }
        guardActive = false
    })
    observer.observe(document.body, { childList: true, subtree: false })
}

// 销毁水印
function destroy() {
    if (timer) {
        clearInterval(timer)
        timer = null
    }
    if (observer) {
        observer.disconnect()
        observer = null
    }
    if (watermarkEl) {
        watermarkEl.remove()
        watermarkEl = null
    }
}

/************************组件生命周期相关*********************/
onMounted(() => {
    mount()
    setupGuard()
    if (props.dynamic) {
        timer = setInterval(render, 1000) // 每秒刷新时间戳
    }
})

onBeforeUnmount(() => {
    destroy()
})

/************************监听相关*****************************/
watch(() => props.lines, () => {
    render()
}, { deep: true })
</script>
