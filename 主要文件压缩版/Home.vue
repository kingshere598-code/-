<template>
  <a-layout style="min-height: 100vh; background: transparent; position: relative;" :class="{ 'dark-theme': isDarkMode }">
    
    <div class="dynamic-bg">
      <div class="dynamic-blob blob-1"></div>
      <div class="dynamic-blob blob-2"></div>
      <div class="dynamic-blob blob-3"></div>
    </div>

    <a-layout-header class="header-container">
      <div class="header-left">
        <a-button type="text" class="mobile-menu-btn" @click="mobileMenuVisible = true">
          <span style="font-size: 20px;">☰</span>
        </a-button>
        <div class="logo">考研墙</div>
      </div>
      
      <div class="header-right">
       

        <a-button type="link" class="nav-link active" @click="goHome">首页</a-button>
        
        <template v-if="currentUser">
          <a-button v-if="currentUser.role === 1" type="primary" danger ghost shape="round" class="admin-btn" @click="$router.push('/admin')">
            ⚙️ <span class="hide-on-mobile">管理员后台</span>
          </a-button>
          <a-button type="link" class="nav-link hide-on-mobile" @click="openNotebook('wrong')">我的错题本</a-button>
          <a-button type="link" class="nav-link hide-on-mobile" @click="openNotebook('favorite')">收藏夹</a-button>
          <div class="user-action-area" @click="openUserModal">
            <a-avatar :size="36" :src="currentUser.avatar" class="user-avatar">
              {{ (currentUser.nickname || currentUser.username).charAt(0).toUpperCase() }}
            </a-avatar>
            <span class="user-name hide-on-mobile">{{ currentUser.nickname || currentUser.username }}</span>
          </div>
          <a-divider type="vertical" class="header-divider hide-on-mobile" />
          <a-button type="link" class="logout-btn hide-on-mobile" @click.stop="logout">退出</a-button>
        </template>
        <a-button v-else type="primary" shape="round" class="login-btn" @click="showLoginModal = true">登录/注册</a-button>
      </div>
    </a-layout-header>

    <a-layout class="main-body">
      <a-layout-sider width="300" class="sider-container desktop-sider" theme="light">
        <div class="sider-title">知识库目录</div>
        <div class="tree-wrapper">
          <a-tree v-if="treeData.length > 0" v-model:selectedKeys="selectedTreeKeys" :tree-data="treeData" :field-names="{ title: 'name', key: 'id', children: 'children' }" :default-expand-all="true" class="beautified-tree" @select="onSelectCategory">
            <template #title="{ name, id }">
              <div class="tree-node-content">
                <span class="node-text">{{ name }}</span>
                <div class="custom-progress-bar" v-if="currentUser">
                  <div class="prog-green" :style="{ width: getProgress(id).green + '%' }"></div>
                  <div class="prog-red" :style="{ width: getProgress(id).red + '%' }"></div>
                </div>
              </div>
            </template>
          </a-tree>
          <div v-else class="empty-tree"><a-empty description="暂无目录数据" /></div>
        </div>
      </a-layout-sider>

      <a-drawer v-model:open="mobileMenuVisible" title="导航目录" placement="left" :width="280" class="mobile-drawer">
        <div style="margin-bottom: 20px; display: flex; gap: 10px; flex-wrap: wrap;" v-if="currentUser">
          <a-button type="dashed" block @click="openNotebook('wrong'); mobileMenuVisible=false">我的错题本</a-button>
          <a-button type="dashed" block @click="openNotebook('favorite'); mobileMenuVisible=false">我的收藏夹</a-button>
          <a-button danger block @click="logout(); mobileMenuVisible=false">退出登录</a-button>
        </div>
        <a-tree v-if="treeData.length > 0" v-model:selectedKeys="selectedTreeKeys" :tree-data="treeData" :field-names="{ title: 'name', key: 'id', children: 'children' }" :default-expand-all="true" class="beautified-tree" @select="onSelectCategory">
          <template #title="{ name }"><span class="node-text">{{ name }}</span></template>
        </a-tree>
      </a-drawer>

      <a-layout-content class="content-container">
        <div v-if="selectedCategory" class="question-board">
          <div class="board-header">
            <div class="board-header-left">
              <h2 class="chapter-title">{{ selectedCategory.name }}</h2>
              <a-button type="primary" ghost shape="round" size="small" @click="openKnowledgeDrawer">📖 知识精要</a-button>
            </div>
            
            <div class="board-header-right">
              <a-radio-group v-model:value="viewMode" button-style="solid" size="middle" class="view-mode-switch">
                <a-radio-button value="list">📜 列表</a-radio-button>
                <a-radio-button value="single">📇 单题</a-radio-button>
              </a-radio-group>

              <div v-if="currentUser" class="smart-filters">
                <span class="filter-icon">⚡ 过滤：</span>
                <a-switch v-model:checked="hideMastered" checked-children="隐掌握" un-checked-children="全显" class="filter-switch" />
                <a-switch v-model:checked="onlyWrong" checked-children="看错题" un-checked-children="全显" class="filter-switch" />
              </div>
              <a-input-search v-model:value="searchKeyword" placeholder="搜索题目..." enter-button @search="onSearch" class="custom-search" />
            </div>
          </div>
          <a-divider class="board-divider" />
          
          <a-spin :spinning="loading">
            <div v-if="displayQuestionList.length > 0 && viewMode === 'list'" class="question-list">
              <a-card v-for="q in displayQuestionList" :key="q.id" :id="'q-' + q.id" class="question-card" :bordered="false" hoverable>
                <div class="q-content">
                  <span class="q-number">{{ q.globalIndex }}. </span>
                  <span class="q-text" v-html="processMath(q.content)"></span> 
                  <span class="q-tag"># {{ selectedCategory.name }}</span>
                  <div v-if="q.type === 1" class="options-grid">
                    <div class="opt-item"><span class="opt-label">A.</span> <span v-html="processMath(q.optionA)"></span></div>
                    <div class="opt-item"><span class="opt-label">B.</span> <span v-html="processMath(q.optionB)"></span></div>
                    <div class="opt-item"><span class="opt-label">C.</span> <span v-html="processMath(q.optionC)"></span></div>
                    <div class="opt-item"><span class="opt-label">D.</span> <span v-html="processMath(q.optionD)"></span></div>
                  </div>
                </div>
                <div class="q-actions-bar">
                  <div class="action-left">
                    <div class="tool-btn-group">
                      <a-button class="tool-btn" :class="{ 'active-blue': q.showAnswer }" @click="toggleAnswer(q)">
                        <span class="emoji"></span> {{ q.showAnswer ? '收起' : '解析' }}
                      </a-button>
                      <a-button class="tool-btn ai-btn" @click="summonAITutor(q)">
                        <span class="emoji"></span> AI解析
                      </a-button>
                      <a-button class="tool-btn" :class="{ 'active-yellow': q.personalNote }" @click="q.showNote = !q.showNote">
                        <span class="emoji"></span> 笔记
                      </a-button>
                      <a-button class="tool-btn" :class="{ 'active-blue': q.showComments }" @click="toggleComments(q)">
                        <span class="emoji"></span> 讨论
                      </a-button>
                      <a-button v-if="q.videoUrl" class="tool-btn video-btn" @click="playVideo(q.videoUrl, q.videoTimestamp)">
                        <span class="emoji"></span> 视频
                      </a-button>
                    </div>
                  </div>
                  <div class="action-right">
                    <div class="status-btn-group">
                      <a-button class="status-btn" :class="{ 'status-green': q.isMastered }" @click="markStatus(q, 'mastered')">
                        <span v-if="q.isMastered">✅ 已掌握</span><span v-else>☑️ 掌握</span>
                      </a-button>
                      <a-button class="status-btn" :class="{ 'status-red': q.isWrong }" @click="markStatus(q, 'unknown')">
                        <span v-if="q.isWrong">❌ 不熟练</span><span v-else>⭕ 不熟练</span>
                      </a-button>
                      <a-button class="status-btn" :class="{ 'status-fav': q.isFavorite }" @click="prepareFavorite(q.id)">
                        ⭐ 收藏
                      </a-button>
                      <a-tooltip title="反馈纠错"><a-button type="text" class="icon-only-btn" @click="handleCorrection(q)">🚩</a-button></a-tooltip>
                    </div>
                  </div>
                </div>
                <div v-if="q.showNote" class="expand-box note-box"><a-textarea v-model:value="q.personalNote" placeholder="输入笔记..." :rows="3" @blur="saveNote(q)" :bordered="false" class="note-textarea" /></div>
                <div v-if="q.showAnswer" class="expand-box answer-box">
                  <div class="ans-line"><strong>【正确答案】</strong> <span v-html="processMath(q.answer)"></span></div>
                  <div class="exp-line"><strong>【文字解析】</strong> <span v-html="processMath(q.explanation)"></span></div>
                </div>
                <div v-if="q.showComments" class="elegant-comment-section">
                  <div class="elegant-comment-list">
                    <div v-for="c in q.comments" :key="c.id" class="elegant-comment-item">
                      <a-avatar :src="c.avatar" :size="36" class="cmt-avatar">{{ c.username?.charAt(0).toUpperCase() || 'U' }}</a-avatar>
                      <div class="cmt-main">
                        <div class="cmt-meta"><span class="cmt-username">{{ c.username }}</span><span class="cmt-time">{{ c.createTime }}</span></div>
                        <div class="cmt-content">{{ c.content }}</div>
                      </div>
                    </div>
                  </div>
                  <div class="elegant-comment-input-box">
                    <a-input v-model:value="q.newComment" placeholder="善语结善缘..." class="cmt-input" @pressEnter="postComment(q)" />
                    <a-button type="primary" shape="round" @click="postComment(q)" :disabled="!q.newComment?.trim()">发布</a-button>
                  </div>
                </div>
              </a-card>
              <div v-if="total > 0" class="pagination-wrapper">
                <a-pagination v-model:current="currentPage" v-model:pageSize="pageSize" :total="total" show-size-changer @change="onPageChange" @showSizeChange="onPageChange" />
              </div>
            </div>

            <div v-else-if="displayQuestionList.length > 0 && viewMode === 'single'" class="single-view-container">
              <a-card :key="currentSingleQ.id" :id="'q-' + currentSingleQ.id" class="question-card single-card" :bordered="false">
                <template #title>
                  <div style="display: flex; justify-content: space-between; align-items: center;">
                    <div><span class="q-number">{{ currentSingleQ.globalIndex }}. </span><span class="q-tag"># {{ selectedCategory.name }}</span></div>
                    <div class="single-progress">本页进度: {{ currentSingleIndex + 1 }} / {{ displayQuestionList.length }}</div>
                  </div>
                </template>
                <div class="q-content">
                  <span class="q-text" v-html="processMath(currentSingleQ.content)"></span> 
                  <div v-if="currentSingleQ.type === 1" class="options-grid single-options">
                    <div class="opt-item"><span class="opt-label">A.</span> <span v-html="processMath(currentSingleQ.optionA)"></span></div>
                    <div class="opt-item"><span class="opt-label">B.</span> <span v-html="processMath(currentSingleQ.optionB)"></span></div>
                    <div class="opt-item"><span class="opt-label">C.</span> <span v-html="processMath(currentSingleQ.optionC)"></span></div>
                    <div class="opt-item"><span class="opt-label">D.</span> <span v-html="processMath(currentSingleQ.optionD)"></span></div>
                  </div>
                </div>
                <div class="q-actions-bar">
                  <div class="action-left">
                    <div class="tool-btn-group">
                      <a-button class="tool-btn" :class="{ 'active-blue': currentSingleQ.showAnswer }" @click="toggleAnswer(currentSingleQ)">
                        <span class="emoji">💡</span> {{ currentSingleQ.showAnswer ? '收起' : '解析' }}
                      </a-button>
                      <a-button class="tool-btn ai-btn" @click="summonAITutor(currentSingleQ)">
                        <span class="emoji">🤖</span> AI 助教
                      </a-button>
                      <a-button class="tool-btn" :class="{ 'active-yellow': currentSingleQ.personalNote }" @click="currentSingleQ.showNote = !currentSingleQ.showNote">
                        <span class="emoji">📓</span> 笔记
                      </a-button>
                      <a-button class="tool-btn" :class="{ 'active-blue': currentSingleQ.showComments }" @click="toggleComments(currentSingleQ)">
                        <span class="emoji">💬</span> 讨论
                      </a-button>
                      <a-button v-if="currentSingleQ.videoUrl" class="tool-btn video-btn" @click="playVideo(currentSingleQ.videoUrl, currentSingleQ.videoTimestamp)">
                        <span class="emoji">▶</span> 视频
                      </a-button>
                    </div>
                  </div>
                  <div class="action-right">
                    <div class="status-btn-group">
                      <a-button class="status-btn" :class="{ 'status-green': currentSingleQ.isMastered }" @click="markStatus(currentSingleQ, 'mastered')">
                        <span v-if="currentSingleQ.isMastered">✅ 已掌握</span><span v-else>☑️ 掌握</span>
                      </a-button>
                      <a-button class="status-btn" :class="{ 'status-red': currentSingleQ.isWrong }" @click="markStatus(currentSingleQ, 'unknown')">
                        <span v-if="currentSingleQ.isWrong">❌ 错题</span><span v-else>⭕ 不熟练</span>
                      </a-button>
                      <a-button class="status-btn" :class="{ 'status-fav': currentSingleQ.isFavorite }" @click="prepareFavorite(currentSingleQ.id)">
                        ⭐ 收藏
                      </a-button>
                      <a-tooltip title="反馈纠错"><a-button type="text" class="icon-only-btn" @click="handleCorrection(currentSingleQ)">🚩</a-button></a-tooltip>
                    </div>
                  </div>
                </div>
                <div v-if="currentSingleQ.showNote" class="expand-box note-box"><a-textarea v-model:value="currentSingleQ.personalNote" placeholder="输入笔记..." :rows="3" @blur="saveNote(currentSingleQ)" :bordered="false" class="note-textarea" /></div>
                <div v-if="currentSingleQ.showAnswer" class="expand-box answer-box">
                  <div class="ans-line"><strong>【正确答案】</strong> <span v-html="processMath(currentSingleQ.answer)"></span></div>
                  <div class="exp-line"><strong>【文字解析】</strong> <span v-html="processMath(currentSingleQ.explanation)"></span></div>
                </div>
                <div v-if="currentSingleQ.showComments" class="elegant-comment-section">
                  <h4 class="comment-title">全部评论</h4>
                  <div class="elegant-comment-list">
                    <div v-for="c in currentSingleQ.comments" :key="c.id" class="elegant-comment-item">
                      <a-avatar :src="c.avatar" :size="36" class="cmt-avatar">{{ c.username?.charAt(0).toUpperCase() || 'U' }}</a-avatar>
                      <div class="cmt-main">
                        <div class="cmt-meta"><span class="cmt-username">{{ c.username }}</span><span class="cmt-time">{{ c.createTime }}</span></div>
                        <div class="cmt-content">{{ c.content }}</div>
                      </div>
                    </div>
                    <a-empty v-if="currentSingleQ.comments && currentSingleQ.comments.length === 0" description="暂无讨论" :image-style="{ height: '60px' }" style="margin: 10px 0;" />
                  </div>
                  <div class="elegant-comment-input-box">
                    <a-input v-model:value="currentSingleQ.newComment" placeholder="善语结善缘..." class="cmt-input" @pressEnter="postComment(currentSingleQ)" />
                    <a-button type="primary" shape="round" @click="postComment(currentSingleQ)" :disabled="!currentSingleQ.newComment?.trim()">发布</a-button>
                  </div>
                </div>
              </a-card>
              <div class="single-nav-bar">
                <a-button shape="round" size="large" @click="handleSinglePrev" :disabled="currentSingleIndex === 0 && currentPage === 1">⬅️ 上一题</a-button>
                <a-select v-model:value="currentPage" size="large" style="width: 120px; text-align: center;" @change="onPageChange(currentPage, pageSize)">
                   <a-select-option v-for="p in Math.ceil(total/pageSize)" :key="p" :value="p">第 {{ p }} 页</a-select-option>
                </a-select>
                <a-button type="primary" shape="round" size="large" @click="handleSingleNext">{{ (currentSingleIndex === displayQuestionList.length - 1) ? '下一页 ⏩' : '下一题 ➡️' }}</a-button>
              </div>
            </div>
            
            <div v-else-if="questionList.length > 0 && displayQuestionList.length === 0" class="empty-state" style="padding: 60px 0;">
              <a-empty description="当前页题目已被过滤隐藏，请翻页或关闭过滤开关" />
            </div>
            <a-empty v-else description="未找到相关题目" class="empty-state" />
          </a-spin>
        </div>
        
        <div v-else class="welcome-board">
          <div v-if="currentUser" class="dashboard-container">
            <h2 class="dash-title">👋 欢迎回来，{{ currentUser.nickname || currentUser.username }}！</h2>
            <div v-if="lastProgress" class="resume-banner" @click="resumeProgress">
              <div class="resume-info">
                <span class="resume-icon">📖</span>
                <span>上次学到：<strong>{{ lastProgress.categoryName }}</strong> (第 {{ lastProgress.page }} 页)</span>
              </div>
              <a-button type="primary" shape="round">一键空降 🚀</a-button>
            </div>
            <div class="stat-cards">
              <div class="stat-card green"><div class="stat-title">已攻克</div><div class="stat-num">{{ userStats.mastered }}</div></div>
              <div class="stat-card red"><div class="stat-title">待解决错题</div><div class="stat-num">{{ userStats.wrong }}</div></div>
              <div class="stat-card yellow"><div class="stat-title">精选收藏</div><div class="stat-num">{{ userStats.favorite }}</div></div>
              <div class="stat-card blue"><div class="stat-title">系统总题库</div><div class="stat-num">{{ userStats.total }}</div></div>
            </div>
            <div class="charts-grid">
              <div class="chart-box pie-chart-box"><h3 class="box-title">整体学习进度</h3><div ref="chartRef" style="width: 100%; height: 300px;"></div></div>
              <div class="chart-box heatmap-box"><h3 class="box-title">活跃热力图</h3><div ref="heatmapRef" style="width: 100%; height: 260px; margin-top: 20px;"></div></div>
            </div>
          </div>
          <div v-else class="welcome-card">
            <h2>欢迎使用考研墙</h2><p>请先登录或从左侧目录选择章节！</p><a-button type="primary" size="large" shape="round" style="margin-top: 20px" @click="showLoginModal = true">登录 / 注册</a-button>
          </div>
        </div>
      </a-layout-content>
    </a-layout>

    <a-drawer v-model:open="aiDrawerVisible" title="🤖 DeepSeek 考研伴学助教" placement="right" :width="500" class="ai-drawer">
      <div class="ai-chat-container">
        <div class="chat-history" ref="chatScrollRef">
          <div v-for="(msg, idx) in aiMessages" :key="idx" :class="['chat-bubble', msg.role]">
            <a-avatar :src="msg.role === 'user' ? currentUser?.avatar : ''" :style="msg.role === 'ai' ? 'background-color: #1890ff;' : 'background-color: #52c41a;'">{{ msg.role === 'user' ? '我' : 'AI' }}</a-avatar>
            <div class="chat-content" v-html="processMath(msg.content)"></div>
          </div>
          <div v-if="isAiTyping" class="chat-bubble ai typing-indicator"><a-avatar style="background-color: #1890ff;">AI</a-avatar><div class="chat-content typing-dots"><span>.</span><span>.</span><span>.</span></div></div>
        </div>
        <div class="chat-input-area">
          <a-textarea v-model:value="aiInput" placeholder="输入你想追问的内容... (回车发送)" :rows="3" @pressEnter.prevent="sendAiMessage" />
          <div style="text-align: right; margin-top: 10px;"><a-button type="primary" shape="round" :loading="isAiTyping" @click="sendAiMessage">发送追问</a-button></div>
        </div>
      </div>
    </a-drawer>

    <a-drawer v-model:open="knowledgeVisible" :title="`${selectedCategory?.name} - 核心知识精要`" placement="right" width="100%" :style="{ maxWidth: '600px' }">
      <a-spin :spinning="knowledgeLoading">
        <div v-if="knowledgeList.length > 0" class="knowledge-list-container">
          <div v-for="(kp, index) in knowledgeList" :key="kp.id" class="kp-card">
            <h3 class="kp-title"><span class="kp-index">Key {{ index + 1 }}</span> {{ kp.title }}</h3>
            <div class="wangeditor-content" v-html="processMath(kp.content)"></div>
          </div>
        </div>
        <div v-else class="empty-knowledge"><a-empty description="老师还在整理本章知识点..." /></div>
      </a-spin>
    </a-drawer>

    <a-modal v-model:open="showUserModal" title="用户设置" :width="450" @ok="saveUserInfo" centered>
      <div class="user-center-form">
        <div class="form-item"><label class="form-label">头像</label><div class="avatar-flex"><a-avatar :size="80" :src="editUserForm.avatar" class="setting-avatar">{{ (editUserForm.nickname || editUserForm.username)?.charAt(0)?.toUpperCase() }}</a-avatar><div class="avatar-info"><a-upload name="avatar" accept="image/*" :show-upload-list="false" :customRequest="customAvatarUpload"><a-button type="link">上传新头像</a-button></a-upload></div></div></div>
        <div class="form-item"><label class="form-label">账号</label><a-input :value="editUserForm.username" disabled /></div>
        <div class="form-item"><label class="form-label">昵称</label><a-input v-model:value="editUserForm.nickname" /></div>
        <div class="form-item"><label class="form-label">手机号</label><a-input v-model:value="editUserForm.phone" /></div>
      </div>
    </a-modal>

    <a-modal v-model:open="favModalVisible" title="添加到收藏夹" :width="400" @ok="confirmFavorite" centered>
      <div style="margin-bottom: 15px;">请选择或新建收藏文件夹：</div>
      <a-radio-group v-model:value="selectedFolderId" style="width: 100%; display: flex; flex-direction: column; gap: 10px;">
        <a-radio :value="0">📂 默认收藏夹</a-radio>
        <a-radio v-for="f in folderList" :key="f.id" :value="f.id">📁 {{ f.name }}</a-radio>
      </a-radio-group>
      <a-divider style="margin: 15px 0;" />
      <div style="display: flex; gap: 10px;">
        <a-input v-model:value="newFolderName" placeholder="输入新文件夹名称" size="small" />
        <a-button type="dashed" size="small" @click="createFolder" :disabled="!newFolderName">新建</a-button>
      </div>
    </a-modal>

    <a-modal v-model:open="nbVisible" :footer="null" :width="1000" centered class="modern-notebook-modal">
      <div class="notebook-container">
        <div class="nb-sidebar">
          <div class="nb-sidebar-header">
            <span class="nb-icon">{{ nbType === 'wrong' ? '📕' : '⭐' }}</span>
            <span class="nb-title">{{ nbType === 'wrong' ? '我的错题本' : '我的收藏夹' }}</span>
          </div>
          
          <div class="folder-list">
            <template v-if="nbType === 'favorite'">
              <div class="folder-item" :class="{ 'active-folder': currentNbFolderId === -1 }" @click="switchNbFolder(-1)">
                <div class="folder-info"><span class="folder-icon">📂</span> 全部收藏</div>
              </div>
              <div class="folder-item" :class="{ 'active-folder': currentNbFolderId === 0 }" @click="switchNbFolder(0)">
                <div class="folder-info"><span class="folder-icon">📁</span> 默认文件夹</div>
              </div>
              <div v-for="f in folderList" :key="f.id" class="folder-item" :class="{ 'active-folder': currentNbFolderId === f.id }" @click="switchNbFolder(f.id)">
                <div class="folder-info"><span class="folder-icon">📁</span> {{ f.name }}</div>
                
              </div>
            </template>
            <template v-else>
              <div class="folder-item active-folder">
                <span class="folder-icon">❌</span> 全部错题
              </div>
            </template>
          </div>
        </div>

        <div class="nb-content">
          <div class="nb-content-header">
            <div class="nb-breadcrumb">
              {{ nbType === 'wrong' ? '全部错题' : (currentNbFolderId === -1 ? '全部收藏' : (currentNbFolderId === 0 ? '默认文件夹' : folderList.find(f => f.id === currentNbFolderId)?.name || '未知文件夹')) }}
              <span class="count-badge">{{ nbFilteredList.length }} 题</span>
            </div>
            <a-input-search v-model:value="nbSearchKeyword" placeholder="在此文件夹内搜索..." style="width: 220px" size="small" />
          </div>

          <div class="nb-scroll-area">
            <div class="nb-card-grid">
              <div v-for="(item, index) in nbFilteredList" :key="item.id" class="nb-card" @click="locateQuestion(item)">
                <div class="nb-card-top">
                  <a-tag :color="item.type === 1 ? 'blue' : 'green'">{{ item.type === 1 ? '单选' : '简答' }}</a-tag>
                  <span class="nb-card-id">#{{ item.id }}</span>
                </div>
                <div class="nb-card-body" v-html="processMath(item.content)"></div>
                <div class="nb-card-footer">
                  <a-button type="primary" size="small" shape="round" @click.stop="locateQuestion(item)">🚀 去复习</a-button>
                  <a-tooltip title="移除此记录">
                    <a-button type="text" danger size="small" shape="circle" @click.stop="removeFromNB(item.id)">🗑️</a-button>
                  </a-tooltip>
                </div>
              </div>
            </div>
            
            <div v-if="nbFilteredList.length === 0" class="nb-empty">
              <a-empty :description="nbSearchKeyword ? '没有搜到相关题目' : '这里空空如也，快去刷题吧！'" />
            </div>
          </div>
        </div>
      </div>
    </a-modal>
    <a-modal v-model:open="showLoginModal" :footer="null" :width="400" centered :maskStyle="{ backdropFilter: 'blur(10px)' }">
      <div class="login-modal-wrapper">
        <a-tabs v-model:activeKey="loginTab" centered class="login-tabs">
          <a-tab-pane key="account" :tab="isRegisterMode ? '账号注册' : '账号登录'">
             <a-form :model="userForm" layout="vertical" @finish="onLoginSubmit">
                <a-form-item name="username" :rules="[{ required: true, message: '请输入账号' }]"><a-input v-model:value="userForm.username" placeholder="用户名/手机号" size="large" /></a-form-item>
                <a-form-item name="password" :rules="[{ required: true, message: '请输入密码' }]"><a-input-password v-model:value="userForm.password" placeholder="密码" size="large" /></a-form-item>
                <a-button type="primary" html-type="submit" block size="large" :loading="submitLoading">{{ isRegisterMode ? '立 即 注 册' : '登 录' }}</a-button>
                <div style="text-align: center; margin-top: 16px;"><a-button type="link" @click="isRegisterMode = !isRegisterMode" style="color: #8c8c8c; font-size: 13px;">{{ isRegisterMode ? '已有账号？去登录' : '没有账号？去注册' }}</a-button></div>
              </a-form>
          </a-tab-pane>
        </a-tabs>
      </div>
    </a-modal>
  </a-layout>
