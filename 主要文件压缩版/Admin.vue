<template>
  <a-layout style="min-height: 100vh">
    <a-layout-header class="admin-header">
      <div class="logo">考研墙 - 管理员控制台</div>
      <div class="header-right"><a-button type="primary" ghost @click="$router.push('/')">返回前台</a-button></div>
    </a-layout-header>

    <a-layout>
      <a-layout-sider width="220" theme="dark">
        <a-menu v-model:selectedKeys="activeMenu" theme="dark" mode="inline">
          <a-menu-item key="category">📁 章节目录管理</a-menu-item>
          <a-menu-item key="knowledge">💡 知识点库管理</a-menu-item>
          <a-menu-item key="question">📝 题库录入与管理</a-menu-item>
          <a-menu-item key="correction">🔔 纠错反馈处理</a-menu-item>
          <a-menu-item key="user">👥 用户账号管理</a-menu-item>
        </a-menu>
      </a-layout-sider>

      <a-layout-content class="admin-content">
        <div v-show="activeMenu[0] === 'category'" class="admin-panel">
          <div class="action-bar">
            <h2>章节目录管理</h2>
            <div class="action-right">
              <a-input-search v-model:value="searchCat" placeholder="搜索章节名称..." style="width: 200px; margin-right: 10px;" allow-clear />
              <a-button type="primary" @click="openCatModal(null, 'add')">+ 新增顶级章节</a-button>
            </div>
          </div>
          <div class="tree-admin-container">
            <a-tree v-if="filteredTreeData.length > 0" :tree-data="filteredTreeData" :field-names="{ title: 'name', key: 'id', children: 'children' }" default-expand-all class="admin-custom-tree">
              <template #title="nodeData">
                <div class="tree-node-admin">
                  <span class="node-title">
                    <span v-html="highlightText(nodeData.dataRef?.name || nodeData.name, searchCat)"></span>
                    <span style="color:#bfbfbf;font-size:12px;margin-left:5px;">(ID: {{ nodeData.dataRef?.id || nodeData.key }})</span>
                  </span>
                  <div class="node-actions-visible">
                    <a-button type="link" size="small" @click.stop="openCatModal(nodeData, 'add-sub')">➕ 添加子节</a-button>
                    <a-button type="link" size="small" @click.stop="openCatModal(nodeData, 'edit')">✏️ 编辑</a-button>
                    <a-popconfirm title="确定彻底删除此章节吗？" @confirm="deleteCat(nodeData)"><a-button type="link" danger size="small" @click.stop>🗑️ 删除</a-button></a-popconfirm>
                  </div>
                </div>
              </template>
            </a-tree>
            <a-empty v-else description="未找到匹配的章节" />
          </div>
        </div>

        <div v-show="activeMenu[0] === 'knowledge'" class="admin-panel">
          <div class="action-bar">
            <h2>知识点库管理</h2>
            <div class="action-right">
              <a-tree-select v-model:value="selectedKpCategory" :tree-data="leafOnlyTreeData" :field-names="{ label: 'name', value: 'id' }" style="width: 200px; margin-right: 10px;" placeholder="筛选所属章节" @change="loadKpList" tree-default-expand-all />
              <a-input-search v-model:value="searchKp" placeholder="搜索标题或内容..." style="width: 200px; margin-right: 10px;" allow-clear />
              <a-button type="primary" @click="openKpModal(null)" :disabled="!selectedKpCategory">+ 添加知识点</a-button>
            </div>
          </div>
          <a-table :dataSource="filteredKpList" :columns="kpColumns" rowKey="id" bordered :loading="kpLoading">
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'content'"><div class="q-content-preview">{{ record.content.replace(/<[^>]+>/g, '') }}</div></template>
              <template v-if="column.key === 'action'">
                <a-button type="link" @click="openKpModal(record)">编辑</a-button>
                <a-popconfirm title="删除此知识点？" @confirm="deleteKp(record.id)"><a-button type="link" danger>删除</a-button></a-popconfirm>
              </template>
            </template>
          </a-table>
        </div>

        <div v-show="activeMenu[0] === 'question'" class="admin-panel">
          <div class="action-bar">
            <h2>题库管理</h2>
            <div style="display: flex; gap: 12px; align-items: center;">
              <a-input-search v-model:value="searchQ" placeholder="搜题目ID或内容..." style="width: 200px;" allow-clear />
              <a-button @click="downloadTemplate">📥 下载模板</a-button>
              <a-upload name="file" :customRequest="handleExcelImport" :showUploadList="false" accept=".csv">
                <a-button type="primary" style="background-color: #52c41a; border-color: #52c41a;">📤 批量导入</a-button>
              </a-upload>
              <a-button type="primary" @click="openQuestionModal(null)">+ 录入</a-button>
            </div>
          </div>
          <a-table :dataSource="filteredQuestionList" :columns="qColumns" rowKey="id" bordered :loading="qLoading" :pagination="{ pageSize: 8 }">
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'type'"><a-tag :color="record.type === 1 ? 'blue' : 'green'">{{ record.type === 1 ? '单选' : '简答' }}</a-tag></template>
              <template v-if="column.key === 'content'"><div class="q-content-preview">{{ record.content.replace(/<[^>]+>/g, '') }}</div></template>
              <template v-if="column.key === 'action'">
                <a-button type="link" @click="openQuestionModal(record)">编辑</a-button>
                <a-popconfirm title="彻底删除该题目？" @confirm="deleteQuestion(record.id)"><a-button type="link" danger>删除</a-button></a-popconfirm>
              </template>
            </template>
          </a-table>
        </div>

        <div v-show="activeMenu[0] === 'correction'" class="admin-panel">
          <div class="action-bar">
            <h2>🔔 用户纠错反馈处理</h2>
            <div class="action-right">
              <a-input-search v-model:value="searchCorrection" placeholder="搜题目ID或原因..." style="width: 200px; margin-right: 10px;" allow-clear />
              <a-button type="primary" @click="loadCorrections" :loading="correctionLoading">刷新列表</a-button>
            </div>
          </div>
          <a-table :dataSource="filteredCorrectionList" :columns="correctionColumns" rowKey="id" bordered :loading="correctionLoading">
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'reason'">
                <div style="color: #ff4d4f; font-weight: bold;">{{ record.reason }}</div>
              </template>
              <template v-if="column.key === 'action'">
                <a-button type="link" @click="quickEditQuestion(record.questionId)">✏️ 快捷修改原题</a-button>
                <a-popconfirm title="确认已解决该问题并清除此反馈记录？" @confirm="resolveCorrection(record.id)">
                  <a-button type="link" style="color: #52c41a;">✅ 标为已处理</a-button>
                </a-popconfirm>
              </template>
            </template>
          </a-table>
        </div>

        <div v-show="activeMenu[0] === 'user'" class="admin-panel">
          <div class="action-bar">
            <h2>👥 系统用户账号管理</h2>
            <div class="action-right">
              <a-input-search v-model:value="searchUser" placeholder="搜账号/昵称/手机..." style="width: 220px; margin-right: 10px;" allow-clear />
              <a-button type="primary" @click="loadUsers" :loading="userLoading">刷新用户列表</a-button>
            </div>
          </div>
          <a-table :dataSource="filteredUserList" :columns="userColumns" rowKey="id" bordered :loading="userLoading">
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'avatar'">
                <a-avatar :src="record.avatar" style="background-color: #1890ff;">
                  {{ (record.nickname || record.username)?.charAt(0)?.toUpperCase() || 'U' }}
                </a-avatar>
              </template>
              <template v-if="column.key === 'role'">
                <a-tag :color="record.role === 1 ? 'red' : 'blue'">
                  {{ record.role === 1 ? '👨‍💻 管理员' : '👤 普通用户' }}
                </a-tag>
              </template>
              <template v-if="column.key === 'action'">
                <a-button type="link" @click="openUserEditModal(record)">编辑</a-button>
                <a-popconfirm title="危险操作！确定删除该用户及其产生的所有数据吗？" @confirm="deleteUser(record.id)">
                  <a-button type="link" danger>删除</a-button>
                </a-popconfirm>
              </template>
            </template>
          </a-table>
        </div>
        </a-layout-content>
    </a-layout>

    <a-modal v-model:open="catModalVisible" :title="catModalTitle" @ok="saveCategory" :width="500" centered>
      <a-form layout="vertical">
        <a-form-item label="归属父级" required>
          <a-tree-select v-model:value="catForm.parentId" :tree-data="catTreeOptions" :field-names="{ label: 'name', value: 'id' }" tree-default-expand-all />
        </a-form-item>
        <a-form-item label="章节名称" required><a-input v-model:value="catForm.name" placeholder="请输入你要添加的章节名字" /></a-form-item>
      </a-form>
    </a-modal>

    <a-modal v-model:open="kpModalVisible" :title="kpForm.id ? '编辑知识点' : '新增知识点'" @ok="saveKp" :width="900" centered>
      <a-form layout="vertical">
        <a-row :gutter="16">
          <a-col :span="12">
            <a-form-item label="所属章节 (仅限底层子节)" required>
              <a-tree-select v-model:value="kpForm.categoryId" :tree-data="leafOnlyTreeData" :field-names="{ label: 'name', value: 'id' }" tree-default-expand-all />
            </a-form-item>
          </a-col>
          <a-col :span="12"><a-form-item label="知识点标题" required><a-input v-model:value="kpForm.title" placeholder="如：导数公式" /></a-form-item></a-col>
        </a-row>
        <a-form-item label="核心内容 (支持公式与专业排版)" required>
          <div style="border: 1px solid #ccc; border-radius: 4px;">
            <Toolbar style="border-bottom: 1px solid #ccc" :editor="editorRefKp" :defaultConfig="toolbarConfig" :mode="mode" />
            <Editor style="height: 350px; overflow-y: hidden;" v-model="kpForm.content" :defaultConfig="editorConfig" :mode="mode" @onCreated="handleCreatedKp" />
          </div>
        </a-form-item>
      </a-form>
    </a-modal>

    <a-modal v-model:open="qModalVisible" :title="qForm.id ? '编辑题目' : '录入新题目'" @ok="saveQuestion" :width="900" centered>
      <a-form layout="vertical">
        <a-row :gutter="16">
          <a-col :span="12">
            <a-form-item label="归属章节 (仅限底层子节)" required>
              <a-tree-select v-model:value="qForm.categoryId" :tree-data="leafOnlyTreeData" :field-names="{ label: 'name', value: 'id' }" tree-default-expand-all />
            </a-form-item>
          </a-col>
          <a-col :span="12"><a-form-item label="题目类型" required><a-radio-group v-model:value="qForm.type" button-style="solid"><a-radio-button :value="0">简答题</a-radio-button><a-radio-button :value="1">单选题</a-radio-button></a-radio-group></a-form-item></a-col>
        </a-row>

        <a-form-item label="题目正文" required>
          <div style="border: 1px solid #ccc; border-radius: 4px;">
            <Toolbar style="border-bottom: 1px solid #ccc" :editor="editorRefQ" :defaultConfig="toolbarConfig" :mode="mode" />
            <Editor style="height: 250px; overflow-y: hidden;" v-model="qForm.content" :defaultConfig="editorConfig" :mode="mode" @onCreated="handleCreatedQ" />
          </div>
        </a-form-item>

        <div v-if="qForm.type === 1" class="options-inputs">
          <a-row :gutter="16">
            <a-col :span="12"><a-form-item label="选项 A"><a-input v-model:value="qForm.optionA" placeholder="可用 \(公式\) 格式" /></a-form-item></a-col>
            <a-col :span="12"><a-form-item label="选项 B"><a-input v-model:value="qForm.optionB" /></a-form-item></a-col>
            <a-col :span="12"><a-form-item label="选项 C"><a-input v-model:value="qForm.optionC" /></a-form-item></a-col>
            <a-col :span="12"><a-form-item label="选项 D"><a-input v-model:value="qForm.optionD" /></a-form-item></a-col>
          </a-row>
        </div>

        <a-form-item label="标准答案"><a-textarea v-model:value="qForm.answer" :rows="2" /></a-form-item>
        <a-form-item label="详细解析"><a-textarea v-model:value="qForm.explanation" :rows="4" /></a-form-item>
        <a-row :gutter="16">
          <a-col :span="16"><a-form-item label="视频讲解链接"><a-input v-model:value="qForm.videoUrl" /></a-form-item></a-col>
          <a-col :span="8"><a-form-item label="空降时间戳(秒)"><a-input-number v-model:value="qForm.videoTimestamp" style="width: 100%" /></a-form-item></a-col>
        </a-row>
      </a-form>
    </a-modal>

    <a-modal v-model:open="userModalVisible" title="强制修改用户信息" @ok="saveSystemUser" :width="500" centered>
      <a-form layout="vertical">
        <a-form-item label="系统角色">
          <a-radio-group v-model:value="userEditForm.role" button-style="solid">
            <a-radio-button :value="0">普通用户</a-radio-button>
            <a-radio-button :value="1">超级管理员</a-radio-button>
          </a-radio-group>
          <div style="font-size: 12px; color: #ff4d4f; margin-top: 5px;" v-if="userEditForm.role === 1">⚠️ 赋予管理员权限后，该用户可进入后台操作所有数据</div>
        </a-form-item>
        
        <a-row :gutter="16">
          <a-col :span="12">
            <a-form-item label="登录账号"><a-input v-model:value="userEditForm.username" disabled style="background-color: #f5f5f5;" /></a-form-item>
          </a-col>
          
        </a-row>
        
        <a-form-item label="显示昵称"><a-input v-model:value="userEditForm.nickname" /></a-form-item>
        <a-form-item label="手机号"><a-input v-model:value="userEditForm.phone" /></a-form-item>
      </a-form>
    </a-modal>
    </a-layout>
