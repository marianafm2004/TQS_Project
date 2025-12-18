"use client"

import { useState, useEffect, useCallback } from "react"
import { X, Calendar, Euro, Loader2, Star, Edit2, Trash2 } from "lucide-react"
import Image from "next/image"
// IMPORTAR O HANDLER é redundante aqui, pois reviews não têm handler de ação.
// Vou manter o RentalActionHandler (comentado) se for um erro de cópia.

interface MyReviewsProps {
  onClose: () => void
}

// Interface para as reviews
interface ReviewRecord {
    id: number;
    itemName: string; 
    itemId: number; 
    rating: number;
    comment: string;
    createdAt: string;
    // Adicione outros campos necessários aqui (e.g., itemImageUrl)
}

const API_BASE_URL = `${process.env.NEXT_PUBLIC_API_URL}/api`

export default function MyReviews({ onClose }: MyReviewsProps) {
  const [reviews, setReviews] = useState<ReviewRecord[]>([])
  const [loading, setLoading] = useState(true)
  const [currentUserId, setCurrentUserId] = useState<string | null>(null)

  // Carregar User ID
  useEffect(() => {
    const storedId = localStorage.getItem('userId')
    if (storedId) setCurrentUserId(storedId)
  }, [])

  // Função para buscar as REVIEWS (Endpoint: /reviews/user/{userId})
  const fetchReviews = useCallback(async () => {
    if (!currentUserId) return

    setLoading(true)
    try {
        const res = await fetch(`${API_BASE_URL}/reviews/user/${currentUserId}`, {
            headers: { 'X-User-Id': currentUserId }
        })
        
        if (res.ok) {
            const data: any[] = await res.json()
            
            const mappedReviews: ReviewRecord[] = data.map((r: any) => ({
                id: r.id,
                itemName: r.itemName || "Item Not Found",
                itemId: r.itemId || 0, // Garante que é um number
                rating: r.rating,
                comment: r.comment,
                createdAt: r.createdAt
            }))
            setReviews(mappedReviews)
        }
    } catch(e) { 
        console.error("Error fetching reviews:", e) 
    } finally { 
        setLoading(false) 
    }
  }, [currentUserId])

  // Fetch inicial
  useEffect(() => {
    if (currentUserId) {
        fetchReviews()
    }
  }, [fetchReviews, currentUserId])

  
  
  // (Função getImageUrl e outras foram removidas pois não são usadas no render atual)

  return (
    <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4">
      <div className="bg-card text-foreground rounded-lg shadow-xl max-w-3xl w-full max-h-[90vh] overflow-y-auto border border-border">
        {/* Header */}
        <div className="bg-primary text-primary-foreground p-6 flex items-center justify-between sticky top-0 z-10 shadow-sm">
          <h2 className="text-2xl font-bold flex items-center gap-2">
            <Star size={24} />
            My Reviews
          </h2>
          <button
            onClick={onClose}
            className="p-2 hover:bg-primary-foreground/20 rounded-lg transition-colors"
            aria-label="Close reviews view"
          >
            <X size={24} />
          </button>
        </div>

        {/* Content */}
        <div className="p-6">
          {loading ? (
            <div className="text-center py-12 text-muted-foreground">
              <Loader2 className="animate-spin w-8 h-8 mx-auto mb-2" />
              Loading reviews...
            </div>
          ) : reviews.length === 0 ? (
            <div className="text-center py-12">
              <Star size={48} className="mx-auto text-muted-foreground mb-4 opacity-50" />
              <p className="text-muted-foreground font-medium">You haven't left any reviews yet.</p>
            </div>
          ) : (
            <div className="grid gap-4">
              {reviews.map((review) => (
                <div
                  key={review.id}
                  className="border border-border rounded-lg overflow-hidden hover:shadow-md transition-shadow bg-card p-4"
                >
                  <div className="flex justify-between items-start border-b border-border pb-3 mb-3">
                    <h3 className="font-bold text-lg text-foreground truncate pr-2">
                        Review for: {review.itemName}
                    </h3>
                    <div className="text-sm text-muted-foreground">
                        {new Date(review.createdAt).toLocaleDateString()}
                    </div>
                  </div>

                  {/* Rating */}
                  <div className="flex items-center gap-2 mb-3">
                        <div className="flex text-accent">
                            {[...Array(5)].map((_, i) => (
                                <Star
                                    key={i}
                                    size={20}
                                    className={i < review.rating ? "fill-current text-yellow-500" : "text-muted"}
                                />
                            ))}
                        </div>
                        <span className="font-semibold text-foreground">{review.rating.toFixed(1)} / 5</span>
                    </div>
                  
                  {/* Comment */}
                  <p className="text-foreground/90 leading-relaxed mb-4 whitespace-pre-wrap">{review.comment}</p>

                  
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  )
}