</template>

<script setup>
import { ref, computed, onMounted, nextTick, onBeforeUnmount, watch } from 'vue'
import { message, Modal } from 'ant-design-vue'
import request from '../utils/request'
import * as echarts from 'echarts'

// 1. 基础状态
const viewMode = ref('list'); 
const currentSingleIndex = ref(0); 

const treeData = ref([]); const selectedCategory = ref(null); const questionList = ref([]); const loading = ref(false);
const showLoginModal = ref(false); const showUserModal = ref(false); const currentUser = ref(null);
const loginTab = ref('account'); const submitLoading = ref(false); const userForm = ref({ username: '', password: '' });
const nbVisible = ref(false); const nbType = ref(''); const nbList = ref([]);
const progressMap = ref({});
const knowledgeVisible = ref(false); const knowledgeLoading = ref(false); const knowledgeList = ref([]);
const mobileMenuVisible = ref(false); 

const currentPage = ref(1); const pageSize = ref(10); const total = ref(0); const searchKeyword = ref('');
const userStats = ref({ mastered: 0, wrong: 0, favorite: 0, total: 0 });
const chartRef = ref(null); let chartInstance = null;
const heatmapRef = ref(null); let heatmapInstance = null;
const isRegisterMode = ref(false); const selectedTreeKeys = ref([]);

