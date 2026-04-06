import React, { useState, useEffect, useCallback } from 'react'
import { 
  Star, 
  MessageSquare, 
  CheckCircle2, 
  XCircle, 
  Trash2, 
  Filter, 
  Search, 
  MoreHorizontal,
  ChevronRight,
  User,
  ShoppingBag,
  ExternalLink,
  ThumbsUp,
  AlertCircle,
  Clock,
  RefreshCw
} from 'lucide-react'
import { reviewAPI } from '../../services/api'
import { formatDate } from '../../utils/helpers'
import LoadingSpinner from '../../components/common/LoadingSpinner'
import Pagination from '../../components/common/Pagination'
import toast from 'react-hot-toast'

const AdminReviewsPage = () => {
  const [reviews, setReviews] = useState([])
  const [loading, setLoading] = useState(true)
  const [statusFilter, setStatusFilter] = useState('')
  const [currentPage, setCurrentPage] = useState(1)
  const [totalPages, setTotalPages] = useState(1)
  const [totalReviews, setTotalReviews] = useState(0)

  const fetchReviews = useCallback(async () => {
    setLoading(true)
    try {
      const params = { page: currentPage, limit: 10 }
      if (statusFilter !== '') params.isApproved = statusFilter === 'approved'
      
      const res = await reviewAPI.getAll(params)
      const data = res
      setReviews(data.content || [])
      setTotalPages(data.totalPages || 1)
      setTotalReviews(data.totalElements || 0)
    } catch (error) {
      toast.error('Không thể tải danh sách đánh giá')
    } finally {
      setLoading(false)
    }
  }, [currentPage, statusFilter])

  useEffect(() => {
    fetchReviews()
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }, [fetchReviews])

  const handleApprove = async (id) => {
    try {
      await reviewAPI.approve(id)
      toast.success('Đã duyệt đánh giá')
      fetchReviews()
    } catch (error) {
      toast.error('Không thể duyệt đánh giá')
    }
  }

  const handleDelete = async (id) => {
    if (!window.confirm('Bạn có chắc chắn muốn xóa đánh giá này?')) return
    try {
      await reviewAPI.delete(id)
      toast.success('Đã xóa đánh giá')
      fetchReviews()
    } catch (error) {
      toast.error('Không thể xóa đánh giá')
    }
  }

  return (
    <div className="max-w-6xl mx-auto space-y-10 pb-10">
      {/* Header Section */}
      <div className="flex flex-col md:flex-row md:items-center justify-between gap-6 pb-6 border-b border-slate-100">
        <div>
          <div className="flex items-center gap-2.5 mb-2">
            <span className="w-8 h-0.5 bg-primary-600 rounded-full"></span>
            <span className="text-[11px] font-semibold text-primary-600 capitalize tracking-tight">Cộng đồng & Đánh giá</span>
          </div>
          <h1 className="text-2xl font-semibold text-slate-800">Quản lý đánh giá</h1>
          <div className="mt-2 text-xs font-medium text-slate-400 flex items-center gap-2">
            <MessageSquare className="w-3.5 h-3.5" />
            Đang hiển thị {totalReviews} nhận xét từ khách hàng
          </div>
        </div>

        <div className="flex bg-slate-100/50 p-1 rounded-xl border border-slate-100">
           <button 
             onClick={() => {setStatusFilter(''); setCurrentPage(1)}}
             className={`px-4 py-2 rounded-lg text-xs font-medium transition-all ${statusFilter === '' ? 'bg-white text-slate-900 shadow-sm' : 'text-slate-500 hover:text-slate-700'}`}
           >
              Tất cả
           </button>
           <button 
             onClick={() => {setStatusFilter('pending'); setCurrentPage(1)}}
             className={`px-4 py-2 rounded-lg text-xs font-medium transition-all ${statusFilter === 'pending' ? 'bg-amber-500 text-white shadow-sm' : 'text-slate-500 hover:text-slate-700'}`}
           >
              Chờ duyệt
           </button>
           <button 
             onClick={() => {setStatusFilter('approved'); setCurrentPage(1)}}
             className={`px-4 py-2 rounded-lg text-xs font-medium transition-all ${statusFilter === 'approved' ? 'bg-emerald-600 text-white shadow-sm' : 'text-slate-500 hover:text-slate-700'}`}
           >
              Đã duyệt
           </button>
        </div>
      </div>

      {loading ? (
        <div className="py-24"><LoadingSpinner /></div>
      ) : reviews.length === 0 ? (
        <div className="py-24 text-center flex flex-col items-center justify-center bg-white rounded-xl border border-slate-100 shadow-sm">
          <div className="w-16 h-16 bg-slate-50 rounded-full flex items-center justify-center mb-5 text-slate-200">
             <Star className="w-8 h-8" />
          </div>
          <h3 className="text-lg font-semibold text-slate-800">Chưa có đánh giá nào</h3>
          <p className="text-xs text-slate-400 font-medium mt-1">Các nhận xét từ khách hàng sẽ xuất hiện tại đây</p>
        </div>
      ) : (
          <div className="grid grid-cols-1 gap-4">
            {reviews.map((review) => (
              <div 
                key={review.id || review._id} 
                className="bg-white rounded-lg border border-slate-200 p-4 shadow-sm hover:border-primary-200 transition-all duration-200 relative flex flex-col md:flex-row gap-6 overflow-hidden"
              >
                 {/* Subtle Status Indicator */}
                 <div className={`absolute top-0 left-0 bottom-0 w-1 ${review.isApproved ? 'bg-emerald-500' : 'bg-amber-400'}`} />

                 {/* Left Section: User & Product */}
                 <div className="md:w-64 space-y-4 shrink-0">
                    <div className="flex items-center gap-3">
                       <div className="w-10 h-10 rounded-full bg-slate-100 flex items-center justify-center text-slate-500 border border-slate-200 overflow-hidden shadow-inner shrink-0 leading-none">
                          {review.user?.avatar ? <img src={review.user.avatar} className="w-full h-full object-cover" /> : <User className="w-5 h-5" />}
                       </div>
                       <div className="min-w-0">
                          <h4 className="text-[13px] font-bold text-slate-900 truncate">
                             {review.userName || "Khách hàng ẩn danh"}
                          </h4>
                          <p className="text-[11px] font-medium text-slate-500 flex items-center gap-1.5 mt-0.5">
                             <Clock className="w-3 h-3" />
                             {formatDate(review.createdAt)}
                          </p>
                       </div>
                    </div>

                    <div className="p-2.5 bg-slate-50 rounded-md border border-slate-100 group-hover:bg-white transition-all flex items-center gap-2">
                       <ShoppingBag className="w-3.5 h-3.5 text-primary-600 shrink-0" />
                       <span className="text-[11px] font-semibold text-slate-700 truncate">
                          {review.productName || "Sản phẩm không xác định"}
                       </span>
                    </div>
                 </div>

                 {/* Middle Section: Rating & Content */}
                 <div className="flex-1 space-y-3 pt-0.5">
                    <div className="flex items-center gap-0.5">
                       {[1, 2, 3, 4, 5].map((s) => (
                          <Star 
                            key={s} 
                            className={`w-3.5 h-3.5 ${s <= review.rating ? 'text-amber-400 fill-amber-400' : 'text-slate-100'}`} 
                          />
                       ))}
                       {review.isApproved && (
                          <span className="ml-2 px-1.5 py-0.5 bg-emerald-50 text-emerald-600 text-[10px] font-bold uppercase rounded border border-emerald-100">
                             Đã duyệt
                          </span>
                       )}
                    </div>
                    
                    <p className="text-[13px] font-normal text-slate-600 leading-normal">
                       "{review.comment || "Không có nhận xét chi tiết"}"
                    </p>

                    {review.images && review.images.length > 0 && (
                       <div className="flex flex-wrap gap-2 pt-1">
                          {review.images.map((img, i) => (
                             <img key={i} src={img} alt="" className="w-12 h-16 object-cover rounded border border-slate-200 shadow-sm transition-transform cursor-pointer hover:scale-105" />
                          ))}
                       </div>
                    )}
                 </div>

                 {/* Right Section: Actions */}
                 <div className="md:w-36 flex md:flex-col justify-center gap-2 shrink-0">
                    {!review.isApproved && (
                       <button 
                          onClick={() => handleApprove(review.id || review._id)}
                          className="flex-1 px-4 py-2 bg-emerald-600 text-white rounded-md text-[11px] font-bold hover:bg-emerald-700 transition-all active:scale-95 flex items-center justify-center gap-1.5"
                       >
                          <CheckCircle2 className="w-3.5 h-3.5" />
                          Duyệt
                       </button>
                    )}
                    <button 
                       onClick={() => handleDelete(review.id || review._id)}
                       className={`flex-1 px-4 py-2 bg-white text-slate-400 border border-slate-200 rounded-md text-[11px] font-bold hover:bg-red-50 hover:text-red-500 hover:border-red-100 transition-all active:scale-95 flex items-center justify-center gap-1.5`}
                    >
                       <Trash2 className="w-3.5 h-3.5" />
                       Xóa bỏ
                    </button>
                 </div>
              </div>
            ))}
          </div>
      )}

      {/* Pagination */}
      {!loading && totalPages > 1 && (
        <div className="flex items-center justify-between pt-6">
           <p className="text-xs font-medium text-slate-400 capitalize">
             Trang {currentPage} / {totalPages}
           </p>
           <Pagination currentPage={currentPage} totalPages={totalPages} onPageChange={setCurrentPage} />
        </div>
      )}
    </div>
  )
}

export default AdminReviewsPage
