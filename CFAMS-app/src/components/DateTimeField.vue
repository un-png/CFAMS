<template>
  <view class="field"><text class="label">{{ label }}<text class="required">*</text></text><view class="row">
    <picker class="grow" mode="date" :value="day" @change="setDay"><view class="select">{{ day || '选择日期' }}</view></picker>
    <picker class="grow" mode="time" :value="time" @change="setTime"><view class="select">{{ time || '选择时间' }}</view></picker>
  </view></view>
</template>
<script setup>
import { computed } from 'vue'
const props = defineProps({ modelValue: { type: String, default: '' }, label: String })
const emit = defineEmits(['update:modelValue'])
const day = computed(() => props.modelValue.split(' ')[0] || '')
const time = computed(() => props.modelValue.split(' ')[1]?.slice(0, 5) || '')
function setDay(e) { emit('update:modelValue', `${e.detail.value} ${time.value || '09:00'}:00`) }
function setTime(e) { if (!day.value) return uni.showToast({ title: '请先选择日期', icon: 'none' }); emit('update:modelValue', `${day.value} ${e.detail.value}:00`) }
</script>
