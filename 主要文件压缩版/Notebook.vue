<template>
  <a-layout style="min-height: 100vh">
    <a-layout-header class="header">
      <div class="logo">考研墙 - {{ typeName }}</div>
      <a-button type="link" @click="$router.push('/')" style="color: #fff">返回首页</a-button>
    </a-layout-header>

    <a-layout-content class="notebook-content">
      <div class="notebook-container">
        <div class="page-header">
          <a-typography-title :level="3">我的{{ typeName }}</a-typography-title>
          <p class="subtitle">共 {{ dataList.length }} 道经典题目，温故而知新 [cite: 15, 38]</p>
        </div>

        <a-spin :spinning="loading">
          <div v-if="dataList.length > 0">
            <a-card v-for="(q, index) in dataList" :key="q.id" class="q-card" hoverable>
              <div class="q-title">
                <a-tag color="blue">NO. {{ index + 1 }}</a-tag>
                <span v-html="q.content"></span>
              </div>
              <a-divider />
              <div class="q-actions">
                <a-button type="primary" size="small" @click="q.show = !q.show">
                  {{ q.show ? '收起解析' : '查看答案' }}
                </a-button>
                <a-button type="link" danger size="small" @click="removeRecord(q.id)">移除记录</a-button>
              </div>
              <div v-if="q.show" class="q-ans-box">
                <p><strong>【答案】</strong><span v-html="q.answer"></span></p>
                <p><strong>【解析】</strong><span v-html="q.explanation"></span></p>
              </div>
            </a-card>
          </div>
          <a-empty v-else :description="'你的' + typeName + '还是空的哦'" />
        </a-spin>
      </div>
    </a-layout-content>
  </a-layout>
</template>

<script setup>
import { ref, onMounted, computed, watch } from 'vue'
import { useRoute } from 'vue-router'
import { message } from 'ant-design-vue'
import request from '../utils/request'

const route = useRoute()
const loading = ref(false)
const dataList = ref([])
const currentUser = JSON.parse(localStorage.getItem('user'))

const typeName = computed(() => route.params.type === 'wrong' ? '错题本' : '收藏夹')

const fetchData = async () => {
  if (!currentUser) return
  loading.value = true
  const api = route.params.type === 'wrong' ? `/user-question/wrong-list/${currentUser.id}` : `/user-question/favorite-list/${currentUser.id}`
  try {
    const res = await request.get(api)
    dataList.value = res.map(item => ({ ...item, show: false }))
  } finally {
    loading.value = false
  }
}

// 监听路由变化，方便在错题本和收藏夹之间切换
watch(() => route.params.type, () => fetchData())
onMounted(() => fetchData())

const removeRecord = async (qId) => {
  message.info('功能开发中：移除操作将修改数据库状态位')
  // 逻辑：调用 mark-wrong 或 favorite 接口将状态设为 0 即可
}
</script>

<style scoped>
.header { background: #1890ff; display: flex; justify-content: space-between; align-items: center; padding: 0 40px; }
.logo { font-size: 18px; font-weight: bold; color: #fff; }
.notebook-content { padding: 40px; background: #f0f2f5; display: flex; justify-content: center; }
.notebook-container { width: 100%; max-width: 800px; }
.page-header { margin-bottom: 32px; text-align: center; }
.subtitle { color: #8c8c8c; }
.q-card { margin-bottom: 20px; border-radius: 8px; }
.q-title { font-size: 16px; line-height: 1.8; }
.q-actions { margin-top: 16px; display: flex; justify-content: space-between; }
.q-ans-box { margin-top: 16px; padding: 16px; background: #f6ffed; border-radius: 4px; border: 1px solid #b7eb8f; }
</style>