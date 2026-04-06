import React, { useState, useEffect, useCallback, useRef } from 'react'
import {
  MessageSquare,
  Search,
  CheckCircle2,
  User,
  Send,
  Mail,
  AlertCircle,
  Bot
} from 'lucide-react'
import { messageAPI } from '../../services/api'
import { formatDate } from '../../utils/helpers'
import LoadingSpinner from '../../components/common/LoadingSpinner'
import toast from 'react-hot-toast'
import socket from '../../services/socket'

const AdminMessagesPage = () => {
  const [conversations, setConversations] = useState([])
  const [loading, setLoading] = useState(true)
  const [selectedConversation, setSelectedConversation] = useState(null)
  const [threadMessages, setThreadMessages] = useState([])
  const [loadingThread, setLoadingThread] = useState(false)
  const [replyText, setReplyText] = useState('')
  const [sendingReply, setSendingReply] = useState(false)
  const [searchTerm, setSearchTerm] = useState('')

  const messagesEndRef = useRef(null)

  // ── KEY FIX: use a ref to always have the latest selectedConversation
  // inside socket listeners without re-registering them every time it changes.
  const selectedConvRef = useRef(null)
  useEffect(() => {
    selectedConvRef.current = selectedConversation
  }, [selectedConversation])

  // ── Track IDs we already rendered optimistically so the socket event is skipped
  const pendingIdsRef = useRef(new Set())

  const scrollToBottom = () => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' })
  }

  useEffect(() => {
    scrollToBottom()
  }, [threadMessages])

  // ── Fetch conversation list ──────────────────────────────────────────────
  const fetchConversations = useCallback(async () => {
    setLoading(true)
    try {
      const res = await messageAPI.getConversations()
      setConversations(res.conversations || [])
    } catch {
      toast.error('Không thể tải danh sách cuộc trò chuyện')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    fetchConversations()
  }, [fetchConversations])

  // ── Fetch thread for a selected conversation ─────────────────────────────
  const fetchThreadHistory = async (email) => {
    setLoadingThread(true)
    try {
      const res = await messageAPI.getConversationHistory(email)
      setThreadMessages(res.messages || [])
    } catch {
      toast.error('Không thể tải lịch sử trò chuyện')
    } finally {
      setLoadingThread(false)
    }
  }

  // ── Socket listeners — registered ONCE, use ref for current conv ─────────
  useEffect(() => {
    const handleConnect = () => {}

    const handleConnectError = (err) => {
      console.error('❌ Socket error:', err)
      toast.error('Lỗi kết nối máy chủ chat', { id: 'socket-err' })
    }

    // A user sent a new message
    const handleNewMessage = (msg) => {
      const msgEmail = (msg.email || '').trim().toLowerCase()

      // Update sidebar
      setConversations(prev => {
        const idx = prev.findIndex(c => (c.email || '').toLowerCase() === msgEmail)
        const updatedConv = {
          _id: msgEmail,
          name: msg.name,
          email: msgEmail,
          lastMessage: msg.message,
          lastCreatedAt: msg.createdAt,
          status: 'UNREAD',
          unreadCount: (idx !== -1 ? prev[idx].unreadCount : 0) + 1
        }
        const rest = idx !== -1 ? prev.filter((_, i) => i !== idx) : [...prev]
        return [updatedConv, ...rest]
      })

      // Append bubble if this conversation is open
      const current = selectedConvRef.current
      if (current && (current.email || '').toLowerCase() === msgEmail) {
        setThreadMessages(prev => {
          if (prev.some(m => (m.id || m._id) === (msg.id || msg._id))) return prev
          return [...prev, msg]
        })
      }

      toast.success(`Tin nhắn mới từ ${msg.name}!`, { icon: '💬', duration: 4000 })
    }

    // Admin reply was persisted (broadcast to all, including this tab)
    const handleReplyReceived = (msg) => {
      const msgEmail = (msg.email || '').trim().toLowerCase()
      const msgId = msg.id || msg._id

      // Update sidebar
      setConversations(prev => {
        const idx = prev.findIndex(c => (c.email || '').toLowerCase() === msgEmail)
        if (idx === -1) return prev
        const updatedConv = {
          ...prev[idx],
          lastMessage: `Bạn: ${msg.message}`,
          lastCreatedAt: msg.createdAt,
          status: 'READ',
          unreadCount: 0
        }
        const rest = prev.filter((_, i) => i !== idx)
        return [updatedConv, ...rest]
      })

      // Append to open thread
      const current = selectedConvRef.current
      if (current && (current.email || '').toLowerCase() === msgEmail) {
        // Skip if we already added this via optimistic update (pendingIdsRef)
        if (pendingIdsRef.current.has(msgId)) {
          pendingIdsRef.current.delete(msgId)
          return
        }
        setThreadMessages(prev => {
          if (prev.some(m => (m.id || m._id) === msgId)) return prev
          return [...prev, { ...msg, senderType: 'ADMIN' }]
        })
      }
    }

    socket.on('connect', handleConnect)
    socket.on('connect_error', handleConnectError)
    socket.on('new_message', handleNewMessage)
    socket.on('reply_received', handleReplyReceived)

    return () => {
      socket.off('connect', handleConnect)
      socket.off('connect_error', handleConnectError)
      socket.off('new_message', handleNewMessage)
      socket.off('reply_received', handleReplyReceived)
    }
  }, []) // ← empty deps: register once, use ref inside

  // ── Select conversation ──────────────────────────────────────────────────
  const handleSelectConversation = (conv) => {
    setSelectedConversation(conv)
    fetchThreadHistory(conv.email)
    setReplyText('')
    setConversations(prev =>
      prev.map(c =>
        (c.email || '').toLowerCase() === (conv.email || '').toLowerCase()
          ? { ...c, unreadCount: 0, status: 'READ' }
          : c
      )
    )
  }

  // ── Send admin reply ─────────────────────────────────────────────────────
  const handleReply = async (e) => {
    if (e) e.preventDefault()
    const text = replyText.trim()
    if (!text || !selectedConversation || sendingReply) return

    const email = selectedConversation.email

    // 1. Optimistically render the bubble immediately
    const tempId = `temp-${Date.now()}`
    const optimisticMsg = {
      id: tempId,
      name: 'Admin',
      email,
      message: text,
      senderType: 'ADMIN',
      status: 'READ',
      createdAt: new Date().toISOString()
    }
    setThreadMessages(prev => [...prev, optimisticMsg])
    setReplyText('')

    setSendingReply(true)
    try {
      // 2. Persist via new clean endpoint (no ID dependency)
      const saved = await messageAPI.adminSend(email, text)
      const realId = saved.id || saved._id

      // 3. Atomically handle the race: socket may arrive BEFORE this line
      setThreadMessages(prev => {
        const socketAlreadyAdded = prev.some(m => (m.id || m._id) === realId)
        if (socketAlreadyAdded) {
          // Socket beat API response → real bubble already in list, just remove temp
          return prev.filter(m => m.id !== tempId)
        }
        // Normal case: socket hasn't arrived yet → replace temp with real, mark pending
        pendingIdsRef.current.add(realId)
        return prev.map(m => m.id === tempId ? { ...saved, senderType: 'ADMIN' } : m)
      })

      // 5. Update sidebar
      setConversations(prev =>
        prev.map(c =>
          (c.email || '').toLowerCase() === email.toLowerCase()
            ? { ...c, status: 'READ', lastMessage: `Bạn: ${text}`, lastCreatedAt: saved.createdAt }
            : c
        )
      )
    } catch (err) {
      console.error('Admin send error:', err)
      // Rollback optimistic bubble
      setThreadMessages(prev => prev.filter(m => m.id !== tempId))
      setReplyText(text)
      toast.error('Gửi tin nhắn thất bại')
    } finally {
      setSendingReply(false)
    }
  }

  // Send on Enter (Shift+Enter = new line)
  const handleKeyDown = (e) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault()
      handleReply()
    }
  }

  const filteredConversations = conversations.filter(conv => {
    const term = searchTerm.toLowerCase()
    return (
      (conv.name || '').toLowerCase().includes(term) ||
      (conv.email || '').toLowerCase().includes(term) ||
      (conv.lastMessage || '').toLowerCase().includes(term)
    )
  })

  return (
    <div className="h-[calc(100vh-140px)] flex flex-col gap-6 font-sans">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-gray-900 uppercase tracking-tight">Hộp thư hỗ trợ</h1>
          <p className="text-xs font-bold text-gray-400 mt-1 uppercase tracking-widest">Quản lý hội thoại theo khách hàng</p>
        </div>
      </div>

      {loading ? (
        <div className="flex-1 flex items-center justify-center"><LoadingSpinner /></div>
      ) : (
        <div className="flex-1 flex gap-6 overflow-hidden">

          {/* ── Sidebar: Conversation List ── */}
          <div className="w-1/3 flex flex-col bg-white rounded-3xl border border-gray-100 shadow-sm overflow-hidden">
            <div className="p-4 border-b border-gray-50 bg-gray-50/30">
              <div className="relative">
                <input
                  type="text"
                  placeholder="Tìm kiếm hội thoại..."
                  value={searchTerm}
                  onChange={(e) => setSearchTerm(e.target.value)}
                  className="w-full pl-10 pr-4 py-2.5 bg-white border border-gray-100 rounded-xl text-xs font-bold focus:ring-4 focus:ring-primary-50 transition-all"
                />
                <Search className="absolute left-3.5 top-1/2 -translate-y-1/2 w-4 h-4 text-gray-300" />
              </div>
            </div>

            <div className="flex-1 overflow-y-auto custom-scrollbar">
              {filteredConversations.length === 0 ? (
                <div className="p-10 text-center flex flex-col items-center justify-center h-full">
                  <AlertCircle className="w-10 h-10 text-gray-100 mb-3" />
                  <p className="text-xs font-bold text-gray-300 uppercase tracking-widest">Không có hội thoại nào</p>
                </div>
              ) : (
                filteredConversations.map((conv) => (
                  <div
                    key={conv.email}
                    onClick={() => handleSelectConversation(conv)}
                    className={`p-5 border-b border-gray-50 cursor-pointer transition-all hover:bg-slate-50 relative group ${
                      selectedConversation?.email === conv.email ? 'bg-slate-50 border-r-4 border-r-primary-600' : ''
                    }`}
                  >
                    <div className="flex justify-between items-start mb-2">
                      <div className="flex gap-2">
                        <span className={`text-[9px] font-black uppercase tracking-widest px-2 py-0.5 rounded-full ${
                          conv.status === 'UNREAD' ? 'bg-amber-100 text-amber-600' : 'bg-emerald-100 text-emerald-600'
                        }`}>
                          {conv.status === 'UNREAD' ? 'Mới' : 'Đã xem'}
                        </span>
                        {conv.unreadCount > 0 && (
                          <span className="bg-red-500 text-white text-[9px] font-bold px-1.5 rounded-full flex items-center justify-center min-w-[18px]">
                            {conv.unreadCount}
                          </span>
                        )}
                      </div>
                      <span className="text-[10px] font-bold text-gray-300">{formatDate(conv.lastCreatedAt)}</span>
                    </div>
                    <h4 className="text-sm font-bold text-gray-900 group-hover:text-primary-600 transition-colors uppercase truncate">{conv.name}</h4>
                    <p className="text-[11px] font-bold text-gray-400 mt-1 line-clamp-1 italic">"{conv.lastMessage}"</p>
                  </div>
                ))
              )}
            </div>
          </div>

          {/* ── Main: Chat Thread ── */}
          <div className="flex-1 bg-white rounded-3xl border border-gray-100 shadow-sm flex flex-col overflow-hidden relative">
            {selectedConversation ? (
              <>
                {/* Header */}
                <div className="p-6 border-b border-gray-50 flex items-center justify-between bg-white z-10">
                  <div className="flex items-center gap-4">
                    <div className="w-12 h-12 rounded-2xl bg-gray-900 flex items-center justify-center text-white text-lg font-bold italic shadow-lg shadow-gray-200">
                      {selectedConversation.name.charAt(0).toUpperCase()}
                    </div>
                    <div>
                      <h2 className="text-base font-bold text-gray-900 uppercase tracking-tight">{selectedConversation.name}</h2>
                      <div className="flex items-center gap-1.5 text-[10px] font-bold text-gray-400 mt-1">
                        <Mail className="w-3 h-3" />
                        {selectedConversation.email}
                      </div>
                    </div>
                  </div>
                  {/* Live indicator */}
                  <div className="flex items-center gap-2">
                    <span className="w-2 h-2 rounded-full bg-emerald-400 animate-pulse" />
                    <span className="text-[10px] font-bold text-emerald-500 uppercase tracking-widest">Trực tuyến</span>
                  </div>
                </div>

                {/* Messages */}
                <div className="flex-1 overflow-y-auto p-8 space-y-6 bg-slate-50/10 custom-scrollbar">
                  {loadingThread ? (
                    <div className="flex h-full items-center justify-center"><LoadingSpinner /></div>
                  ) : (
                    threadMessages.map((msg, idx) => {
                      const isAdmin = msg.senderType === 'ADMIN'
                      const hasOldReply = msg.reply && msg.reply.message

                      return (
                        <React.Fragment key={msg.id || msg._id || `msg-${idx}`}>
                          {/* Primary bubble */}
                          <div className={`flex ${isAdmin ? 'flex-row-reverse' : 'flex-row'} gap-3 items-end`}>
                            <div className={`w-8 h-8 rounded-xl flex items-center justify-center shrink-0 ${
                              isAdmin ? 'bg-primary-600 shadow-lg shadow-primary-100' : 'bg-gray-100'
                            }`}>
                              {isAdmin ? <Bot className="w-4 h-4 text-white" /> : <User className="w-4 h-4 text-gray-400" />}
                            </div>
                            <div className={`max-w-[75%] ${isAdmin ? 'flex flex-col items-end' : ''}`}>
                              <div className={
                                isAdmin
                                  ? 'bg-primary-600 px-4 py-3 rounded-3xl rounded-br-md shadow-premium text-white'
                                  : 'bg-white px-4 py-3 rounded-3xl rounded-bl-md shadow-sm border border-gray-100'
                              }>
                                <p className={`text-sm leading-relaxed ${isAdmin ? 'font-semibold' : 'text-gray-700'}`}>
                                  {msg.message}
                                </p>
                              </div>
                              <span className={`text-[9px] font-bold mt-1.5 block uppercase tracking-widest ${
                                isAdmin ? 'text-primary-400 mr-1' : 'text-gray-300 ml-1'
                              }`}>
                                {isAdmin ? 'Admin · ' : ((msg.name || '') + ' · ')}
                                {formatDate(msg.createdAt)}
                              </span>
                            </div>
                          </div>

                          {/* Backward compat: old inline reply */}
                          {hasOldReply && (
                            <div className="flex flex-row-reverse gap-3 items-end">
                              <div className="w-8 h-8 rounded-xl bg-primary-600 flex items-center justify-center shrink-0 shadow-lg shadow-primary-100">
                                <CheckCircle2 className="w-4 h-4 text-white" />
                              </div>
                              <div className="max-w-[75%] flex flex-col items-end">
                                <div className="bg-primary-600 px-4 py-3 rounded-3xl rounded-br-md shadow-premium text-white">
                                  <p className="text-sm font-semibold leading-relaxed">{msg.reply.message}</p>
                                </div>
                                <span className="text-[9px] font-bold text-primary-400 mt-1.5 mr-1 block uppercase tracking-widest">
                                  Admin · {formatDate(msg.reply.repliedAt)}
                                </span>
                              </div>
                            </div>
                          )}
                        </React.Fragment>
                      )
                    })
                  )}
                  <div ref={messagesEndRef} />
                </div>

                {/* Input */}
                <div className="p-5 border-t border-gray-50 bg-white">
                  <form onSubmit={handleReply} className="flex items-end gap-3">
                    <div className="flex-1 relative">
                      <textarea
                        rows={1}
                        placeholder="Nhập nội dung phản hồi... (Enter để gửi)"
                        value={replyText}
                        onChange={(e) => setReplyText(e.target.value)}
                        onKeyDown={handleKeyDown}
                        className="w-full pl-5 pr-14 py-4 bg-gray-50 border border-transparent rounded-2xl text-sm font-semibold text-slate-800 placeholder:text-gray-300 focus:bg-white focus:border-primary-600 focus:ring-0 transition-all resize-none overflow-hidden"
                        style={{ minHeight: '52px', maxHeight: '120px' }}
                      />
                      <button
                        type="submit"
                        disabled={!replyText.trim() || sendingReply}
                        className="absolute right-2 bottom-2 p-2.5 bg-primary-600 text-white rounded-xl shadow-lg hover:bg-primary-700 disabled:opacity-30 disabled:cursor-not-allowed transition-all active:scale-95"
                      >
                        {sendingReply
                          ? <span className="w-4 h-4 border-2 border-white border-t-transparent rounded-full animate-spin block" />
                          : <Send className="w-4 h-4" />
                        }
                      </button>
                    </div>
                  </form>
                </div>
              </>
            ) : (
              <div className="flex-1 flex flex-col items-center justify-center text-center p-10 bg-slate-50/10">
                <div className="w-24 h-24 bg-white rounded-full flex items-center justify-center shadow-xl mb-6 relative">
                  <MessageSquare className="w-10 h-10 text-gray-100" />
                  <div className="absolute top-0 right-0 w-6 h-6 bg-primary-500 border-4 border-white rounded-full animate-ping" />
                </div>
                <h3 className="text-xl font-bold text-gray-900 uppercase tracking-tight">Chọn cuộc hội thoại</h3>
                <p className="text-[10px] font-bold text-gray-400 mt-2 uppercase tracking-[0.2em] max-w-xs leading-loose">
                  Chọn từ danh sách bên trái để phản hồi khách hàng
                </p>
              </div>
            )}
          </div>

        </div>
      )}
    </div>
  )
}

export default AdminMessagesPage
