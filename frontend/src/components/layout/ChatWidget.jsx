import React, { useState, useEffect, useRef } from 'react'
import { MessageSquare, X, Send, User, Bot, CheckCircle2, Loader2, Sparkles, Phone, Mail } from 'lucide-react'
import { messageAPI } from '../../services/api'
import { formatDate } from '../../utils/helpers'
import socket from '../../services/socket'
import toast from 'react-hot-toast'

const ChatWidget = () => {
  const [isOpen, setIsOpen] = useState(false)
  const [step, setStep] = useState('form') // 'form' or 'chat'
  const [loading, setLoading] = useState(false)
  const [formData, setFormData] = useState({
    name: '',
    email: '',
    phone: '',
    subject: 'Hỗ trợ khách hàng',
    message: ''
  })
  const [messages, setMessages] = useState([])
  const messagesEndRef = useRef(null)

  const scrollToBottom = () => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' })
  }

  useEffect(() => {
    if (step === 'chat') {
      scrollToBottom()
    }
  }, [messages, step])

  // REAL-TIME: Listen for replies from admin
  useEffect(() => {
    const handleReplyReceived = (msg) => {
      const msgEmail = (msg.email || '').trim().toLowerCase()
      const userEmail = (formData.email || '').trim().toLowerCase()

      // Only handle if this reply belongs to the current user
      if (!userEmail || msgEmail !== userEmail) return

      console.log('✅ ChatWidget: Received real-time reply from admin:', msg)

      setMessages(prev => {
        const id = msg.id || msg._id
        // If somehow we already have it, skip
        if (prev.some(m => (m.id || m._id) === id)) return prev
        // Force senderType = ADMIN so bubble renders correctly
        return [...prev, { ...msg, senderType: 'ADMIN' }]
      })

      if (!isOpen) {
        toast.success('Bạn có tin nhắn mới từ hỗ trợ!', {
          icon: '💬',
          duration: 5000,
        })
      }
    }

    const handleNewMessage = (msg) => {
      const msgEmail = (msg.email || '').trim().toLowerCase()
      const userEmail = (formData.email || '').trim().toLowerCase()
      if (!userEmail || msgEmail !== userEmail) return
      setMessages(prev => {
        const id = msg.id || msg._id
        if (prev.some(m => (m.id || m._id) === id)) return prev
        return [...prev, msg]
      })
    }

    socket.on('reply_received', handleReplyReceived)
    socket.on('new_message', handleNewMessage)

    return () => {
      socket.off('reply_received', handleReplyReceived)
      socket.off('new_message', handleNewMessage)
    }
  }, [formData.email, isOpen])

  const fetchHistory = async (email) => {
    try {
      const res = await messageAPI.getConversationHistory(email)
      setMessages(res.messages || [])
    } catch (error) {
      console.error('Lỗi khi tải lịch sử chat:', error)
    }
  }

  const handleStartChat = async (e) => {
    e.preventDefault()
    if (!formData.name || !formData.email || !formData.message) {
      toast.error('Vui lòng điền các thông tin bắt buộc')
      return
    }

    setLoading(true)
    try {
      await messageAPI.create(formData)
      setStep('chat')
      fetchHistory(formData.email)
      toast.success('Yêu cầu đã được gửi!')
    } catch (error) {
      toast.error('Lỗi khi gửi yêu cầu. Vui lòng thử lại.')
    } finally {
      setLoading(false)
    }
  }

  const handleSendMore = async (e) => {
    e.preventDefault()
    if (!formData.message.trim()) return

    setLoading(true)
    try {
      await messageAPI.create({
        ...formData,
        subject: '[FOLLOW-UP] ' + formData.subject
      })
      
      setFormData(prev => ({ ...prev, message: '' }))
    } catch (error) {
      toast.error('Lỗi khi gửi tin nhắn')
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="fixed bottom-6 right-6 z-[9999] font-sans">
      {/* Toggle Button */}
      <button
        onClick={() => setIsOpen(!isOpen)}
        className={`w-14 h-14 rounded-2xl flex items-center justify-center shadow-premium transition-all active:scale-95 group ${
          isOpen ? 'bg-white text-gray-900 border border-gray-100 rotate-90' : 'bg-gray-900 text-white hover:bg-primary-600'
        }`}
      >
        {isOpen ? <X className="w-6 h-6" /> : (
          <div className="relative">
            <MessageSquare className="w-6 h-6" />
            <span className="absolute -top-1 -right-1 w-3 h-3 bg-primary-500 border-2 border-gray-100 rounded-full animate-pulse"></span>
          </div>
        )}
      </button>

      {/* Widget Content */}
      {isOpen && (
        <div className="absolute bottom-20 right-0 w-[380px] bg-white rounded-[32px] shadow-mega border border-gray-100 overflow-hidden flex flex-col animate-in fade-in slide-in-from-bottom-10 duration-500">
          {/* Header */}
          <div className="bg-gray-900 p-6 text-white relative overflow-hidden">
            <div className="relative z-10">
              <div className="flex items-center gap-3 mb-2">
                <div className="w-10 h-10 rounded-xl bg-white/10 backdrop-blur-md flex items-center justify-center">
                  <MessageSquare className="w-5 h-5 text-primary-400" />
                </div>
                <div>
                  <h3 className="text-sm font-black uppercase tracking-widest italic">Live Support</h3>
                  <div className="flex items-center gap-2">
                    <span className="w-1.5 h-1.5 bg-emerald-500 rounded-full animate-pulse"></span>
                    <span className="text-[10px] font-bold text-gray-400 uppercase tracking-tight">Trực tuyến 24/7</span>
                  </div>
                </div>
              </div>
              <p className="text-[11px] font-medium text-gray-300 leading-relaxed max-w-[80%]">
                Chào mừng bạn! Chúng tôi sẵn sàng hỗ trợ bạn bất cứ lúc nào.
              </p>
            </div>
            
            {/* Decor */}
            <div className="absolute -right-10 -top-10 w-40 h-40 bg-primary-600/20 rounded-full blur-3xl"></div>
            <div className="absolute -left-10 -bottom-10 w-40 h-40 bg-white/5 rounded-full blur-2xl"></div>
          </div>

          {step === 'chat' ? (
            <>
              {/* Chat Body */}
              <div className="flex-1 overflow-y-auto p-4 space-y-4 bg-slate-50/50 custom-scrollbar">
                {messages.map((msg, idx) => {
                  const isSelf = msg.senderType === 'USER' || (!msg.senderType && !msg.reply);
                  const isAdmin = msg.senderType === 'ADMIN';
                  const hasLegacyReply = msg.reply && msg.reply.message;

                  return (
                    <React.Fragment key={msg.id || msg._id || idx}>
                      {/* Message Bubble */}
                      <div className={`flex ${isSelf ? 'justify-end' : 'justify-start gap-2'}`}>
                        {!isSelf && (
                          <div className="w-6 h-6 rounded-lg bg-gray-900 flex items-center justify-center shrink-0 shadow-sm mt-1">
                            <Bot className="w-3.5 h-3.5 text-white" />
                          </div>
                        )}
                        <div className={`max-w-[85%] ${isSelf ? 'flex flex-col items-end' : ''}`}>
                          <div className={`${
                            isSelf 
                              ? 'bg-primary-600 text-white p-3 rounded-2xl rounded-tr-none shadow-premium' 
                              : 'bg-white p-3 rounded-2xl rounded-tl-none shadow-sm border border-gray-100'
                          }`}>
                            <p className={`text-xs font-bold leading-relaxed ${!isSelf ? 'text-gray-700 italic' : ''}`}>
                              {isSelf ? msg.message : `"${msg.message}"`}
                            </p>
                          </div>
                          <span className={`text-[8px] font-bold text-gray-300 mt-1 block uppercase ${isSelf ? 'text-right mr-1' : 'ml-1'}`}>
                            {formatDate(msg.createdAt)}
                          </span>
                        </div>
                      </div>

                      {/* Legacy Admin Reply (Backward compatibility) */}
                      {hasLegacyReply && (
                        <div className="flex justify-start gap-2">
                          <div className="w-6 h-6 rounded-lg bg-gray-900 flex items-center justify-center shrink-0 shadow-sm mt-1">
                            <Bot className="w-3.5 h-3.5 text-white" />
                          </div>
                          <div className="max-w-[85%]">
                            <div className="bg-white p-3 rounded-2xl rounded-tl-none shadow-sm border border-gray-100">
                              <p className="text-xs font-bold text-gray-700 leading-relaxed italic">"{msg.reply.message}"</p>
                            </div>
                            <span className="text-[8px] font-bold text-gray-300 mt-1 block uppercase">{formatDate(msg.reply.repliedAt)}</span>
                          </div>
                        </div>
                      )}
                    </React.Fragment>
                  )
                })}
                <div ref={messagesEndRef} />
              </div>

              {/* Input */}
              <div className="p-4 bg-white border-t border-gray-50">
                <form onSubmit={handleSendMore} className="relative flex items-center gap-2">
                  <div className="flex-1 relative">
                    <input
                      type="text"
                      placeholder="Nhập tin nhắn..."
                      value={formData.message}
                      onChange={(e) => setFormData(prev => ({ ...prev, message: e.target.value }))}
                      className="w-full pl-4 pr-10 py-3 bg-gray-50 border border-transparent rounded-xl text-xs font-bold text-gray-900 placeholder:text-gray-300 focus:bg-white focus:border-primary-600 focus:ring-0 transition-all"
                    />
                    <button
                      type="submit"
                      disabled={!formData.message.trim() || loading}
                      className="absolute right-1 text-primary-600 p-2 hover:translate-x-1 transition-transform disabled:opacity-0"
                    >
                      <Send className="w-4 h-4" />
                    </button>
                  </div>
                </form>
              </div>
            </>
          ) : (
            <div className="flex-1 overflow-y-auto p-8 custom-scrollbar">
               <form onSubmit={handleStartChat} className="space-y-4">
                  <div className="space-y-1.5">
                    <label className="text-[10px] font-bold text-gray-400 uppercase tracking-widest flex items-center gap-2">
                      <User className="w-3 h-3" /> Họ tên
                    </label>
                    <input 
                      type="text"
                      required
                      placeholder="Nguyễn Văn A"
                      value={formData.name}
                      onChange={(e) => setFormData(prev => ({ ...prev, name: e.target.value }))}
                      className="w-full px-4 py-3 bg-gray-50 border border-transparent rounded-xl text-xs font-bold text-gray-900 placeholder:text-gray-300 focus:bg-white focus:border-primary-600 focus:ring-0 transition-all"
                    />
                  </div>

                  <div className="space-y-1.5">
                    <label className="text-[10px] font-bold text-gray-400 uppercase tracking-widest flex items-center gap-2">
                      <Mail className="w-3 h-3" /> Email của bạn
                    </label>
                    <input 
                      type="email"
                      required
                      placeholder="example@gmail.com"
                      value={formData.email}
                      onChange={(e) => setFormData(prev => ({ ...prev, email: e.target.value }))}
                      className="w-full px-4 py-3 bg-gray-50 border border-transparent rounded-xl text-xs font-bold text-gray-900 placeholder:text-gray-300 focus:bg-white focus:border-primary-600 focus:ring-0 transition-all"
                    />
                  </div>

                  <div className="space-y-1.5">
                    <label className="text-[10px] font-bold text-gray-400 uppercase tracking-widest flex items-center gap-2">
                      <MessageSquare className="w-3 h-3" /> Nội dung cần hỗ trợ
                    </label>
                    <textarea 
                      required
                      rows="3"
                      placeholder="Tôi cần tư vấn về sản phẩm..."
                      value={formData.message}
                      onChange={(e) => setFormData(prev => ({ ...prev, message: e.target.value }))}
                      className="w-full px-4 py-3 bg-gray-50 border border-transparent rounded-xl text-xs font-bold text-gray-900 placeholder:text-gray-300 focus:bg-white focus:border-primary-600 focus:ring-0 transition-all resize-none"
                    />
                  </div>

                  <button 
                    type="submit"
                    disabled={loading}
                    className="w-full py-4 bg-gray-900 text-white rounded-2xl text-xs font-black uppercase tracking-widest shadow-premium hover:bg-primary-600 transition-all active:scale-95 flex items-center justify-center gap-2 mt-4"
                  >
                    {loading ? <Loader2 className="w-4 h-4 animate-spin" /> : (
                      <>Bắt đầu trò chuyện <Sparkles className="w-3.5 h-3.5" /></>
                    )}
                  </button>
               </form>
            </div>
          )}
          
          {/* Footer */}
          <div className="p-3 bg-gray-50 text-center border-t border-gray-100 italic">
            <p className="text-[8px] font-bold text-gray-300 uppercase tracking-widest">Powered by Antigravity AI Engine</p>
          </div>
        </div>
      )}
    </div>
  )
}

export default ChatWidget