const hideMastered = ref(false); const onlyWrong = ref(false);

// 2. 计算属性
const displayQuestionList = computed(() => {
  const filtered = questionList.value.filter(q => {
    if (hideMastered.value && q.isMastered) return false;
    if (onlyWrong.value && !q.isWrong) return false;
    return true;
  });
  return filtered;
});

watch(displayQuestionList, (newVal) => {
  if (currentSingleIndex.value >= newVal.length && newVal.length > 0) {
    currentSingleIndex.value = 0;
  }
});

const currentSingleQ = computed(() => {
  return displayQuestionList.value[currentSingleIndex.value] || {};
});

const isDarkMode = ref(localStorage.getItem('examwall_theme') === 'dark');
const applyTheme = () => {
  if (isDarkMode.value) { document.body.classList.add('dark-theme'); } else { document.body.classList.remove('dark-theme'); }
  nextTick(() => {
    if (chartInstance) { chartInstance.dispose(); chartInstance = null; renderChart(); }
    if (heatmapInstance) { heatmapInstance.dispose(); heatmapInstance = null; renderHeatmap(); }
  });
}
const toggleTheme = () => { isDarkMode.value = !isDarkMode.value; localStorage.setItem('examwall_theme', isDarkMode.value ? 'dark' : 'light'); applyTheme(); }

// 3. MathJax 渲染核心
const processMath = (html) => { 
  if (!html) return ''; 
  let res = html.replace(/<span data-w-e-type="formula" data-value="([^"]+)"><\/span>/g, '\\( $1 \\)'); 
  res = res.replace(/\n/g, '<br/>');
  return res;
}

