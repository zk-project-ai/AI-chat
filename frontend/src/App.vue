<template>
  <div class="app-container">
    <!-- Mobile: Bottom Tab Navigation -->
    <nav class="mobile-nav md:hidden">
      <div 
        class="nav-item" 
        :class="{ active: activeTab === 'models' }"
        @click="activeTab = 'models'"
      >
        <svg class="nav-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <path d="M4 4h16v16H4z"/>
          <path d="M4 9h16M9 4v16"/>
        </svg>
        <span>Models</span>
      </div>
      <div 
        class="nav-item" 
        :class="{ active: activeTab === 'chat' }"
        @click="activeTab = 'chat'"
      >
        <svg class="nav-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <path d="M21 15a2 2 0 01-2 2H7l-4 4V5a2 2 0 012-2h14a2 2 0 012 2z"/>
        </svg>
        <span>Chat</span>
      </div>
    </nav>

    <!-- Desktop: Sidebar Layout -->
    <aside class="sidebar hidden md:flex">
      <div class="sidebar-header">
        <div class="sidebar-title">Models</div>
        <button class="btn btn-primary" @click="showModal = true">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5">
            <path d="M12 5v14M5 12h14"/>
          </svg>
          Add
        </button>
      </div>
      <div class="model-list">
        <div 
          v-for="model in models" 
          :key="model.id"
          class="model-item"
          :class="{ active: selectedModelId === model.id }"
          @click="selectModel(model.id)"
        >
          <div class="model-name">
            {{ model.name }}
            <span v-if="model.custom" class="badge">Custom</span>
          </div>
          <div class="model-meta">{{ model.provider }} · {{ model.model }}</div>
        </div>
        <div v-if="models.length === 0" class="empty-hint">No models available</div>
      </div>
    </aside>

    <!-- Main Content -->
    <main class="main">
      <!-- Mobile: Model Selector -->
      <header class="chat-header md:hidden" v-if="activeTab === 'chat'">
        <div class="model-selector" @click="activeTab = 'models'">
          <span class="model-selector-label">Current:</span>
          <span class="model-selector-value">{{ selectedModelId || 'Select model' }}</span>
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M9 18l6-6-6-6"/>
          </svg>
        </div>
      </header>

      <!-- Desktop: Header -->
      <header class="chat-header hidden md:flex">
        <div class="current-model">{{ selectedModelId || 'Select a model' }}</div>
      </header>

      <!-- Messages -->
      <div class="chat-messages" ref="messagesRef">
        <!-- Empty State -->
        <div v-if="!selectedModelId" class="empty-state">
          <div class="empty-icon">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
              <circle cx="12" cy="12" r="10"/>
              <path d="M8 12h8M12 8v8"/>
            </svg>
          </div>
          <div class="empty-title">Choose a model</div>
          <div class="empty-desc">Select from the sidebar to start</div>
        </div>

        <!-- Messages List -->
        <div v-else class="messages-list">
          <div 
            v-for="(msg, index) in messages" 
            :key="index"
            class="message"
            :class="msg.role"
          >
            <div class="message-label">{{ msg.role === 'user' ? 'You' : (selectedModelId || 'AI') }}</div>
            <div class="message-bubble" :class="{ typing: msg.typing }">
              {{ msg.content }}
            </div>
          </div>
        </div>
      </div>

      <!-- Input -->
      <div class="chat-input" v-if="selectedModelId">
        <div class="input-wrapper">
          <textarea 
            v-model="inputMessage" 
            placeholder="Type a message..."
            rows="1"
            @input="autoResize"
            @keydown.enter.exact="sendMessage"
          ></textarea>
          <button 
            v-if="!isStreaming"
            class="btn btn-primary" 
            @click="sendMessage"
            :disabled="!inputMessage.trim()"
          >
            Send
          </button>
          <button 
            v-else
            class="btn btn-danger" 
            @click="stopStream"
          >
            Stop
          </button>
        </div>
      </div>

      <!-- Version -->
      <div class="version-tag">v{{ VERSION }}</div>
    </main>

    <!-- Modal -->
    <Teleport to="body">
      <div class="modal-overlay" v-if="showModal" @click="showModal = false">
        <div class="modal" @click.stop>
          <div class="modal-title">Add Custom Model</div>
          
          <div class="form-group">
            <label>ID *</label>
            <input v-model="form.id" placeholder="my-custom-model">
            <div class="hint">Unique identifier</div>
          </div>
          
          <div class="form-group">
            <label>Name *</label>
            <input v-model="form.name" placeholder="My Model">
          </div>
          
          <div class="form-group">
            <label>Provider</label>
            <input v-model="form.provider" placeholder="Custom">
          </div>
          
          <div class="form-group">
            <label>Base URL *</label>
            <input v-model="form.baseUrl" placeholder="https://api.example.com/v1">
            <div class="hint">OpenAI-compatible endpoint</div>
          </div>
          
          <div class="form-group">
            <label>Model Name *</label>
            <input v-model="form.model" placeholder="model-name">
          </div>
          
          <div class="form-group">
            <label>API Key *</label>
            <input v-model="form.apiKey" type="password" placeholder="sk-...">
          </div>
          
          <div class="form-error" :class="{ show: formError }">{{ formError }}</div>
          
          <div class="modal-actions">
            <button class="btn btn-ghost" @click="showModal = false">Cancel</button>
            <button class="btn btn-primary" @click="submitModel">Register</button>
          </div>
        </div>
      </div>
    </Teleport>
  </div>
