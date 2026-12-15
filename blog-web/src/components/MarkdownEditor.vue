<template>
  <div ref="editorRef" class="md-editor"></div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import Vditor from 'vditor'
import 'vditor/dist/index.css'

/**
 * Vditor 封装。
 * 关键点：
 * 1. 双向绑定用 props.modelValue + emit('update:modelValue')，可直接 v-model
 * 2. 必须 onBeforeUnmount 销毁实例，否则切换页面会内存泄漏
 * 3. cache.enable=false：避免编辑器把草稿写进 localStorage 造成内容错乱
 */
const props = defineProps<{ modelValue: string; height?: number }>()
const emit = defineEmits<{ (e: 'update:modelValue', v: string): void }>()

const editorRef = ref<HTMLElement>()
let vditor: Vditor | null = null

onMounted(() => {
  vditor = new Vditor(editorRef.value!, {
    height: props.height ?? 520,
    value: props.modelValue,
    mode: 'ir',                    // 即时渲染，接近 Typora 体验
    placeholder: '开始写点什么…',
    cache: { enable: false },
    toolbarConfig: { pin: true },
    counter: { enable: true },
    preview: {
      hljs: { style: 'github', lineNumber: true },
      math: { engine: 'KaTeX' }
    },
    input: (v) => emit('update:modelValue', v)
  })
})

// 外部程序化改值时同步（如加载已有文章）
watch(() => props.modelValue, (v) => {
  if (vditor && v !== vditor.getValue()) {
    vditor.setValue(v)
  }
})

onBeforeUnmount(() => {
  vditor?.destroy()
  vditor = null
})
</script>

<style scoped>
.md-editor { border: 1px solid var(--c-border); border-radius: var(--r-card); overflow: hidden; }
</style>