const renderMathJax = () => { 
  nextTick(() => { 
    if (window.MathJax && window.MathJax.typesetPromise) { 
      const targets = [];
      const qList = document.querySelector('.question-list'); 
      const singleView = document.querySelector('.single-view-container');
      const kList = document.querySelector('.knowledge-list-container');
      const nbList = document.querySelector('.nb-content'); 
      const aiChat = document.querySelector('.ai-chat-container');
      
      if (qList) targets.push(qList);
      if (singleView) targets.push(singleView);
      if (kList) targets.push(kList);
      if (nbList) targets.push(nbList);
      if (aiChat) targets.push(aiChat);

      if (targets.length > 0) {
        window.MathJax.typesetPromise(targets).catch(e => console.log(e));
      } else {
        window.MathJax.typesetPromise().catch(e => console.log(e));
      }
    } 
  }); 
}

// 核心修复：监听视图变化自动渲染公式
watch([viewMode, currentSingleIndex], () => {
  renderMathJax();
  setTimeout(renderMathJax, 50); 
  
  if (viewMode.value === 'single') {
    document.querySelector('.content-container')?.scrollTo({ top: 0, behavior: 'smooth' });
  }
});

// 4. 进度与滚动逻辑
const lastProgress = ref(null);
let progressObserver = null;

const setupProgressObserver = () => {
  if (progressObserver) progressObserver.disconnect();
  if (viewMode.value !== 'list') return; 

  progressObserver = new IntersectionObserver((entries) => {
    entries.forEach(entry => {
      if (entry.isIntersecting && currentUser.value && selectedCategory.value) {
        const qId = entry.target.id.replace('q-', '');
        const progress = {
          categoryId: selectedCategory.value.id,
          categoryName: selectedCategory.value.name,
          page: currentPage.value,
          questionId: qId,
        };
        localStorage.setItem(`examwall_progress_${currentUser.value.id}`, JSON.stringify(progress));
      }
    });
  }, { threshold: 0.5 });

  nextTick(() => {
    const cards = document.querySelectorAll('.question-card');
    cards.forEach(card => progressObserver.observe(card));
  });
}

const resumeProgress = async () => {
  if (!lastProgress.value) return;
  const p = lastProgress.value;
  selectedCategory.value = { id: p.categoryId, name: p.categoryName };
  selectedTreeKeys.value = [p.categoryId];
  currentPage.value = p.page;
  viewMode.value = 'list'; 
  await fetchQuestions();
  
  setTimeout(() => {
    const targetEl = document.getElementById(`q-${p.questionId}`);
    if (targetEl) {
      targetEl.scrollIntoView({ behavior: 'smooth', block: 'start' });
      targetEl.classList.add('highlight-target');
      setTimeout(() => targetEl.classList.remove('highlight-target'), 2000);
      message.success('🚀 已为您空降至上次浏览位置！');
    } else {
      message.warning('定位失败，该题目可能已被移动或删除');
    }
  }, 500); 
  lastProgress.value = null; 
}

const handleSingleNext = () => {
  if (currentSingleIndex.value < displayQuestionList.value.length - 1) {
    currentSingleIndex.value++;
  } else {
    const maxPage = Math.ceil(total.value / pageSize.value);
    if (currentPage.value < maxPage) {
      currentPage.value++;
      onPageChange(currentPage.value, pageSize.value);
      currentSingleIndex.value = 0; 
      message.success('已为您自动翻到下一页');
    } else {
      message.info('已经是最后一题啦！');
    }
  }
}

const handleSinglePrev = () => {
  if (currentSingleIndex.value > 0) {
    currentSingleIndex.value--;
  } else if (currentPage.value > 1) {
    currentPage.value--;
    onPageChange(currentPage.value, pageSize.value);
    currentSingleIndex.value = 0; 
  }
}

onBeforeUnmount(() => {
  if (progressObserver) progressObserver.disconnect();
});

onMounted(async () => {
  applyTheme(); 
  const user = localStorage.getItem('user'); 
  if (user) { 
    currentUser.value = JSON.parse(user); 
    loadUserStats(); 
    const savedProgress = localStorage.getItem(`examwall_progress_${currentUser.value.id}`);
    if (savedProgress) lastProgress.value = JSON.parse(savedProgress);
  }
  treeData.value = await request.get('/category/tree');
  window.addEventListener('resize', () => {
    if (chartInstance) chartInstance.resize();
    if (heatmapInstance) heatmapInstance.resize();
  });
})

const goHome = () => { selectedCategory.value = null; selectedTreeKeys.value = []; if (currentUser.value) loadUserStats(); }
const loadUserStats = async () => { if (!currentUser.value) return; try { const res = await request.get(`/user-question/stats/${currentUser.value.id}`); if (res) { userStats.value = res; nextTick(() => { renderChart(); renderHeatmap(); }); } } catch (e) {} }

const renderChart = () => {
  if (!chartRef.value) return;
  if (!chartInstance) chartInstance = echarts.init(chartRef.value, isDarkMode.value ? 'dark' : null);
  const untouched = Math.max(0, userStats.value.total - userStats.value.mastered - userStats.value.wrong);
  chartInstance.setOption({
    backgroundColor: 'transparent', tooltip: { trigger: 'item', formatter: '{b}: {c} 题 ({d}%)' },
    legend: { bottom: '0', left: 'center', textStyle: { color: isDarkMode.value ? '#e0e0e0' : '#333' } }, color: ['#52c41a', '#ff4d4f', isDarkMode.value ? '#303030' : '#e8e8e8'], 
    series: [{ type: 'pie', radius: ['45%', '70%'], itemStyle: { borderRadius: 10, borderColor: isDarkMode.value ? '#1d1d1d' : '#fff', borderWidth: 2 }, label: { show: false }, data: [ { value: userStats.value.mastered, name: '已掌握' }, { value: userStats.value.wrong, name: '错题待攻克' }, { value: untouched, name: '未做新题' } ] }]
  });
}

const getHeatmapData = () => { if (!currentUser.value) return []; const localData = localStorage.getItem(`examwall_heatmap_${currentUser.value.id}`); return Object.keys(localData ? JSON.parse(localData) : {}).map(date => [date, JSON.parse(localData)[date]]); };
const recordTodayActivity = () => { if (!currentUser.value) return; const key = `examwall_heatmap_${currentUser.value.id}`; const dataMap = localStorage.getItem(key) ? JSON.parse(localStorage.getItem(key)) : {}; const dateStr = echarts.time.format(new Date(), '{yyyy}-{MM}-{dd}', false); dataMap[dateStr] = (dataMap[dateStr] || 0) + 1; localStorage.setItem(key, JSON.stringify(dataMap)); if (!selectedCategory.value) renderHeatmap(); };
const renderHeatmap = () => {
  if (!heatmapRef.value) return;
  if (!heatmapInstance) heatmapInstance = echarts.init(heatmapRef.value, isDarkMode.value ? 'dark' : null);
  const today = new Date(); const halfYearAgo = new Date(); halfYearAgo.setMonth(today.getMonth() - 6);
  heatmapInstance.setOption({
    backgroundColor: 'transparent', tooltip: { position: 'top', formatter: p => echarts.time.format(p.data[0], '{yyyy}-{MM}-{dd}', false) + ' : 学习 ' + p.data[1] + ' 次' },
    visualMap: { min: 1, max: 15, type: 'piecewise', orient: 'horizontal', left: 'center', top: 0, textStyle: { color: isDarkMode.value ? '#a6a6a6' : '#8c8c8c', fontSize: 12 }, pieces: [ { min: 10, color: isDarkMode.value ? '#39d353' : '#216e39' }, { min: 6, max: 9, color: isDarkMode.value ? '#26a641' : '#30a14e' }, { min: 3, max: 5, color: isDarkMode.value ? '#006d32' : '#40c463' }, { min: 1, max: 2, color: isDarkMode.value ? '#0e4429' : '#9be9a8' } ] },
    calendar: { top: 50, left: 30, right: 30, cellSize: ['auto', 16], range: [echarts.time.format(halfYearAgo, '{yyyy}-{MM}-{dd}'), echarts.time.format(today, '{yyyy}-{MM}-{dd}')], itemStyle: { borderWidth: 2, borderColor: isDarkMode.value ? '#1d1d1d' : '#fafafa', color: isDarkMode.value ? '#2a2a2a' : '#ebedf0' }, splitLine: { show: false }, yearLabel: { show: false }, dayLabel: { nameMap: ['日', '一', '二', '三', '四', '五', '六'], color: isDarkMode.value ? '#a6a6a6' : '#8c8c8c' }, monthLabel: { nameMap: 'cn', color: isDarkMode.value ? '#a6a6a6' : '#8c8c8c' } },
    series: { type: 'heatmap', coordinateSystem: 'calendar', data: getHeatmapData() } 
  });
}

const openKnowledgeDrawer = async () => { if (!selectedCategory.value) return; knowledgeVisible.value = true; knowledgeLoading.value = true; try { knowledgeList.value = await request.get(`/knowledge/list/${selectedCategory.value.id}`) || []; renderMathJax(); } catch (err) {} finally { knowledgeLoading.value = false; } }
const onLoginSubmit = async () => {
  submitLoading.value = true;
  try {
    if (isRegisterMode.value) {
      await request.post('/user/register', userForm.value);
      message.success('注册成功，请直接登录！');
      isRegisterMode.value = false;
    } else {
      const resData = await request.post('/user/login', userForm.value); 
      if (resData && resData.accessToken) {
        currentUser.value = resData.user; 
        localStorage.setItem('user', JSON.stringify(resData.user)); 
        localStorage.setItem('accessToken', resData.accessToken); 
        localStorage.setItem('refreshToken', resData.refreshToken); 
      } else {
        currentUser.value = resData; 
        localStorage.setItem('user', JSON.stringify(resData)); 
      }
      showLoginModal.value = false; 
      message.success('登录成功，欢迎回来！'); 
      loadUserStats();
      const savedProgress = localStorage.getItem(`examwall_progress_${currentUser.value.id}`);
      if (savedProgress) lastProgress.value = JSON.parse(savedProgress);
    }
  } finally { 
    submitLoading.value = false 
  }
}
const logout = () => { currentUser.value = null; localStorage.removeItem('user'); message.success('已退出') }