</template>

<script setup>
import { ref, computed, onMounted, shallowRef, onBeforeUnmount } from 'vue'
import { message } from 'ant-design-vue'
import { useRouter } from 'vue-router'
import request from '../utils/request'

import '@wangeditor/editor/dist/css/style.css'
import { Editor, Toolbar } from '@wangeditor/editor-for-vue'
import { Boot } from '@wangeditor/editor'
import formulaModule from '@wangeditor/plugin-formula'

try { if (Boot.plugins.findIndex(p => p.name === 'formula') === -1) Boot.registerModule(formulaModule) } catch (e) {}

const router = useRouter(); 
const editorRefKp = shallowRef(); const editorRefQ = shallowRef();
const mode = 'default';
const toolbarConfig = { insertKeys: { index: 0, keys: ['insertFormula'] } } 
const editorConfig = { placeholder: '支持数学公式，点击工具栏 f(x) 图标即可插入...', hoverbarKeys: { formula: { menuKeys: ['editFormula'] } } }

const handleCreatedKp = (editor) => { editorRefKp.value = editor }
const handleCreatedQ = (editor) => { editorRefQ.value = editor }
onBeforeUnmount(() => { 
  if (editorRefKp.value) editorRefKp.value.destroy(); 
  if (editorRefQ.value) editorRefQ.value.destroy(); 
})