</template>

<script setup>
import { ref, reactive, nextTick, onMounted } from 'vue'
import axios from 'axios'

// State
const models = ref([])
const selectedModelId = ref(null)
const activeTab = ref('models')
const inputMessage = ref('')
const messages = ref([])
const isStreaming = ref(false)
const showModal = ref(false)
const messagesRef = ref(null)
let currentController = null  // For aborting stream

const form = reactive({
  id: '',
  name: '',
  provider: '',
  baseUrl: '',
  model: '',
  apiKey: ''
})
const formError = ref('')

// Load models
async function loadModels() {
  try {
    const res = await axios.get('/api/models')
    models.value = res.data
  } catch (e) {
    console.error('Load models failed:', e)
  }
}

// Select model
function selectModel(id) {
  selectedModelId.value = id
  messages.value = []
  if (window.innerWidth < 768) {
    activeTab.value = 'chat'
  }
}

// Send message
async function sendMessage() {
  if (!inputMessage.value.trim() || !selectedModelId.value || isStreaming.value) return

  const userMsg = inputMessage.value.trim()
  inputMessage.value = ''
  
  // Add user message
  messages.value.push({ role: 'user', content: userMsg })
  
  // Add assistant message (typing) - use reactive to track changes
  const assistantMsg = ref({ role: 'assistant', content: '', typing: true })
  messages.value.push(assistantMsg.value)
  
  isStreaming.value = true
  await nextTick()
  scrollToBottom()

  // Create AbortController for cancellation
  currentController = new AbortController()

  try {
    // Use streaming endpoint with SSE
    const response = await fetch('/api/chat/stream', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json'
      },
      body: JSON.stringify({
        modelId: selectedModelId.value,
        message: userMsg
      }),
      signal: currentController.signal
    })

    if (!response.ok) {
      throw new Error(`HTTP ${response.status}: ${response.statusText}`)
    }

    if (!response.body) {
      throw new Error('Response body is null')
    }

    const reader = response.body.getReader()
    const decoder = new TextDecoder()
    let buffer = ''
    let currentEvent = ''

    while (true) {
      const { done, value } = await reader.read()
      if (done) break

      const chunk = decoder.decode(value, { stream: true })
      buffer += chunk

      const lines = buffer.split('\n')
      buffer = lines.pop() || ''

      for (const line of lines) {
        if (!line.trim()) continue
        
        // Handle event line (e.g., "event: chunk")
        if (line.startsWith('event:')) {
          currentEvent = line.slice(6).trim()
          continue
        }
        
        // Handle data line (e.g., "data: {"content": "..."}")
        if (!line.startsWith('data:')) continue
        
        const dataStr = line.slice(5).trim()
        if (!dataStr) continue

        try {
          const data = JSON.parse(dataStr)
          
          // Skip done and error events
          if (currentEvent === 'done') {
            break
          }
          
          if (currentEvent === 'error' || data.error) {
            assistantMsg.value.content = 'Error: ' + (data.error || 'Unknown error')
            break
          }
          
          if (data.content) {
            assistantMsg.value.content += data.content
            scrollToBottom()
          }
        } catch (e) {
          // Plain text chunk
          if (dataStr && currentEvent === 'chunk') {
            assistantMsg.value.content += dataStr
            scrollToBottom()
          }
        }
      }
    }

    if (!assistantMsg.value.content) {
      assistantMsg.value.content = 'No response'
    }
  } catch (e) {
    // Ignore abort errors (user cancelled)
    if (e.name === 'AbortError') {
      assistantMsg.value.content += ' [Stopped]'
    } else {
      assistantMsg.value.content = 'Error: ' + (e.message || 'Failed to connect')
    }
  }

  assistantMsg.value.typing = false
  isStreaming.value = false
  currentController = null
}