const fetchQuestions = async () => {
  if (!selectedCategory.value) return;
  loading.value = true;
  try {
    const res = await request.get('/question/page', { params: { current: currentPage.value, size: pageSize.value, categoryId: selectedCategory.value.id, keyword: searchKeyword.value } });
    const data = res.records || []; total.value = res.total || 0;
    const qIds = data.map(q => q.id)
    let statusMap = {}
    if (currentUser.value && qIds.length > 0) {
      const statuses = await request.get(`/user-question/batch-status?userId=${currentUser.value.id}&questionIds=${qIds.join(',')}`)
      statuses.forEach(s => { statusMap[s.questionId] = s })
    }
    questionList.value = data.map((q, index) => ({
      ...q, globalIndex: (currentPage.value - 1) * pageSize.value + index + 1, showAnswer: false, showNote: false, showComments: false, comments: [], newComment: '', personalNote: statusMap[q.id] ? statusMap[q.id].personalNote : '', isMastered: statusMap[q.id] ? statusMap[q.id].isMastered === 1 : false, isWrong: statusMap[q.id] ? statusMap[q.id].isWrong === 1 : false, isFavorite: statusMap[q.id] ? statusMap[q.id].isFavorite === 1 : false,
    }))
    updateProgress(selectedCategory.value.id); 
    renderMathJax(); 
  } finally { 
    loading.value = false; 
    nextTick(() => { setupProgressObserver(); });
  }
}

const onSelectCategory = async (keys, e) => { mobileMenuVisible.value = false; if (keys.length > 0) { if (e.node.children && e.node.children.length > 0) {  selectedCategory.value = null; selectedTreeKeys.value = []; if (currentUser.value) loadUserStats(); return; } selectedCategory.value = { id: keys[0], name: e.node?.name || e.node?.title }; currentPage.value = 1; searchKeyword.value = ''; await fetchQuestions(); } else { goHome(); } }
const onSearch = () => { currentPage.value = 1; fetchQuestions(); }
const onPageChange = (page, size) => { currentPage.value = page; pageSize.value = size; currentSingleIndex.value = 0; fetchQuestions(); document.querySelector('.content-container').scrollTo({ top: 0, behavior: 'smooth' }); }

const markStatus = async (q, type) => { if (!currentUser.value) { showLoginModal.value = true; return } const endpoint = type === 'mastered' ? '/user-question/mark-mastered' : '/user-question/mark-unknown'; await request.post(`${endpoint}?userId=${currentUser.value.id}&questionId=${q.id}`); if (type === 'mastered') { q.isMastered = true; q.isWrong = false; message.success('已攻克！'); } else { q.isWrong = true; q.isMastered = false; message.error('已记入错题本'); } updateProgress(selectedCategory.value.id); recordTodayActivity(); }
const getProgress = (catId) => progressMap.value[catId] || { green: 0, red: 0 };
const updateProgress = (catId) => { if (questionList.value.length === 0) return; let master = 0, wrong = 0, totalCount = questionList.value.length; questionList.value.forEach(q => { if(q.isMastered) master++; else if(q.isWrong) wrong++; }); progressMap.value[catId] = { green: (master / totalCount) * 100, red: (wrong / totalCount) * 100 }; }
const locateQuestion = async (item) => { nbVisible.value = false; let catName = '未知章节'; const findCategory = (nodes, targetId) => { for (let node of nodes) { if (node.id === targetId) return node; if (node.children) { let found = findCategory(node.children, targetId); if (found) return found; } } return null; }; const catNode = findCategory(treeData.value, item.categoryId); if (catNode) catName = catNode.name; if (!selectedCategory.value || selectedCategory.value.id !== item.categoryId) { selectedTreeKeys.value = [item.categoryId]; await onSelectCategory([item.categoryId], { node: catNode }); } nextTick(() => { const targetEl = document.getElementById(`q-${item.id}`); if (targetEl) { targetEl.scrollIntoView({ behavior: 'smooth', block: 'center' }); targetEl.classList.add('highlight-target'); setTimeout(() => targetEl.classList.remove('highlight-target'), 2000); } else { message.warning('无法定位到该题目'); } }); }
const toggleAnswer = (q) => { q.showAnswer = !q.showAnswer; renderMathJax(); } 
const handleAction = async (url, qId) => { if (!currentUser.value) { showLoginModal.value = true; return } const res = await request.post(`${url}?userId=${currentUser.value.id}&questionId=${qId}`); message.success(res); recordTodayActivity(); }
const saveNote = async (q) => { if (!currentUser.value) return; await request.post(`/user-question/save-note?userId=${currentUser.value.id}&questionId=${q.id}&note=${q.personalNote}`); message.success('笔记已保存'); recordTodayActivity(); }
const removeFromNB = async (qId) => { const typeInt = nbType.value === 'wrong' ? 1 : 2; await request.post(`/user-question/remove-status?userId=${currentUser.value.id}&questionId=${qId}&type=${typeInt}`); message.success('移除成功'); loadNbData(currentNbFolderId.value); }
const editUserForm = ref({}); const openUserModal = () => { editUserForm.value = JSON.parse(JSON.stringify(currentUser.value)); showUserModal.value = true; }
const customAvatarUpload = ({ file, onSuccess }) => { const reader = new FileReader(); reader.readAsDataURL(file); reader.onload = () => { editUserForm.value.avatar = reader.result; onSuccess(); message.success('新头像已加载'); }; };
const saveUserInfo = async () => { try { const res = await request.post('/user/update', editUserForm.value); if (res) { currentUser.value = res; localStorage.setItem('user', JSON.stringify(currentUser.value)); message.success('更新成功！'); showUserModal.value = false; } } catch (err) {} }
const toggleComments = async (q) => { q.showComments = !q.showComments; if (q.showComments) { q.comments = await request.get(`/interaction/comments/${q.id}`) || []; } }
const postComment = async (q) => { if (!currentUser.value) { showLoginModal.value = true; return; } if (!q.newComment?.trim()) return; await request.post('/interaction/comment', { questionId: q.id, userId: currentUser.value.id, username: currentUser.value.nickname || currentUser.value.username, avatar: currentUser.value.avatar, content: q.newComment }); q.newComment = ''; message.success('发布成功'); q.comments = await request.get(`/interaction/comments/${q.id}`); recordTodayActivity(); }
const deleteComment = async (q, commentId) => { try { await request.delete(`/interaction/comment/${commentId}`); message.success('已删除'); q.comments = await request.get(`/interaction/comments/${q.id}`) || []; } catch (error) {} }
const toggleCommentLike = (c) => { if (!currentUser.value) { message.warning('请先登录后操作'); return; } c.isLiked = !c.isLiked; c.likes = (c.likes || 0) + (c.isLiked ? 1 : -1); }
const handleCorrection = async (q) => { if (!currentUser.value) { message.warning('请先登录后再进行反馈哦'); showLoginModal.value = true; return; } const r = window.prompt("请输入纠错原因（如：答案选项印错了、解析过程有误等）："); if (r === null) return; if (!r.trim()) { message.warning('反馈内容不能为空！'); return; } try { await request.post('/interaction/correct', { questionId: q.id, userId: currentUser.value.id, reason: r.trim() }); message.success("感谢反馈！管理员会火速处理。"); } catch (error) {} }

const aiDrawerVisible = ref(false);
const aiMessages = ref([]);
const aiInput = ref('');
const isAiTyping = ref(false);
const chatScrollRef = ref(null);
const currentAiQuestionContext = ref('');

const summonAITutor = (q) => {
  if (!currentUser.value) { message.warning('请先登录，助教才能为你服务哦'); showLoginModal.value = true; return; }
  aiDrawerVisible.value = true;
  aiMessages.value = [];
  
  let cleanContent = q.content.replace(/<[^>]+>/g, '').trim();
  let context = `【题目】: ${cleanContent}\n`;
  if (q.type === 1) {
    context += `A. ${q.optionA.replace(/<[^>]+>/g, '')}\nB. ${q.optionB.replace(/<[^>]+>/g, '')}\nC. ${q.optionC.replace(/<[^>]+>/g, '')}\nD. ${q.optionD.replace(/<[^>]+>/g, '')}\n`;
  }
  context += `【标准答案】: ${q.answer}\n`;
  currentAiQuestionContext.value = context;

  const firstMsg = "老师你好，我正在做这道题：\n\n" + context + "\n我不太懂，能给我详细讲解一下吗？";
  doFetchAIStream(firstMsg);
}

const sendAiMessage = () => {
  if (!aiInput.value.trim() || isAiTyping.value) return;
  const msg = aiInput.value.trim();
  aiInput.value = '';
  const fullMsg = `关于刚才的这道题：\n${currentAiQuestionContext.value}\n我的问题是：${msg}`;
  doFetchAIStream(fullMsg, msg); 
}

const doFetchAIStream = async (fullPrompt, displayMsg = null) => {
  isAiTyping.value = true;
  aiMessages.value.push({ role: 'user', content: displayMsg || fullPrompt });
  aiMessages.value.push({ role: 'ai', content: '' });
  const aiMessageIndex = aiMessages.value.length - 1;
  scrollToBottom();

  try {
    const baseURL = request.defaults?.baseURL || 'http://localhost:8080';
    const response = await fetch(`${baseURL}/ai/chat`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ question: fullPrompt })
    });

    if (!response.ok) throw new Error('AI 服务暂不可用');

    const reader = response.body.getReader();
    const decoder = new TextDecoder('utf-8');
    let buffer = ''; 

    while (true) {
      const { done, value } = await reader.read();
      if (done) break;
      
      buffer += decoder.decode(value, { stream: true });
      const lines = buffer.split('\n');
      buffer = lines.pop(); 
      
      for (let line of lines) {
        line = line.trim();
        if (line.startsWith('data:')) {
          const jsonStr = line.substring(line.indexOf('data:') + 5).trim();
          if (jsonStr === 'DONE' || jsonStr === '[DONE]') continue;
          
          try {
            const dataObj = JSON.parse(jsonStr);
            if (dataObj.text) {
              aiMessages.value[aiMessageIndex].content += dataObj.text;
              scrollToBottom();
            }
          } catch (e) {
          }
        }
      }
    }
  } catch (err) {
    aiMessages.value[aiMessageIndex].content = "⚠️ AI 助教连接异常，请检查网络或后端是否开启。";
  } finally {
    isAiTyping.value = false;
    renderMathJax(); 
    recordTodayActivity(); 
  }
}