// ================= 搜索状态变量 =================
const searchCat = ref('');
const searchKp = ref('');
const searchQ = ref('');
const searchCorrection = ref('');
const searchUser = ref('');
// ===============================================

const activeMenu = ref(['category']); const treeData = ref([])
const catModalVisible = ref(false); const catForm = ref({ id: null, parentId: 0, name: '' }); const catModalTitle = ref('添加章节');

const disableParentNodes = (data) => {
  return data.map(item => {
    const node = { ...item };
    if (node.children && node.children.length > 0) {
      node.disabled = true;
      node.children = disableParentNodes(node.children); 
    }
    return node;
  });
};

// ================= 章节搜索与高亮逻辑 =================
// 递归过滤树结构
const filterTree = (nodes, keyword) => {
  if (!keyword) return nodes;
  return nodes.reduce((acc, node) => {
    const nameMatch = node.name.toLowerCase().includes(keyword.toLowerCase());
    // 递归过滤子节点
    const filteredChildren = node.children ? filterTree(node.children, keyword) : [];
    
    // 如果当前节点匹配，或者子节点有匹配项，则保留该节点
    if (nameMatch || filteredChildren.length > 0) {
      acc.push({
        ...node,
        children: filteredChildren.length > 0 ? filteredChildren : node.children
      });
    }
    return acc;
  }, []);
};

