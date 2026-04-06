import React, { useState, useEffect, useRef } from 'react'
import { MessageCircle, X, Send, Bot, Minus, Mail, ChevronRight } from 'lucide-react'
import { messageAPI } from '../../services/api'
import { useAuth } from '../../contexts/AuthContext'
import socket from '../../services/socket'

const GUEST_EMAIL_KEY = 'chat_guest_email'
const GUEST_NAME_KEY = 'chat_guest_name'

const ChatWidget = () => {
  const { user } = useAuth()
  const [isOpen, setIsOpen] = useState(false)
  const [isTyping, setIsTyping] = useState(false)
  const messagesEndRef = useRef(null)

  // ── Guest identity (persisted in localStorage) ──────────────────────────
  const [guestEmail, setGuestEmail] = useState(() => localStorage.getItem(GUEST_EMAIL_KEY) || '')
  const [guestName, setGuestName] = useState(() => localStorage.getItem(GUEST_NAME_KEY) || '')
  const [showGuestForm, setShowGuestForm] = useState(false)

  // The "effective" email is auth user email OR saved guest email
  const effectiveEmail = (user?.email || guestEmail || '').trim().toLowerCase()

  // ── Messages ─────────────────────────────────────────────────────────────
  const initialMessages = [
    { id: 'init-1', text: "Chào mừng bạn đến với Men's Fashion Store! 👋", sender: 'bot', time: now() },
    { id: 'init-2', text: 'Tôi có thể giúp gì cho bạn hôm nay?', sender: 'bot', time: now() }
  ]
  const [messages, setMessages] = useState(initialMessages)
  const [inputValue, setInputValue] = useState('')

  function now() {
    return new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
  }

  const scrollToBottom = () => messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' })
  useEffect(() => { if (isOpen) scrollToBottom() }, [isOpen, messages, isTyping])

  // ── Load history on user change ─────────────────────────────────────────
  useEffect(() => {
    const loadHistory = async () => {
      if (user) {
        try {
          const res = await messageAPI.getMyMessages()
          const apiMessages = Array.isArray(res) ? res : (res.messages || [])
          if (apiMessages.length === 0) { setMessages(initialMessages); return }

          const formatted = apiMessages.flatMap((msg, i) => {
            const items = [{
              id: msg._id || msg.id || `m-${i}`,
              text: msg.message || '',
              sender: 'user',
              time: msg.createdAt ? new Date(msg.createdAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }) : now()
            }]
            // Legacy inline reply
            if (msg.replyContent) {
              items.push({
                id: `${msg._id || i}_reply`,
                text: msg.replyContent,
                sender: 'bot',
                time: msg.updatedAt ? new Date(msg.updatedAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }) : now()
              })
            } else if (msg.reply && msg.reply.message) {
              items.push({
                id: `${msg._id || i}_reply`,
                text: msg.reply.message,
                sender: 'bot',
                time: msg.reply.repliedAt ? new Date(msg.reply.repliedAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }) : now()
              })
            }
            return items
          })
          setMessages([...initialMessages, ...formatted])
        } catch (err) {
          console.error('Failed to load chat history:', err)
          setMessages(initialMessages)
        }
      } else {
        // Guest: restore from localStorage
        try {
          const saved = localStorage.getItem('guest_chat_history')
          if (saved) {
            const parsed = JSON.parse(saved)
            if (Array.isArray(parsed) && parsed.length > 0) {
              setMessages(parsed)
              return
            }
          }
        } catch (_) { /* ignore */ }
        setMessages(initialMessages)
      }
    }
    loadHistory()
  }, [user])

  // ── Persist guest chat to localStorage ──────────────────────────────────
  useEffect(() => {
    if (!user && messages.length > 2) {
      localStorage.setItem('guest_chat_history', JSON.stringify(messages))
    }
  }, [messages, user])

  // ── Socket: real-time admin replies ─────────────────────────────────────
  useEffect(() => {
    const handleConnect = () => {}
    const handleConnectError = () => {}

    const handleReplyReceived = (data) => {
      const dataEmail = (data.email || '').trim().toLowerCase()
      const myEmail = (user?.email || guestEmail || '').trim().toLowerCase()

      // Only show if it's for this user/guest
      if (!dataEmail || !myEmail || dataEmail !== myEmail) return

      const text = data.message || (data.reply && data.reply.message) || ''
      if (!text) return

      setIsTyping(true)
      setTimeout(() => {
        setIsTyping(false)
        const replyId = `reply_${data.id || data._id || Date.now()}`
        setMessages(prev => {
          if (prev.some(m => m.id === replyId)) return prev
          return [...prev, {
            id: replyId,
            text,
            sender: 'bot',
            time: data.createdAt
              ? new Date(data.createdAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
              : now()
          }]
        })
      }, 800)
    }

    socket.on('connect', handleConnect)
    socket.on('connect_error', handleConnectError)
    socket.on('reply_received', handleReplyReceived)

    return () => {
      socket.off('connect', handleConnect)
      socket.off('connect_error', handleConnectError)
      socket.off('reply_received', handleReplyReceived)
    }
  }, [user, guestEmail])

  // ── Send message ─────────────────────────────────────────────────────────
  const handleSend = async (e) => {
    e.preventDefault()
    const text = inputValue.trim()
    if (!text) return

    // If guest and no email yet, show form
    if (!user && !guestEmail) {
      setShowGuestForm(true)
      return
    }

    const msgId = `msg_${Date.now()}`
    setMessages(prev => [...prev, { id: msgId, text, sender: 'user', time: now() }])
    setInputValue('')

    try {
      await messageAPI.sendMessage({
        message: text,
        name: user?.name || guestName || 'Khách',
        email: user?.email || guestEmail,
        phone: '',
        subject: 'Chat hỗ trợ'
      })
    } catch (err) {
      console.error('Chat send failed:', err)
    }
  }

  // ── Save guest info ───────────────────────────────────────────────────────
  const handleSaveGuest = (e) => {
    e.preventDefault()
    const name = e.target.guestName.value.trim()
    const email = e.target.guestEmail.value.trim().toLowerCase()
    if (!email) return
    setGuestName(name || 'Khách')
    setGuestEmail(email)
    localStorage.setItem(GUEST_EMAIL_KEY, email)
    localStorage.setItem(GUEST_NAME_KEY, name || 'Khách')
    setShowGuestForm(false)
  }

  return (
    <div className="fixed bottom-6 right-6 z-[9999]" style={{ fontFamily: '"Be Vietnam Pro", sans-serif' }}>
      {/* Floating Button */}
      {!isOpen && (
        <button
          onClick={() => setIsOpen(true)}
          className="w-14 h-14 bg-gray-900 text-white rounded-full flex items-center justify-center shadow-2xl hover:bg-primary-600 hover:scale-110 transition-all duration-300 group relative"
        >
          <MessageCircle className="w-6 h-6 group-hover:rotate-12 transition-transform" />
          <span className="absolute -top-1 -right-1 w-4 h-4 bg-emerald-500 border-2 border-white rounded-full animate-pulse" />
          <div className="absolute right-full mr-4 px-3 py-2 bg-white text-gray-900 text-[11px] font-bold uppercase tracking-tight whitespace-nowrap rounded-lg shadow-xl opacity-0 group-hover:opacity-100 transition-opacity pointer-events-none border border-gray-100">
            Hỗ trợ trực tuyến
            <div className="absolute top-1/2 -right-1 -translate-y-1/2 w-2 h-2 bg-white border-r border-t border-gray-100 rotate-45" />
          </div>
        </button>
      )}

      {/* Chat Window */}
      {isOpen && (
        <div className="w-[380px] h-[550px] bg-white rounded-3xl shadow-[0_20px_60px_-15px_rgba(0,0,0,0.3)] flex flex-col overflow-hidden border border-gray-100 animate-in slide-in-from-bottom-10 fade-in duration-500">
          {/* Header */}
          <div className="p-6 bg-gray-900 text-white flex items-center justify-between">
            <div className="flex items-center gap-4">
              <div className="relative">
                <div className="w-10 h-10 rounded-xl bg-white/10 flex items-center justify-center">
                  <Bot className="w-5 h-5 text-white" />
                </div>
                <span className="absolute -bottom-0.5 -right-0.5 w-3 h-3 bg-emerald-500 border-2 border-gray-900 rounded-full" />
              </div>
              <div>
                <h3 className="text-sm font-bold uppercase tracking-tight">Hỗ Trợ Khách Hàng</h3>
                <div className="flex items-center gap-1.5">
                  <span className="w-1.5 h-1.5 bg-emerald-500 rounded-full animate-pulse" />
                  <span className="text-[10px] font-bold text-emerald-400">Đang trực tuyến</span>
                </div>
              </div>
            </div>
            <div className="flex items-center gap-2">
              <button onClick={() => setIsOpen(false)} className="p-2 hover:bg-white/10 rounded-lg transition-colors">
                <Minus className="w-4 h-4" />
              </button>
              <button onClick={() => setIsOpen(false)} className="p-2 hover:bg-white/10 rounded-lg transition-colors">
                <X className="w-4 h-4" />
              </button>
            </div>
          </div>

          {/* Guest email form overlay */}
          {showGuestForm && (
            <div className="absolute inset-0 z-10 bg-white/95 backdrop-blur-sm flex flex-col items-center justify-center p-8 gap-4">
              <Mail className="w-10 h-10 text-primary-600" />
              <h4 className="text-sm font-bold text-gray-900 text-center uppercase tracking-tight">Để nhận phản hồi từ admin</h4>
              <form onSubmit={handleSaveGuest} className="w-full space-y-3">
                <input
                  name="guestName"
                  type="text"
                  placeholder="Tên của bạn"
                  className="w-full px-4 py-3 bg-gray-50 border border-transparent rounded-xl text-sm font-medium focus:bg-white focus:border-primary-600 focus:ring-0 transition-all"
                />
                <input
                  name="guestEmail"
                  type="email"
                  required
                  placeholder="Email của bạn *"
                  className="w-full px-4 py-3 bg-gray-50 border border-transparent rounded-xl text-sm font-medium focus:bg-white focus:border-primary-600 focus:ring-0 transition-all"
                />
                <button type="submit" className="w-full py-3 bg-gray-900 text-white rounded-xl text-xs font-bold uppercase tracking-widest hover:bg-primary-600 transition-all flex items-center justify-center gap-2">
                  Bắt đầu chat <ChevronRight className="w-4 h-4" />
                </button>
              </form>
            </div>
          )}

          {/* Messages */}
          <div className="flex-1 overflow-y-auto p-6 space-y-4 bg-slate-50/50">
            {messages.map((msg) => (
              <div key={msg.id} className={`flex ${msg.sender === 'user' ? 'justify-end' : 'justify-start'}`}>
                <div className={`max-w-[80%] flex flex-col ${msg.sender === 'user' ? 'items-end' : 'items-start'}`}>
                  <div className={`px-4 py-3 rounded-2xl text-sm font-medium shadow-sm ${
                    msg.sender === 'user'
                      ? 'bg-gray-900 text-white rounded-tr-none'
                      : 'bg-white text-gray-800 rounded-tl-none border border-gray-100'
                  }`}>
                    {msg.text}
                  </div>
                  <span className="text-[10px] text-gray-400 mt-1 font-bold">{msg.time}</span>
                </div>
              </div>
            ))}

            {isTyping && (
              <div className="flex justify-start">
                <div className="bg-white px-4 py-3 rounded-2xl rounded-tl-none border border-gray-100 shadow-sm flex gap-1.5 items-center">
                  <span className="w-2 h-2 bg-gray-400 rounded-full animate-bounce" />
                  <span className="w-2 h-2 bg-gray-400 rounded-full animate-bounce [animation-delay:0.2s]" />
                  <span className="w-2 h-2 bg-gray-400 rounded-full animate-bounce [animation-delay:0.4s]" />
                </div>
              </div>
            )}
            <div ref={messagesEndRef} />
          </div>

          {/* Input */}
          <form onSubmit={handleSend} className="p-4 bg-white border-t border-gray-100">
            <div className="relative flex items-center">
              <input
                type="text"
                value={inputValue}
                onChange={(e) => setInputValue(e.target.value)}
                placeholder={user || guestEmail ? 'Nhập tin nhắn...' : 'Nhắn tin (cần email để nhận phản hồi)...'}
                className="w-full pl-5 pr-12 py-3 bg-gray-50 border border-transparent rounded-2xl text-sm font-medium text-gray-900 focus:bg-white focus:border-gray-900 focus:ring-0 transition-all placeholder:text-gray-400"
              />
              <button
                type="submit"
                disabled={!inputValue.trim()}
                className="absolute right-2 p-2 bg-gray-900 text-white rounded-xl hover:bg-primary-600 transition-colors disabled:opacity-30 disabled:hover:bg-gray-900"
              >
                <Send className="w-4 h-4" />
              </button>
            </div>
            <p className="text-center text-[10px] text-gray-400 mt-3 font-medium uppercase tracking-normal">
              Điện thoại: 090.123.4567 • Email: support@domain.com
            </p>
          </form>
        </div>
      )}
    </div>
  )
}

export default ChatWidget