const scrollToBottom = () => { nextTick(() => { if (chatScrollRef.value) { chatScrollRef.value.scrollTop = chatScrollRef.value.scrollHeight; } }); }

const playVideo = (url, time) => { 
  if (!url) return;
  const targetUrl = `${url}${url.includes('?') ? '&' : '?'}t=${time}`;
  window.open(targetUrl, '_blank'); 
}

// ================= 新增：收藏夹文件夹功能 =================
const favModalVisible = ref(false);
const folderList = ref([]);
const selectedFolderId = ref(0); 
const newFolderName = ref('');
const targetQId = ref(null);
const currentNbFolderId = ref(-1); 
const nbSearchKeyword = ref('');

const prepareFavorite = async (qId) => {
  if (!currentUser.value) { showLoginModal.value = true; return; }
  targetQId.value = qId;
  selectedFolderId.value = 0; 
  newFolderName.value = '';
  await fetchFolders();
  favModalVisible.value = true;
}

const fetchFolders = async () => {
  try {
    folderList.value = await request.get(`/user-question/folder/list/${currentUser.value.id}`);
  } catch(e) {}
}

const createFolder = async () => {
  try {
    await request.post('/user-question/folder/create', { userId: currentUser.value.id, name: newFolderName.value });
    message.success('创建成功');
    newFolderName.value = '';
    fetchFolders();
  } catch(e) {}
}

// 删除文件夹逻辑
const deleteFolder = async (folderId) => {
  try {
    // 假设后端有删除接口，且删除文件夹后内部题目会归到默认文件夹
    // 如果没有后端接口，这里仅前端模拟
    // 实际生产环境请确保后端有 /user-question/folder/delete/{id} 接口
    // 这里暂时假设调用通用删除接口
    // await request.delete(`/user-question/folder/delete/${folderId}`); 
    
    // 由于不知道你后端是否有删除文件夹接口，这里先提示用户
    // 如果你有后端接口，请取消上面注释。这里我做一个演示性的前端过滤
    folderList.value = folderList.value.filter(f => f.id !== folderId);
    if (currentNbFolderId.value === folderId) {
      currentNbFolderId.value = 0; // 回到默认文件夹
      loadNbData(0);
    }
    message.success('文件夹已删除 (模拟)');
  } catch (e) {
    message.error('删除失败');
  }
}

const confirmFavorite = async () => {
  try {
    await request.post(`/user-question/favorite?userId=${currentUser.value.id}&questionId=${targetQId.value}&folderId=${selectedFolderId.value}`);
    message.success('收藏成功！');
    const q = questionList.value.find(i => i.id === targetQId.value);
    if (q) q.isFavorite = true;
    favModalVisible.value = false;
    recordTodayActivity();
  } catch(e) {}
}

const openNotebook = async (type) => {
  if (!currentUser.value) { showLoginModal.value = true; return; }
  nbType.value = type;
  nbVisible.value = true;
  nbSearchKeyword.value = ''; 
  
  if (type === 'favorite') {
    await fetchFolders();
    currentNbFolderId.value = -1; // 默认看全部
    loadNbData(-1);
  } else {
    loadNbData(null); 
  }
}

const switchNbFolder = (folderId) => {
  currentNbFolderId.value = folderId;
  loadNbData(folderId);
}

const loadNbData = async (folderId) => {
  let url = '';
  if (nbType.value === 'wrong') {
    url = `/user-question/wrong-list/${currentUser.value.id}`;
  } else {
    url = `/user-question/favorite-list/${currentUser.value.id}?folderId=${folderId}`;
  }
  nbList.value = await request.get(url);
  renderMathJax();
}

// 笔记本前端搜索过滤
const nbFilteredList = computed(() => {
  if (!nbSearchKeyword.value) return nbList.value;
  const kw = nbSearchKeyword.value.toLowerCase();
  return nbList.value.filter(item => item.content.toLowerCase().includes(kw));
});
</script>