const filteredTreeData = computed(() => {
  return filterTree(treeData.value, searchCat.value);
});

// 高亮关键词辅助函数
const highlightText = (text, keyword) => {
  if (!keyword) return text;
  const regex = new RegExp(`(${keyword})`, 'gi');
  return text.replace(regex, '<span style="color: #ff4d4f; font-weight: bold;">$1</span>');
}
// ====================================================

const catTreeOptions = computed(() => [ { id: 0, name: '【无父级 - 作为顶级章节】' }, ...treeData.value ])
const leafOnlyTreeData = computed(() => disableParentNodes(treeData.value));

const selectedKpCategory = ref(null); const kpList = ref([]); const kpLoading = ref(false);
const kpModalVisible = ref(false); const kpForm = ref({ id: null, categoryId: null, title: '', content: '' });
const kpColumns = [ { title: 'ID', dataIndex: 'id', width: 80 }, { title: '知识点标题', dataIndex: 'title', width: 250 }, { title: '内容', key: 'content', ellipsis: true }, { title: '操作', key: 'action', width: 150 } ]

// ================= 知识点搜索逻辑 =================
const filteredKpList = computed(() => {
  if (!searchKp.value) return kpList.value;
  const kw = searchKp.value.toLowerCase();
  return kpList.value.filter(item => 
    (item.title && item.title.toLowerCase().includes(kw)) ||
    (item.content && item.content.toLowerCase().includes(kw))
  );
});
// =================================================

