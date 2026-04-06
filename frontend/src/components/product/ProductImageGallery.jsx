import React, { useState } from 'react'
import { ChevronLeft, ChevronRight, ZoomIn, ImageOff } from 'lucide-react'
import { getImageUrl, PLACEHOLDER_PRODUCT, PLACEHOLDER_THUMB } from '../../utils/helpers'

const ProductImageGallery = ({ images = [] }) => {
  const [selectedIndex, setSelectedIndex] = useState(0)
  const [isZoomed, setIsZoomed] = useState(false)
  const [zoomPos, setZoomPos] = useState({ x: 0, y: 0 })
  const [failedIndexes, setFailedIndexes] = useState(new Set())

  const resolvedImages = images.length > 0
    ? images.map(getImageUrl).filter(Boolean)
    : []

  const hasImages = resolvedImages.length > 0

  const handlePrev = () => {
    setSelectedIndex((prev) => (prev === 0 ? resolvedImages.length - 1 : prev - 1))
  }

  const handleNext = () => {
    setSelectedIndex((prev) => (prev === resolvedImages.length - 1 ? 0 : prev + 1))
  }

  const handleMouseMove = (e) => {
    const rect = e.currentTarget.getBoundingClientRect()
    const x = ((e.clientX - rect.left) / rect.width) * 100
    const y = ((e.clientY - rect.top) / rect.height) * 100
    setZoomPos({ x, y })
  }

  const handleImageError = (e, index) => {
    setFailedIndexes(prev => new Set(prev).add(index))
    e.target.src = PLACEHOLDER_PRODUCT
    e.target.onerror = null // prevent infinite loop
  }

  const handleThumbError = (e) => {
    e.target.src = PLACEHOLDER_THUMB
    e.target.onerror = null
  }

  const selectedImage = hasImages
    ? (failedIndexes.has(selectedIndex) ? PLACEHOLDER_PRODUCT : resolvedImages[selectedIndex])
    : PLACEHOLDER_PRODUCT

  return (
    <div className="flex flex-col gap-3">
      {/* Main image */}
      <div
        className="relative overflow-hidden rounded-xl bg-slate-50 aspect-[3/4] cursor-zoom-in border border-slate-100"
        onMouseEnter={() => hasImages && setIsZoomed(true)}
        onMouseLeave={() => setIsZoomed(false)}
        onMouseMove={handleMouseMove}
      >
        {hasImages ? (
          <img
            key={selectedIndex}
            src={selectedImage}
            alt="Sản phẩm"
            className={`w-full h-full object-cover transition-transform duration-200 ${
              isZoomed ? 'scale-150' : 'scale-100'
            }`}
            style={isZoomed ? { transformOrigin: `${zoomPos.x}% ${zoomPos.y}%` } : {}}
            onError={(e) => handleImageError(e, selectedIndex)}
          />
        ) : (
          <div className="w-full h-full flex flex-col items-center justify-center gap-3 text-slate-300">
            <ImageOff className="w-16 h-16" />
            <span className="text-sm font-medium">Chưa có ảnh sản phẩm</span>
          </div>
        )}

        {hasImages && !isZoomed && (
          <div className="absolute top-3 right-3 bg-black/40 text-white rounded-full p-1.5">
            <ZoomIn className="w-4 h-4" />
          </div>
        )}

        {resolvedImages.length > 1 && (
          <>
            <button
              onClick={handlePrev}
              className="absolute left-2 top-1/2 -translate-y-1/2 bg-white/80 hover:bg-white rounded-full p-1.5 shadow transition-colors"
            >
              <ChevronLeft className="w-4 h-4" />
            </button>
            <button
              onClick={handleNext}
              className="absolute right-2 top-1/2 -translate-y-1/2 bg-white/80 hover:bg-white rounded-full p-1.5 shadow transition-colors"
            >
              <ChevronRight className="w-4 h-4" />
            </button>
          </>
        )}

        {resolvedImages.length > 1 && (
          <div className="absolute bottom-3 left-1/2 -translate-x-1/2 flex gap-1">
            {resolvedImages.map((_, idx) => (
              <button
                key={idx}
                onClick={() => setSelectedIndex(idx)}
                className={`w-2 h-2 rounded-full transition-colors ${
                  idx === selectedIndex ? 'bg-white' : 'bg-white/50'
                }`}
              />
            ))}
          </div>
        )}
      </div>

      {/* Thumbnails */}
      {resolvedImages.length > 1 && (
        <div className="flex gap-2 overflow-x-auto pb-1">
          {resolvedImages.map((img, idx) => (
            <button
              key={idx}
              onClick={() => setSelectedIndex(idx)}
              className={`flex-shrink-0 w-16 h-20 rounded-lg overflow-hidden border-2 transition-colors ${
                idx === selectedIndex
                  ? 'border-primary-600'
                  : 'border-gray-200 hover:border-gray-400'
              }`}
            >
              <img
                src={img}
                alt={`Ảnh ${idx + 1}`}
                className="w-full h-full object-cover"
                onError={handleThumbError}
              />
            </button>
          ))}
        </div>
      )}
    </div>
  )
}

export default ProductImageGallery