// Stop streaming
function stopStream() {
  if (currentController) {
    currentController.abort()
    currentController = null
  }
}

// Scroll to bottom
function scrollToBottom() {
  nextTick(() => {
    if (messagesRef.value) {
      messagesRef.value.scrollTop = messagesRef.value.scrollHeight
    }
  })
}

// Auto resize textarea
function autoResize(e) {
  e.target.style.height = 'auto'
  e.target.style.height = Math.min(e.target.scrollHeight, 120) + 'px'
}

// Submit model
async function submitModel() {
  formError.value = ''
  
  if (!form.id || !form.name || !form.baseUrl || !form.model || !form.apiKey) {
    formError.value = 'Please fill in all required fields'
    return
  }

  try {
    await axios.post('/api/models', {
      id: form.id,
      name: form.name,
      provider: form.provider,
      baseUrl: form.baseUrl,
      model: form.model,
      apiKey: form.apiKey
    })

    // Reset form
    form.id = ''
    form.name = ''
    form.provider = ''
    form.baseUrl = ''
    form.model = ''
    form.apiKey = ''
    showModal.value = false
    
    // Reload models
    await loadModels()
  } catch (e) {
    formError.value = e.response?.data?.error || 'Registration failed'
  }
}

// Version
const VERSION = '1.0.4'

// Init
onMounted(() => {
  console.log('AI Chat v' + VERSION)
  loadModels()
})
</script>

<style scoped>
.app-container {
  display: flex;
  height: 100%;
  background: var(--bg-base);
}

/* Mobile Navigation */
.mobile-nav {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  height: 56px;
  display: flex;
  background: var(--bg-sidebar);
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  border-top: 1px solid var(--border);
  padding-bottom: env(safe-area-inset-bottom, 0);
  z-index: 50;
}

/* Hide mobile nav on desktop - show only on mobile */
@media (min-width: 768px) {
  .mobile-nav {
    display: none;
  }
}

.nav-item {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  padding: 12px;
  color: var(--fg-muted);
  font-size: 11px;
  cursor: pointer;
  transition: color 0.2s;
}

.nav-item.active {
  color: var(--accent);
}

.nav-icon {
  width: 24px;
  height: 24px;
}

/* Sidebar */
.sidebar {
  width: 280px;
  height: 100%;
  background: var(--bg-sidebar);
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  border-right: 1px solid var(--border);
  display: flex;
  flex-direction: column;
}

.sidebar-header {
  padding: 20px;
  border-bottom: 1px solid var(--divider);
}