const qLoading = ref(false); const questionList = ref([]); const qModalVisible = ref(false);
const qForm = ref({ id: null, categoryId: null, type: 0, content: '', optionA: '', optionB: '', optionC: '', optionD: '', answer: '', explanation: '', videoUrl: '', videoTimestamp: 0 })
const qColumns = [ { title: 'ID', dataIndex: 'id', width: 80 }, { title: '类型', key: 'type', width: 100 }, { title: '题目正文', key: 'content', ellipsis: true }, { title: '操作', key: 'action', width: 150 } ]

// ================= 题库搜索逻辑 =================
const filteredQuestionList = computed(() => {
  if (!searchQ.value) return questionList.value;
  const kw = searchQ.value.toLowerCase();
  return questionList.value.filter(item => 
    String(item.id).includes(kw) || 
    (item.content && item.content.toLowerCase().includes(kw)) ||
    (item.explanation && item.explanation.toLowerCase().includes(kw))
  );
});
// ===============================================

const correctionList = ref([]);
const correctionLoading = ref(false);
const correctionColumns = [
  { title: '反馈编号', dataIndex: 'id', width: 100 },
  { title: '报错题目ID', dataIndex: 'questionId', width: 120 },
  { title: '反馈用户ID', dataIndex: 'userId', width: 120 },
  { title: '用户描述的原因 / 建议', key: 'reason', ellipsis: true },
  { title: '操作选项', key: 'action', width: 280 }
];

// ================= 纠错反馈搜索逻辑 =================
const filteredCorrectionList = computed(() => {
  if (!searchCorrection.value) return correctionList.value;
  const kw = searchCorrection.value.toLowerCase();
  return correctionList.value.filter(item => 
    String(item.questionId).includes(kw) ||
    (item.reason && item.reason.toLowerCase().includes(kw))
  );
});
// ===================================================

const loadCorrections = async () => {
  correctionLoading.value = true;
  try { correctionList.value = await request.get('/interaction/corrections') || []; } 
  catch (err) { } finally { correctionLoading.value = false; }
}

const resolveCorrection = async (id) => {
  try { await request.delete(`/interaction/correction/${id}`); message.success('已清除该反馈记录！'); loadCorrections(); } 
  catch (err) { message.error('处理失败'); }
}

const quickEditQuestion = (qId) => {
  const targetQuestion = questionList.value.find(q => q.id === qId);
  if (targetQuestion) { openQuestionModal(targetQuestion); } 
  else { message.warning('无法找到该题目，可能已被删除'); }
}

const userList = ref([]);
const userLoading = ref(false);
const userModalVisible = ref(false);
const userEditForm = ref({});
const userColumns = [
  { title: 'ID', dataIndex: 'id', width: 70 },
  { title: '头像', key: 'avatar', width: 80, align: 'center' },
  { title: '登录账号', dataIndex: 'username', width: 130 },
  { title: '显示昵称', dataIndex: 'nickname', width: 150 },
  { title: '手机号', dataIndex: 'phone', width: 150 },
  { title: '角色权限', key: 'role', width: 120 },
  { title: '操作选项', key: 'action', width: 180 }
];

