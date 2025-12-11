"use client"

import { X, Heart } from "lucide-react"
import Image from "next/image"
import { useRouter } from "next/navigation"

interface WishlistItem {
  id: string
  name: string
  price: number
  image: string
  owner: string
}

interface WishlistViewProps {
  items: WishlistItem[]
  onClose: () => void
}

export default function WishlistView({ items, onClose }: WishlistViewProps) {
  const router = useRouter()

  const handleItemClick = (itemId: string) => {
    // CORREÇÃO: Redirecionar diretamente para a página de detalhes do item
    router.push(`/rentals/item/${itemId}`) 
    onClose()
  }

  return (
    <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4">
      <div className="bg-white rounded-lg shadow-xl max-w-2xl w-full max-h-[90vh] overflow-y-auto">
        {/* Header */}
        <div className="bg-primary text-primary-foreground p-6 flex items-center justify-between sticky top-0">
          <h2 className="text-2xl font-bold flex items-center gap-2">
            <Heart size={24} />
            My Wishlist
          </h2>
          <button
            onClick={onClose}
            className="p-2 hover:bg-primary-foreground/20 rounded-lg transition-colors"
            aria-label="Close wishlist"
          >
            <X size={24} />
          </button>
        </div>

        {/* Content */}
        <div className="p-6">
          {items.length === 0 ? (
            <div className="text-center py-12">
              <Heart size={48} className="mx-auto text-muted-foreground mb-4 opacity-50" />
              <p className="text-muted-foreground font-medium">Your wishlist is empty</p>
              <p className="text-sm text-muted-foreground">Items you mark as favorites will appear here</p>
            </div>
          ) : (
            <div className="grid gap-4">
              {items.map((item) => (
                <div
                  key={item.id}
                  className="flex gap-4 p-4 border border-border rounded-lg hover:bg-accent/5 transition-colors cursor-pointer"
                  // O clique em toda a linha agora redireciona para a página de detalhes
                  onClick={() => handleItemClick(item.id)}
                >
                  <div className="w-24 h-24 rounded-lg overflow-hidden bg-muted flex-shrink-0">
                    <Image
                      src={item.image || "/placeholder.svg"}
                      alt={item.name}
                      width={96}
                      height={96}
                      className="w-full h-full object-cover"
                    />
                  </div>
                  <div className="flex-1 min-w-0">
                    <h3 className="font-semibold text-foreground line-clamp-2">{item.name}</h3>
                    <p className="text-sm text-muted-foreground mb-2">{item.owner}</p>
                    <button 
                        onClick={(e) => {
                            e.stopPropagation(); // Previne o clique duplo
                            handleItemClick(item.id);
                        }}
                        className="text-sm font-medium text-primary hover:underline"
                    >
                        View Item
                    </button>
                  </div>
                  <div className="text-right flex-shrink-0">
                    {/* Alterado para Euro */}
                    <p className="font-bold text-primary">€{item.price.toFixed(2)}/day</p> 
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  )
}