.sidebar-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--fg-secondary);
  text-transform: uppercase;
  letter-spacing: 0.5px;
  margin-bottom: 12px;
}

/* Buttons */
.btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  padding: 10px 16px;
  border: none;
  border-radius: 12px;
  cursor: pointer;
  font-size: 13px;
  font-weight: 500;
  transition: all 0.2s ease;
  font-family: inherit;
}

.btn-primary {
  background: var(--accent);
  color: #fff;
  box-shadow: var(--shadow-sm);
}

.btn-primary:hover {
  background: #059669;
}

.btn-primary:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.btn-danger {
  background: #ef4444;
  color: #fff;
  box-shadow: var(--shadow-sm);
}

.btn-danger:hover {
  background: #dc2626;
}

.btn-ghost {
  background: transparent;
  color: var(--fg-secondary);
}

.btn-ghost:hover {
  background: var(--accent-subtle);
  color: var(--accent);
}

/* Model List */
.model-list {
  flex: 1;
  overflow-y: auto;
  padding: 12px;
}

.model-item {
  padding: 14px 16px;
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.2s ease;
  margin-bottom: 4px;
}

.model-item:hover {
  background: var(--bg-card);
}

.model-item.active {
  background: var(--accent-subtle);
  position: relative;
}

.model-item.active::before {
  content: '';
  position: absolute;
  left: 0;
  top: 50%;
  transform: translateY(-50%);
  width: 3px;
  height: 20px;
  background: var(--accent);
  border-radius: 0 2px 2px 0;
}

.model-name {
  font-weight: 500;
  font-size: 14px;
  margin-bottom: 2px;
}

.model-name .badge {
  display: inline-block;
  font-size: 10px;
  padding: 2px 6px;
  border-radius: 4px;
  background: var(--accent-subtle);
  color: var(--accent);
  font-weight: 500;
  margin-left: 6px;
}

.model-meta {
  font-size: 12px;
  color: var(--fg-muted);
}

.empty-hint {
  padding: 20px;
  text-align: center;
  color: var(--fg-muted);
  font-size: 13px;
}

/* Main */
.main {
  flex: 1;
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #fff;
  position: relative;
  padding-bottom: 0;
}