// ================= 用户搜索逻辑 =================
const filteredUserList = computed(() => {
  if (!searchUser.value) return userList.value;
  const kw = searchUser.value.toLowerCase();
  return userList.value.filter(item => 
    (item.username && item.username.toLowerCase().includes(kw)) ||
    (item.nickname && item.nickname.toLowerCase().includes(kw)) ||
    (item.phone && item.phone.includes(kw))
  );
});
// ===============================================

const loadUsers = async () => {
  userLoading.value = true;
  try {
    userList.value = await request.get('/user/list') || [];
  } catch (err) {
    message.error('获取用户列表失败');
  } finally {
    userLoading.value = false;
  }
}

const openUserEditModal = (record) => {
  userEditForm.value = { ...record, newPassword: '' };
  userModalVisible.value = true;
}

const saveSystemUser = async () => {
  try {
    const payload = { ...userEditForm.value };
    if (payload.newPassword && payload.newPassword.trim() !== '') {
      payload.password = payload.newPassword;
    }
    
    await request.post('/user/admin/update', payload);
    message.success('用户信息已成功更新！');
    userModalVisible.value = false;
    loadUsers(); 
  } catch (err) {
    message.error('保存失败');
  }
}

const deleteUser = async (id) => {
  try {
    await request.delete(`/user/delete/${id}`);
    message.success('用户已彻底删除');
    loadUsers(); 
  } catch (err) {
    message.error('删除失败');
  }
}

onMounted(() => { 
  const userStr = localStorage.getItem('user');
  if (!userStr) { message.error('抱歉，请先登录！'); router.push('/'); return; }
  const user = JSON.parse(userStr);
  if (user.role !== 1) { message.error('越权访问拦截：您不是系统管理员，无权进入后台！'); router.push('/'); return; }
  
  loadTree(); 
  loadAllQuestions(); 
  loadCorrections(); 
  loadUsers(); 
})

const loadTree = async () => { treeData.value = await request.get('/category/tree') }
const loadAllQuestions = async () => { qLoading.value = true; questionList.value = await request.get('/question/all'); qLoading.value = false; }
const loadKpList = async () => { if (!selectedKpCategory.value) return; kpLoading.value = true; kpList.value = await request.get(`/knowledge/list/${selectedKpCategory.value}`) || []; kpLoading.value = false }

const openCatModal = (nodeData, action) => {
  if (action === 'add') { 
    catModalTitle.value = '新增顶级章节';
    catForm.value = { id: null, parentId: 0, name: '' } 
  } 
  else if (action === 'add-sub') { 
    const raw = nodeData?.dataRef || nodeData; 
    catModalTitle.value = `添加子章节 (属于: ${raw?.name || nodeData?.title})`;
    catForm.value = { id: null, parentId: raw?.id || nodeData?.key, name: '' } 
  }
  else if (action === 'edit') { 
    const raw = nodeData?.dataRef || nodeData; 
    catModalTitle.value = '编辑章节';
    catForm.value = { id: raw?.id || nodeData?.key, parentId: raw.parentId || 0, name: raw?.name || nodeData?.title } 
  }
  catModalVisible.value = true
}

const saveCategory = async () => { if (!catForm.value.name) return message.warning('不能为空'); await request.post('/category/save', catForm.value); message.success('保存成功'); catModalVisible.value = false; loadTree() }
const deleteCat = (nodeData) => { const id = nodeData?.dataRef?.id || nodeData?.key; request.delete(`/category/delete/${id}`).then(() => { message.success('删除成功'); loadTree() }) }

const openKpModal = (record) => { kpForm.value = record ? { ...record } : { id: null, categoryId: selectedKpCategory.value, title: '', content: '' }; kpModalVisible.value = true }
const saveKp = async () => { await request.post('/knowledge/save', kpForm.value); message.success('保存成功'); kpModalVisible.value = false; loadKpList() }
const deleteKp = async (id) => { await request.delete(`/knowledge/delete/${id}`); message.success('删除成功'); loadKpList() }

