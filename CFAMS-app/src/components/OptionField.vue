<template>
  <view class="field"><text class="label">{{ label }}<text v-if="required" class="required">*</text></text>
    <picker :range="labels" :value="index" :disabled="disabled || !options.length" @change="change">
      <view class="select"><text class="selected-label">{{ selected || (options.length ? '请选择' : '暂无可用选项') }}</text><image class="icon" src="/static/icons/chevron-down.png" mode="aspectFit" /></view>
    </picker>
  </view>
</template>
<script setup>
import { computed } from 'vue'
const props = defineProps({ modelValue: [String, Number], label: String, options: { type: Array, default: () => [] }, required: Boolean, disabled: Boolean })
const emit = defineEmits(['update:modelValue'])
const labels = computed(() => props.options.map(option => String(option.label ?? '')))
const index = computed(() => Math.max(0, props.options.findIndex(o => String(o.value) === String(props.modelValue))))
const selected = computed(() => props.options.find(o => String(o.value) === String(props.modelValue))?.label)
const change = e => {
  const option = props.options[Number(e.detail.value)]
  if (option) emit('update:modelValue', option.value)
}
</script>