.chat-header {
  padding: 16px 24px;
  border-bottom: 1px solid var(--divider);
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.current-model {
  font-size: 15px;
  font-weight: 500;
}

/* Mobile Model Selector */
.model-selector {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
}

.model-selector-label {
  font-size: 12px;
  color: var(--fg-muted);
}

.model-selector-value {
  font-size: 14px;
  font-weight: 500;
  color: var(--accent);
}

/* Messages */
.chat-messages {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 24px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.messages-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.message {
  max-width: 680px;
  width: 100%;
}

.message.user {
  align-self: flex-end;
}

.message.assistant {
  align-self: flex-start;
}

.message-label {
  font-size: 11px;
  font-weight: 500;
  color: var(--fg-muted);
  margin-bottom: 6px;
  padding-left: 4px;
}

.message.user .message-label {
  text-align: right;
  padding-left: 0;
  padding-right: 4px;
}

.message-bubble {
  padding: 14px 18px;
  border-radius: 24px;
  font-size: 14px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-word;
}

.message.user .message-bubble {
  background: var(--accent);
  color: #fff;
  border-bottom-right-radius: 6px;
}

.message.assistant .message-bubble {
  background: var(--bg-base);
  border: 1px solid var(--divider);
  border-bottom-left-radius: 6px;
}

.message-bubble.typing {
  color: var(--fg-muted);
  font-style: italic;
}

/* Input */
.chat-input {
  padding: 16px 24px 24px;
  background: #fff;
  flex-shrink: 0;
}

.input-wrapper {
  display: flex;
  gap: 12px;
  align-items: flex-end;
  background: var(--bg-card);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  border: 1px solid var(--divider);
  border-radius: 24px;
  padding: 8px;
  box-shadow: var(--shadow-md);
  transition: box-shadow 0.2s ease;
}

.input-wrapper:focus-within {
  box-shadow: var(--shadow-lg), 0 0 0 2px var(--accent-subtle);
}

.input-wrapper textarea {
  flex: 1;
  padding: 10px 12px;
  border: none;
  background: transparent;
  resize: none;
  font-size: 14px;
  font-family: inherit;
  line-height: 1.5;
  min-height: 24px;
  max-height: 120px;
  outline: none;
}

.input-wrapper textarea::placeholder {
  color: var(--fg-muted);
}

/* Version Tag */
.version-tag {
  position: absolute;
  bottom: 8px;
  right: 12px;
  font-size: 10px;
  color: var(--fg-muted);
  opacity: 0.5;
}

/* Empty State */
.empty-state {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: var(--fg-muted);
  text-align: center;
  gap: 12px;
}

.empty-icon {
  width: 64px;
  height: 64px;
  background: var(--accent-subtle);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 8px;
}

.empty-icon svg {
  width: 28px;
  height: 28px;
  stroke: var(--accent);
}

.empty-title {
  font-size: 16px;
  font-weight: 500;
  color: var(--fg-secondary);
}

.empty-desc {
  font-size: 13px;
}

/* Modal */
.modal-overlay {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.3);
  backdrop-filter: blur(4px);
  -webkit-backdrop-filter: blur(4px);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 100;
  animation: fadeIn 0.2s ease;
}

.modal {
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(24px);
  -webkit-backdrop-filter: blur(24px);
  border-radius: 24px;
  width: 440px;
  max-width: 90vw;
  padding: 28px;
  box-shadow: var(--shadow-lg);
}

.modal-title {
  font-size: 18px;
  font-weight: 600;
  margin-bottom: 24px;
}

.form-group {
  margin-bottom: 18px;
}

.form-group label {
  display: block;
  font-size: 12px;
  font-weight: 500;
  color: var(--fg-secondary);
  margin-bottom: 6px;
}

.form-group input {
  width: 100%;
  padding: 12px 14px;
  border: 1px solid var(--divider);
  border-radius: 12px;
  font-size: 14px;
  background: var(--bg-input);
  transition: all 0.2s ease;
  font-family: inherit;
}

.form-group input:focus {
  outline: none;
  border-color: var(--accent);
  box-shadow: 0 0 0 3px var(--accent-subtle);
}

.hint {
  font-size: 11px;
  color: var(--fg-muted);
  margin-top: 4px;
}

.form-error {
  color: #ef4444;
  font-size: 12px;
  padding: 10px 14px;
  background: #fef2f2;
  border-radius: 8px;
  margin-bottom: 16px;
  display: none;
}

.form-error.show {
  display: block;
}

.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 24px;
}

@keyframes fadeIn {
  from { opacity: 0; }
  to { opacity: 1; }
}

/* Responsive - Tablet and below */
@media (max-width: 1023px) {
  .sidebar {
    display: none;
  }
  
  .main {
    width: 100%;
  }
}

/* Mobile Responsive */
@media (max-width: 767px) {
  .main {
    padding-bottom: 0 !important;
    height: calc(100% - 56px);
  }
  
  .chat-header.md\:hidden {
    display: flex;
  }
  
  .sidebar.hidden.md\:flex,
  .chat-header.hidden.md\:flex {
    display: none;
  }
  
  .chat-header {
    padding: 12px 16px;
  }
  
  .chat-messages {
    padding: 16px;
    padding-bottom: 12px;
  }
  
  .chat-input {
    padding: 12px 16px;
    margin-top: -56px; /* Counteract main element's padding-bottom */
  }
  
  .message-bubble {
    padding: 12px 16px;
    max-width: 85%;
    font-size: 15px;
  }
  
  .input-wrapper {
    padding: 6px;
  }
  
  .input-wrapper textarea {
    font-size: 16px; /* Prevent iOS auto zoom */
  }
  
  /* Version tag */
  .version-tag {
    display: none;
  }
}
</style>