const openQuestionModal = (record) => { 
  qForm.value = record ? { ...record } : { 
    id: null, 
    categoryId: null, 
    type: 0, 
    content: '', 
    optionA: '', optionB: '', optionC: '', optionD: '', 
    answer: '', explanation: '', 
    videoUrl: '', videoTimestamp: 0 
  }; 
  qModalVisible.value = true 
}
const saveQuestion = async () => { 
  if (!qForm.value.categoryId) {
    return message.warning('保存失败：必须选择最底层的【归属章节】！');
  }
  if (!qForm.value.content || qForm.value.content === '<p><br></p>') {
    return message.warning('保存失败：题目正文不能为空！');
  }

  try {
    await request.post('/question/save', qForm.value); 
    message.success('保存成功！'); 
    qModalVisible.value = false; 
    loadAllQuestions();
  } catch (error) {
    console.error("保存异常", error);
  }
}
const deleteQuestion = async (id) => { await request.delete(`/question/delete/${id}`); message.success('删除成功'); loadAllQuestions() }

const downloadTemplate = () => {
  const BOM = '\uFEFF';
  const headers = ['categoryId(必填)', 'type(0简答/1单选)', 'content(题目)', 'optionA', 'optionB', 'optionC', 'optionD', 'answer(答案)', 'explanation(解析)', 'videoUrl(视频链接)', 'videoTimestamp(空降秒数)'];
  const row1 = ['这里填左侧章节ID', '1', '这是一道单选题', '选项A内容', '选项B内容', '选项C内容', '选项D内容', 'A', '解析内容', 'https://bilibili.com/video/...', '120'];
  const row2 = ['这里填左侧章节ID', '0', '这是一道简答题', '', '', '', '', '标准答案内容', '解析内容', '', '0'];
  const csvContent = BOM + headers.join(',') + '\n' + row1.join(',') + '\n' + row2.join(',');
  const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' });
  const link = document.createElement('a'); link.href = URL.createObjectURL(blob); link.download = '考研墙_题库导入模板.csv'; link.click();
}

const handleExcelImport = async ({ file, onSuccess, onError }) => {
  const formData = new FormData(); formData.append('file', file);
  try {
    message.loading({ content: '正在解析并导入题目...', key: 'import' });
    await request.post('/question/import', formData, { headers: { 'Content-Type': 'multipart/form-data' } });
    message.success({ content: '批量导入成功！', key: 'import' }); onSuccess(); loadAllQuestions();
  } catch (error) { message.error({ content: '导入失败', key: 'import' }); onError(error); }
}
</script>

<style scoped>
.admin-header { background: #001529; padding: 0 24px; display: flex; justify-content: space-between; align-items: center; }
.admin-header .logo { color: #fff; font-size: 20px; font-weight: bold; }
.admin-content { padding: 24px; background: #f0f2f5; height: calc(100vh - 64px); overflow-y: auto; }
.admin-panel { background: #fff; padding: 24px; border-radius: 8px; min-height: 100%; box-shadow: 0 1px 4px rgba(0,0,0,0.05); }
.action-bar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; padding-bottom: 16px; border-bottom: 1px solid #f0f0f0; }
.action-right { display: flex; align-items: center; }
.action-bar h2 { margin: 0; color: #1890ff; font-weight: bold; }
.tree-admin-container { background: #fafafa; padding: 20px; border-radius: 8px; border: 1px solid #eee; }
.admin-custom-tree :deep(.ant-tree-title) { width: 100%; display: block; }
.admin-custom-tree :deep(.ant-tree-node-content-wrapper) { width: calc(100% - 24px); padding: 4px 8px; }
.tree-node-admin { display: flex; justify-content: space-between; align-items: center; width: 100%; }
.node-title { font-size: 15px; color: #333; font-weight: 500; }
.node-actions-visible { display: flex; align-items: center; gap: 8px; }
.options-inputs { background: #fafafa; padding: 16px 16px 0; border-radius: 8px; margin-bottom: 24px; border: 1px dashed #d9d9d9; }
.q-content-preview { max-height: 60px; overflow: hidden; text-overflow: ellipsis; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; }
</style>