<style>
body.dark-theme { background-color: #141414 !important; color: rgba(255,255,255,0.85) !important; }
body.dark-theme .ant-layout { background: #141414 !important; }
body.dark-theme .ant-card, body.dark-theme .ant-card-bordered { background-color: #262626 !important; border-color: #303030 !important; }
body.dark-theme .ant-modal-content { background-color: #1d1d1d !important; }
body.dark-theme .ant-modal-header { background-color: #1d1d1d !important; border-bottom: 1px solid #303030 !important; }
body.dark-theme .ant-modal-title { color: rgba(255,255,255,0.85) !important; }
body.dark-theme .ant-modal-close { color: rgba(255,255,255,0.45) !important; }
body.dark-theme .ant-drawer-content { background-color: #1d1d1d !important; color: rgba(255,255,255,0.85) !important; }
body.dark-theme .ant-drawer-header { border-bottom-color: #303030 !important; background: #1d1d1d !important;}
body.dark-theme .ant-drawer-title { color: rgba(255,255,255,0.85) !important; }
body.dark-theme .ant-drawer-close { color: rgba(255,255,255,0.45) !important; }
body.dark-theme .ant-input, body.dark-theme .ant-input-password, body.dark-theme .ant-input-search { background: #141414 !important; color: rgba(255,255,255,0.85) !important; border-color: #434343 !important; }
body.dark-theme .ant-empty-description { color: rgba(255,255,255,0.45) !important; }
body.dark-theme .ant-tree { background: transparent !important; color: rgba(255,255,255,0.85) !important; }
body.dark-theme .ant-list-item { border-bottom-color: #303030 !important; color: rgba(255,255,255,0.85) !important; }
body.dark-theme .ant-form-item-label > label { color: rgba(255,255,255,0.85) !important; }
</style>

<style scoped>
.dynamic-bg {
  position: fixed; top: 0; left: 0; width: 100vw; height: 100vh;
  z-index: 0; overflow: hidden; pointer-events: none; background: #f0f2f5; transition: background 0.5s ease;
}
.dynamic-blob {
  position: absolute; filter: blur(80px); opacity: 0.6; animation: float-blob 15s infinite ease-in-out alternate;
  will-change: transform; transform: translateZ(0); 
}
.blob-1 { width: 50vw; height: 50vw; background: #bae0ff; top: -10vh; left: -10vw; animation-delay: 0s; }
.blob-2 { width: 40vw; height: 40vw; background: #efdbff; bottom: -10vh; right: -10vw; animation-delay: -5s; }
.blob-3 { width: 60vw; height: 60vw; background: #d9f7be; top: 30vh; left: 20vw; animation-delay: -10s; opacity: 0.4; }

@keyframes float-blob {
  0% { transform: translate(0, 0) scale(1) rotate(0deg); }
  33% { transform: translate(5vw, -5vh) scale(1.1) rotate(5deg); }
  66% { transform: translate(-3vw, 5vh) scale(0.9) rotate(-5deg); }
  100% { transform: translate(0, 0) scale(1) rotate(0deg); }
}

.dark-theme .dynamic-bg { background: #141414; }
.dark-theme .blob-1 { background: #003a8c; opacity: 0.4; }
.dark-theme .blob-2 { background: #391085; opacity: 0.4; }
.dark-theme .blob-3 { background: #00474f; opacity: 0.3; }

.header-container, .main-body, .sider-container, .question-board, .chart-box, .stat-card, .question-card, .opt-item, .elegant-nb-item { transition: background-color 0.3s ease, color 0.3s ease, border-color 0.3s ease, box-shadow 0.3s ease; }
.theme-toggle-btn { margin-right: 15px; }

.header-container { background: rgba(255, 255, 255, 0.85); backdrop-filter: blur(12px); height: 64px; padding: 0 40px; display: flex; align-items: center; justify-content: space-between; box-shadow: 0 1px 4px rgba(0,21,41,0.05); position: relative; z-index: 10; }
.header-left { display: flex; align-items: center; gap: 10px; }
.mobile-menu-btn { display: none; padding: 0 5px; } 
.header-left .logo { font-size: 22px; font-weight: 900; color: #1890ff; letter-spacing: 1px; }
.header-right { display: flex; align-items: center; gap: 15px; } 

.nav-link { font-size: 15px; color: #595959; font-weight: 500; }
.nav-link.active, .nav-link:hover { color: #1890ff; }
.user-action-area { display: flex; align-items: center; cursor: pointer; padding: 0 10px; border-radius: 4px; transition: background 0.3s; margin-left: 10px; }
.user-action-area:hover { background: #f5f5f5; }
.user-avatar { background-color: #1890ff; margin-right: 10px; }
.user-name { font-weight: 500; color: #333; }
.header-divider { height: 16px; margin: 0 10px; background-color: #e8e8e8; }
.logout-btn { color: #ff4d4f; padding: 0; }
.login-btn { font-weight: bold; padding: 0 24px; }

.main-body { background: transparent; padding: 24px 40px; display: flex; gap: 24px; position: relative; z-index: 1; }

.sider-container { background: rgba(255, 255, 255, 0.85); backdrop-filter: blur(12px); border-radius: 8px; box-shadow: 0 4px 16px rgba(0,0,0,0.04); overflow: hidden; display: flex; flex-direction: column; transform: translateZ(0);}
.sider-title { font-size: 16px; font-weight: bold; color: #262626; padding: 16px 20px; border-bottom: 1px solid rgba(0,0,0,0.05); }
.tree-wrapper { padding: 12px; flex: 1; overflow-y: auto; }
.beautified-tree :deep(.ant-tree-node-content-wrapper) { padding: 4px 8px; border-radius: 4px; width: calc(100% - 24px); transition: all 0.2s; }
.beautified-tree :deep(.ant-tree-node-selected) { background-color: #e6f7ff !important; font-weight: bold; }
.tree-node-content { display: flex; justify-content: space-between; align-items: center; width: 100%; }

.custom-progress-bar { display: flex; height: 6px; width: 45px; background-color: #f0f0f0; border-radius: 3px; overflow: hidden; margin-left: 8px; }
.prog-green { background-color: #1890ff; height: 100%; transition: width 0.3s ease; } 
.prog-red { background-color: #ff4d4f; height: 100%; transition: width 0.3s ease; }

.content-container { background: transparent; overflow-x: hidden; }
.question-board { background: rgba(255, 255, 255, 0.85); backdrop-filter: blur(12px); border-radius: 8px; padding: 30px 40px; box-shadow: 0 4px 16px rgba(0,0,0,0.04); min-height: calc(100vh - 120px); display: flex; flex-direction: column; transform: translateZ(0);}
.board-header { display: flex; justify-content: space-between; align-items: flex-end; flex-wrap: wrap; gap: 15px; }
.board-header-left { display: flex; align-items: center; gap: 16px; flex-wrap: wrap; }
.board-header-right { display: flex; align-items: center; gap: 16px; flex-wrap: wrap; }

.smart-filters { display: flex; align-items: center; gap: 12px; background: rgba(245, 247, 250, 0.8); padding: 4px 16px; border-radius: 20px; border: 1px solid rgba(232, 232, 232, 0.5); }
.filter-icon { font-weight: bold; color: #faad14; font-size: 14px; }
.filter-switch { transform: scale(0.9); }

.chapter-title { margin: 0; font-size: 24px; font-weight: bold; color: #1a1a1a; }
.progress-text { color: #8c8c8c; font-size: 14px; }
.board-divider { margin: 20px 0 30px; border-color: rgba(0,0,0,0.05); }

.custom-search :deep(.ant-input) { border-radius: 20px 0 0 20px; background: rgba(255,255,255,0.6); }
.custom-search :deep(.ant-btn) { border-radius: 0 20px 20px 0; }
.pagination-wrapper { text-align: center; margin-top: 30px; padding-top: 20px; border-top: 1px dashed rgba(0,0,0,0.05); overflow-x: auto;}

.question-list { flex: 1; }
.question-card { 
  margin-bottom: 30px; 
  border: 1px solid rgba(0,0,0,0.05); 
  border-radius: 12px; 
  transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1); 
  padding-bottom: 10px; 
  background: rgba(255,255,255,0.95); 
  will-change: transform;
  scroll-margin-top: 80px; 
}
.question-card:hover { box-shadow: 0 8px 24px rgba(0, 0, 0, 0.05); border-color: #e8e8e8; transform: translateY(-2px); }
.highlight-target { box-shadow: 0 0 15px rgba(24, 144, 255, 0.5) !important; border-color: #1890ff !important; transform: scale(1.02); z-index: 10; }

.q-content { font-size: 18px; line-height: 1.8; color: #141414; font-weight: 500; margin-bottom: 24px; word-break: break-word; overflow-wrap: anywhere;}
.q-number { color: #1890ff; font-weight: 900; margin-right: 6px; font-size: 22px; font-style: italic;}
.q-tag { color: #8c8c8c; font-size: 13px; margin-left: 12px; font-weight: normal; background: #f5f5f5; padding: 2px 8px; border-radius: 4px; }

.options-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; margin-top: 24px; padding-left: 10px; }
.opt-item { padding: 12px 20px; background: rgba(249, 249, 249, 0.8); border: 1px solid #f0f0f0; border-radius: 8px; font-size: 16px; color: #333; font-weight: 400; transition: all 0.2s; cursor: pointer;}
.opt-item:hover { background: #fff; border-color: #1890ff; box-shadow: 0 4px 12px rgba(24, 144, 255, 0.1); transform: translateY(-2px); }
.opt-label { font-weight: bold; margin-right: 8px; color: #595959; }

.q-actions-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 20px;
  border-top: 1px solid rgba(0, 0, 0, 0.06);
  flex-wrap: wrap;
  gap: 12px;
  background: rgba(250, 250, 250, 0.5);
  border-radius: 0 0 12px 12px;
}

.tool-btn-group, .status-btn-group { display: flex; gap: 8px; flex-wrap: wrap; }

.tool-btn {
  border: none;
  background: #f0f2f5;
  color: #595959;
  border-radius: 20px;
  font-size: 13px;
  padding: 4px 15px;
  transition: all 0.3s;
  font-weight: 500;
  display: flex;
  align-items: center;
}
.tool-btn:hover { background: #e6f7ff; color: #1890ff; }
.tool-btn .emoji { margin-right: 4px; font-size: 15px; }

.active-blue { background: #e6f7ff !important; color: #1890ff !important; font-weight: bold; }
.active-yellow { background: #fffbe6 !important; color: #faad14 !important; font-weight: bold; }

.ai-btn {
  background: linear-gradient(135deg, #f9f0ff 0%, #efdbff 100%);
  color: #722ed1;
  border: 1px solid rgba(114, 46, 209, 0.1);
}
.ai-btn:hover {
  background: linear-gradient(135deg, #efdbff 0%, #d3adf7 100%);
  box-shadow: 0 2px 8px rgba(114, 46, 209, 0.2);
}

.status-btn {
  border: 1px solid #d9d9d9;
  background: transparent;
  color: #8c8c8c;
  border-radius: 20px;
  font-size: 12px;
  padding: 3px 12px;
  transition: all 0.3s;
}
.status-btn:hover { border-color: #1890ff; color: #1890ff; }

.status-green { background: #f6ffed; border-color: #b7eb8f; color: #52c41a; font-weight: bold; }
.status-red { background: #fff1f0; border-color: #ffa39e; color: #ff4d4f; font-weight: bold; }
.status-fav { background: #fffbe6; border-color: #ffe58f; color: #faad14; font-weight: bold; }

.icon-only-btn { color: #d9d9d9; }
.icon-only-btn:hover { color: #ff4d4f; }

.single-view-container {
  display: flex;
  flex-direction: column;
  align-items: center;
  width: 100%;
}

.single-card {
  width: 100%;
  min-height: 400px;
  margin-bottom: 80px; 
}

.single-progress {
  font-size: 12px;
  color: #8c8c8c;
  background: #f5f5f5;
  padding: 2px 8px;
  border-radius: 10px;
}

.single-nav-bar {
  position: fixed;
  bottom: 30px;
  left: 50%;
  transform: translateX(-50%);
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(10px);
  padding: 10px 20px;
  border-radius: 30px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.15);
  display: flex;
  gap: 20px;
  align-items: center;
  z-index: 1000;
  border: 1px solid rgba(0,0,0,0.05);
}

.view-mode-switch {
  margin-right: 15px;
}

.expand-box { margin-top: 16px; padding: 20px; border-radius: 8px; font-size: 15px; overflow-x: auto; }
.note-box { background: #fffdf5; border-left: 4px solid #faad14; }
.answer-box { background: #fcfcfc; border-left: 4px solid #1890ff; line-height: 1.8; color: #333; }
.ans-line { margin-bottom: 10px; color: #1890ff; font-weight: bold;}

.elegant-comment-section { margin-top: 16px; background: rgba(250, 250, 250, 0.8); border-radius: 12px; padding: 20px; border: 1px solid #f0f0f0; }
.comment-title { font-size: 15px; font-weight: bold; color: #262626; margin-bottom: 20px; border-left: 4px solid #1890ff; padding-left: 10px; }
.elegant-comment-item { display: flex; gap: 16px; margin-bottom: 20px; }
.cmt-avatar { flex-shrink: 0; background-color: #1890ff; color: #fff; }
.cmt-main { flex: 1; border-bottom: 1px solid rgba(0,0,0,0.05); padding-bottom: 16px; word-break: break-word; }
.elegant-comment-item:last-child .cmt-main { border-bottom: none; padding-bottom: 0; }
.cmt-meta { display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px; flex-wrap: wrap; }
.cmt-user-info { display: flex; align-items: center; }
.cmt-username { font-size: 14px; font-weight: bold; color: #595959; }
.cmt-time { font-size: 12px; color: #bfbfbf; }
.cmt-content { font-size: 15px; color: #333; line-height: 1.6; margin-bottom: 12px; }
.cmt-actions { display: flex; gap: 20px; align-items: center; flex-wrap: wrap; }
.cmt-action-btn { font-size: 13px; color: #8c8c8c; cursor: pointer; transition: all 0.3s; display: flex; align-items: center; gap: 4px; }
.cmt-action-btn:hover { color: #1890ff; }
.cmt-action-btn.active { color: #1890ff; font-weight: bold; }
.delete-btn:hover { color: #ff4d4f; } 
.elegant-comment-input-box { display: flex; align-items: center; gap: 16px; margin-top: 20px; padding-top: 20px; border-top: 1px dashed rgba(0,0,0,0.05); }
.cmt-input { flex: 1; border-radius: 20px; background: rgba(255,255,255,0.7); }

.knowledge-list-container { padding: 10px 0; }
.kp-card { background: #fafafa; border-radius: 8px; padding: 20px; margin-bottom: 20px; border: 1px solid #f0f0f0; transition: all 0.3s;}
.kp-card:hover { box-shadow: 0 4px 12px rgba(0,0,0,0.05); background: #fff; }
.kp-title { color: #1a1a1a; font-size: 18px; font-weight: bold; margin-bottom: 16px; border-bottom: 2px solid #e6f7ff; padding-bottom: 10px;}
.kp-index { background: #1890ff; color: #fff; font-size: 12px; padding: 2px 8px; border-radius: 4px; margin-right: 8px; vertical-align: middle;}
.wangeditor-content :deep(p) { margin-bottom: 10px; line-height: 1.8; font-size: 16px; color: #333; word-break: break-word; }
.wangeditor-content :deep(img) { max-width: 100%; border-radius: 4px; }
.wangeditor-content :deep(ul), .wangeditor-content :deep(ol) { padding-left: 20px; margin-bottom: 10px; }
.wangeditor-content :deep(blockquote) { border-left: 4px solid #ccc; padding-left: 10px; color: #666; background-color: #f9f9f9; }

.user-center-form { padding: 10px 20px; }
.form-item { margin-bottom: 24px; }
.form-label { display: block; font-weight: bold; margin-bottom: 12px; }
.avatar-flex { display: flex; align-items: center; gap: 24px; }
.welcome-board { display: flex; justify-content: center; align-items: flex-start; height: 100%; width: 100%; background: rgba(255, 255, 255, 0.85); backdrop-filter: blur(12px); border-radius: 12px; padding-top: 40px; overflow-y: auto;}
.welcome-card { text-align: center; margin-top: 100px;}

.dashboard-container { width: 100%; max-width: 1100px; padding: 0 40px 40px 40px; }
.dash-title { text-align: center; font-weight: 900; font-size: 26px; color: #262626; margin-bottom: 40px; }

.resume-banner { background: rgba(230, 247, 255, 0.85); backdrop-filter: blur(12px); border: 1px solid #91d5ff; border-radius: 12px; padding: 16px 24px; display: flex; justify-content: space-between; align-items: center; margin-bottom: 30px; cursor: pointer; transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1); }
.resume-banner:hover { box-shadow: 0 8px 24px rgba(24,144,255,0.15); transform: translateY(-2px); }
.resume-info { font-size: 16px; color: #1890ff; display: flex; align-items: center; gap: 10px; }
.resume-icon { font-size: 22px; }

.dark-theme .resume-banner { background: rgba(23, 125, 220, 0.1); border-color: #177ddc; }
.dark-theme .resume-info { color: #177ddc; }

.stat-cards { display: grid; grid-template-columns: repeat(4, 1fr); gap: 20px; margin-bottom: 30px; }
.stat-card { background: rgba(250, 250, 250, 0.8); padding: 25px 20px; border-radius: 12px; text-align: center; border: 1px solid #f0f0f0; transition: transform 0.3s; }
.stat-card:hover { transform: translateY(-5px); box-shadow: 0 8px 24px rgba(0,0,0,0.06); background: #fff; }
.stat-title { font-size: 15px; color: #8c8c8c; margin-bottom: 12px; font-weight: bold; }
.stat-num { font-size: 36px; font-weight: 900; }
.stat-card.green .stat-num { color: #52c41a; }
.stat-card.red .stat-num { color: #ff4d4f; }
.stat-card.yellow .stat-num { color: #faad14; }
.stat-card.blue .stat-num { color: #1890ff; }

.charts-grid { display: flex; flex-direction: column; gap: 20px; }
.chart-box { background: rgba(250, 250, 250, 0.8); padding: 20px; border-radius: 12px; border: 1px solid #f0f0f0; overflow-x: auto; }
.box-title { font-size: 16px; font-weight: bold; color: #262626; margin-bottom: 15px; border-left: 4px solid #1890ff; padding-left: 10px; }

.elegant-modal :deep(.ant-modal-content) { border-radius: 12px; overflow: hidden; padding: 0; }
.elegant-modal :deep(.ant-modal-header) { padding: 20px 24px; border-bottom: 1px solid #f0f0f0; background: #fafafa; margin-bottom: 0; }
.elegant-modal :deep(.ant-modal-title) { font-size: 18px; font-weight: bold; color: #262626; }
.elegant-modal :deep(.ant-modal-body) { padding: 24px; background: #f5f7fa; max-height: 65vh; overflow-y: auto; }

/* ================= 核心美化：现代化笔记本样式 ================= */
.modern-notebook-modal :deep(.ant-modal-content) {
  padding: 0; border-radius: 16px; overflow: hidden; background: #fff;
}
.modern-notebook-modal :deep(.ant-modal-body) {
  padding: 0; height: 70vh; background: #f5f7fa; display: flex; flex-direction: column; overflow: hidden;
}

.notebook-container { display: flex; height: 100%; width: 100%; overflow: hidden; }

/* 左侧侧边栏 */
.nb-sidebar {
  width: 260px; background: #fff; border-right: 1px solid #eee; display: flex; flex-direction: column; flex-shrink: 0;
}
.nb-sidebar-header {
  padding: 24px; display: flex; align-items: center; gap: 10px; border-bottom: 1px solid #f5f5f5;
}
.nb-icon { font-size: 24px; }
.nb-title { font-size: 18px; font-weight: 800; color: #333; }

.folder-list { flex: 1; overflow-y: auto; padding: 15px; }
.folder-item {
  padding: 12px 16px; border-radius: 8px; color: #595959; font-weight: 500; cursor: pointer; margin-bottom: 5px; transition: all 0.2s; display: flex; align-items: center; justify-content: space-between;
}
.folder-item:hover { background: #f5f5f5; color: #333; }
.active-folder { background: #e6f7ff !important; color: #1890ff !important; }
.folder-info { display: flex; align-items: center; gap: 10px; }
.folder-icon { font-size: 18px; }
.folder-delete-btn { opacity: 0; color: #ff4d4f; transition: opacity 0.2s; }
.folder-item:hover .folder-delete-btn { opacity: 1; }

/* 右侧内容区 */
.nb-content { flex: 1; display: flex; flex-direction: column; overflow: hidden; height: 100%; }
.nb-content-header {
  padding: 16px 24px; background: #fff; border-bottom: 1px solid #eee; display: flex; justify-content: space-between; align-items: center; flex-shrink: 0;
}
.nb-breadcrumb { font-size: 16px; font-weight: bold; color: #333; display: flex; align-items: center; gap: 8px; }
.count-badge { background: #f0f2f5; color: #8c8c8c; font-size: 12px; padding: 2px 8px; border-radius: 10px; font-weight: normal; }

.nb-scroll-area { flex: 1; overflow-y: auto; padding: 24px; }
.nb-card-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(300px, 1fr)); gap: 20px; }

.nb-card {
  background: #fff; border-radius: 12px; padding: 20px; border: 1px solid #f0f0f0; transition: all 0.3s; cursor: pointer; display: flex; flex-direction: column; height: 180px; position: relative;
}
.nb-card:hover { transform: translateY(-4px); box-shadow: 0 10px 20px rgba(0,0,0,0.05); border-color: #e6f7ff; }

.nb-card-top { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
.nb-card-id { font-size: 12px; color: #bfbfbf; }

.nb-card-body {
  flex: 1; font-size: 14px; color: #333; line-height: 1.6; overflow: hidden; display: -webkit-box; -webkit-line-clamp: 3; -webkit-box-orient: vertical; margin-bottom: 12px;
}

.nb-card-footer { display: flex; justify-content: space-between; align-items: center; border-top: 1px dashed #f5f5f5; padding-top: 12px; }

/* 暗黑模式适配 */
.dark-theme .modern-notebook-modal :deep(.ant-modal-content) { background: #1f1f1f; }
.dark-theme .modern-notebook-modal :deep(.ant-modal-body) { background: #141414; }
.dark-theme .nb-sidebar { background: #1f1f1f; border-right-color: #303030; }
.dark-theme .nb-sidebar-header { border-bottom-color: #303030; }
.dark-theme .nb-title { color: #e0e0e0; }
.dark-theme .folder-item { color: #a6a6a6; }
.dark-theme .folder-item:hover { background: #303030; color: #fff; }
.dark-theme .active-folder { background: #112a45 !important; color: #177ddc !important; }
.dark-theme .nb-content-header { background: #1f1f1f; border-bottom-color: #303030; }
.dark-theme .nb-breadcrumb { color: #e0e0e0; }
.dark-theme .count-badge { background: #303030; color: #757575; }
.dark-theme .nb-card { background: #1f1f1f; border-color: #303030; }
.dark-theme .nb-card:hover { border-color: #177ddc; box-shadow: 0 10px 20px rgba(0,0,0,0.3); }
.dark-theme .nb-card-body { color: #d9d9d9; }
.dark-theme .nb-card-footer { border-top-color: #303030; }
/* ========================================================== */

.ai-drawer :deep(.ant-drawer-body) { padding: 0; display: flex; flex-direction: column; background: #f5f7fa; }
.ai-chat-container { display: flex; flex-direction: column; height: 100%; }
.chat-history { flex: 1; padding: 20px; overflow-y: auto; display: flex; flex-direction: column; gap: 20px; }
.chat-bubble { display: flex; gap: 12px; max-width: 85%; }
.chat-bubble.user { align-self: flex-end; flex-direction: row-reverse; }
.chat-bubble.ai { align-self: flex-start; }
.chat-content { padding: 12px 16px; border-radius: 12px; font-size: 15px; line-height: 1.6; box-shadow: 0 2px 8px rgba(0,0,0,0.05); word-break: break-word; white-space: pre-wrap; }
.chat-bubble.user .chat-content { background-color: #e6f7ff; color: #000; border: 1px solid #91d5ff; border-top-right-radius: 2px; }
.chat-bubble.ai .chat-content { background-color: #262626; color: rgba(255,255,255,0.85); border-color: #303030; }
.chat-bubble.user .chat-content { background-color: #112a45; color: rgba(255,255,255,0.85); border-color: #15395b; }

@media screen and (max-width: 768px) {
  .header-container { padding: 0 15px; }
  .logo { font-size: 18px !important; }
  .mobile-menu-btn { display: inline-block; color: inherit;} 
  .hide-on-mobile { display: none !important; } 
  .header-right { gap: 8px; }
  .admin-btn { padding: 0 10px; margin-right: 0 !important;}
  .desktop-sider { display: none !important; }
  .main-body { padding: 15px 10px; }
  .question-board { padding: 15px 15px; }
  .chapter-title { font-size: 18px; }
  .custom-search { width: 100% !important; margin-top: 10px; }
  .options-grid { grid-template-columns: 1fr; } 
  .dashboard-container { padding: 0 10px 40px 10px; }
  .stat-cards { grid-template-columns: repeat(2, 1fr); gap: 15px; }
  .stat-card { padding: 15px 10px; }
  .stat-num { font-size: 28px; }
  .dash-title { font-size: 20px; }
  .q-actions-bar { justify-content: flex-start; }
  
  .single-nav-bar { width: 90%; gap: 10px; padding: 10px; }
  
  /* 移动端笔记本适配 */
  .notebook-container { flex-direction: column; overflow-y: auto; }
  .nb-sidebar { width: 100%; height: 150px; border-right: none; border-bottom: 1px solid #eee; flex-shrink: 0; }
  .nb-card-grid { grid-template-columns: 1fr; }
  .nb-content { height: auto; flex: 1; overflow: hidden; }
  .nb-scroll-area { overflow-y: auto; }
}

/* 暗黑模式适配单题模式 */
.dark-theme .single-nav-bar { 
  background: rgba(40, 40, 40, 0.9); 
  border-color: #303030;
}
.dark-theme .single-progress {
  background: #303030;
  color: #8c8c8c;
}
</style>