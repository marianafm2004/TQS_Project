// scout-scouts/projScoutAndScouts/frontend/app/rentals/page.tsx

"use client"

import { useState, useEffect, useCallback } from "react"
import { Heart, MapPin, Euro, Loader2, X } from "lucide-react" // Adicionado X para fechar manual se necessário
import Navbar from "@/components/navbar"
import ProfileView from "@/components/profile-view"
import WishlistView from "@/components/wishlist-view"
import RentalHistory from "@/components/rental-history" 
import ItemPaymentModal from "@/components/item-payment-modal"
import RenterBottomNavbar from "@/components/renter-bottom-navbar"
import { useRouter, useSearchParams } from "next/navigation"
import { toast } from "sonner"

// --- INTERFACES (DTOs) ---

interface CategoryDto {
  id: number
  name: string
  slug: string
  iconName: string
}

interface RentalItem {
  id: string
  name: string
  category: string
  price: number
  image: string
  location: string
  owner: string
  rating: number
  reviews: number
  availability: "available" | "unavailable"
  isFavorite?: boolean
}

interface UserProfile {
  name: string
  email: string
  avatar?: string
}

const API_BASE_URL = `${process.env.NEXT_PUBLIC_API_URL}/api`

export default function RentalsPage() {
  const router = useRouter()
  const searchParams = useSearchParams()

  // --- ESTADOS ---
  const [rentalItems, setRentalItems] = useState<RentalItem[]>([])
  const [categories, setCategories] = useState<CategoryDto[]>([])
  const [currentUser, setCurrentUser] = useState<UserProfile | undefined>(undefined)
  
  // Filtros
  const [activeCategoryId, setActiveCategoryId] = useState<number | null>(null) // null = 'all'
  
  // --- NAV E MODAIS ---
  const viewParam = searchParams.get("view") as "rentals" | "profile" | "wishlist" | "reviews" | null
  
  const [activeView, setActiveView] = useState<"rentals" | "profile" | "wishlist" | "reviews" | "history">(
    viewParam || "rentals"
  )
  
  const [selectedItemForPayment, setSelectedItemForPayment] = useState<RentalItem | null>(null)
  
  // UI
  const [loading, setLoading] = useState(true)
  const [favorites, setFavorites] = useState<string[]>([])

  // --- SYNC COM URL ---
  useEffect(() => {
    const view = searchParams.get("view")
    if (view) {
      setActiveView(view as any)
    } else {
      setActiveView("rentals")
    }
  }, [searchParams])

  // --- HELPER: Imagens ---
  const getImageUrl = (imagePath: any) => {
    if (!imagePath) return "/placeholder.svg"
    if (typeof imagePath === 'object' && imagePath.url) return imagePath.url
    if (typeof imagePath === 'string') {
        if (imagePath.startsWith("http")) return imagePath
        return imagePath 
    }
    return "/placeholder.svg" 
  }

  // --- 1. FETCH UTILIZADOR ---
  useEffect(() => {
    const fetchUser = async () => {
      const userId = localStorage.getItem("userId")
      if (!userId) return

      try {
        const res = await fetch(`${API_BASE_URL}/users/me`, {
            headers: { 'X-User-Id': userId }
        })
        if (res.ok) {
            const data = await res.json()
            setCurrentUser({
                name: data.fullName,
                email: data.email,
                avatar: getImageUrl(data.photo)
            })
            fetchWishlist(userId); 
        }
      } catch (error) {
        console.error("Error fetching user", error)
      }
    }
    fetchUser()
  }, [])
  // --- 2. FETCH WISHLIST ---
  const fetchWishlist = useCallback(async (userId: string) => {
      try {
          const res = await fetch(`${API_BASE_URL}/wishlist/${userId}`, {
              headers: { 'X-User-Id': userId }
          });
          if (res.ok) {
              const data = await res.json();
              setFavorites(data.itemIds || data);
          }
      } catch (error) {
          console.error("Error fetching wishlist:", error);
      }
  }, []);

  // --- 3. FETCH CATEGORIAS ---
  useEffect(() => {
    const fetchCategories = async () => {
      try {
        const res = await fetch(`${API_BASE_URL}/categories`)
        if (res.ok) {
          const data = await res.json()
          setCategories(data)
        }
      } catch (error) {
        console.error("Error fetching categories", error)
      }
    }
    fetchCategories()
  }, [])

  // --- 4. FETCH ITEMS ---
  const fetchItems = useCallback(async () => {
    setLoading(true)
    try {
        let url = `${API_BASE_URL}/search/items`
        if (activeCategoryId !== null) {
            url += `?categoryId=${activeCategoryId}`
        }

        const res = await fetch(url)
        if (!res.ok) throw new Error("Failed to fetch items")

        const data = await res.json()
        const itemsList = data.items || data 

        const mappedItems: RentalItem[] = itemsList.map((dto: any) => ({
            id: dto.id.toString(),
            name: dto.name,
            category: dto.category || "General", 
            price: dto.pricePerDay || 0,         
            image: getImageUrl(dto.mainImageUrl),
            location: dto.location || "Location not specified",
            owner: dto.ownerName || "Unknown Owner",
            rating: dto.avgRating || 0,          
            reviews: dto.ratingCount || 0,       
            availability: dto.isAvailable ? "available" : "unavailable", 
            isFavorite: favorites.includes(dto.id.toString()) 
        }))

        setRentalItems(mappedItems)
    } catch (error) {
        console.error("Error loading items:", error)
        toast.error("Could not load rental items.")
    } finally {
        setLoading(false)
    }
  }, [activeCategoryId, favorites])

  useEffect(() => {
    fetchItems()
  }, [fetchItems])

  // Abrir pagamento via URL
  useEffect(() => {
    const itemId = searchParams.get("item")
    if (itemId && rentalItems.length > 0) {
      const item = rentalItems.find((i) => i.id === itemId)
      if (item) {
        setSelectedItemForPayment(item)
      }
    }
  }, [searchParams, rentalItems])

  // --- HANDLERS ---

  const toggleFavorite = async (id: string) => {
    const userId = localStorage.getItem('userId');
    if (!userId) {
        toast.error("Please login to manage your wishlist.");
        return;
    }

    const isCurrentlyFavorite = favorites.includes(id);
    const method = isCurrentlyFavorite ? 'DELETE' : 'POST';
    
    setFavorites(prev => isCurrentlyFavorite ? prev.filter(fid => fid !== id) : [...prev, id]);

    try {
        const res = await fetch(`${API_BASE_URL}/wishlist/${userId}/${id}`, {
            method: method,
            headers: { 'X-User-Id': userId }
        });

        if (!res.ok) {
            setFavorites(prev => isCurrentlyFavorite ? [...prev, id] : prev.filter(fid => fid !== id));
            toast.error(`Failed to ${method === 'POST' ? 'add' : 'remove'} item from wishlist.`);
        } else {
            toast.success(method === 'POST' ? "Added to wishlist!" : "Removed from wishlist.");
        }

    } catch (error) {
        console.error("Wishlist API error:", error);
        setFavorites(prev => isCurrentlyFavorite ? [...prev, id] : prev.filter(fid => fid !== id));
        toast.error("Network error managing wishlist.");
    }
  }

  // --- NAVEGAÇÃO ---
  const handleNavigate = (section: string) => {
    switch (section) {
        case "home": 
            router.push("/rentals")
            break;
        case "search":
            router.push("/rentals/search");
            break;
        case "profile": 
            router.push("/rentals?view=profile") 
            break;
        case "wishlist": 
            router.push("/rentals?view=wishlist") 
            break; 
        case "reviews": 
            router.push("/rentals?view=reviews") 
            break; 
        case "messages": 
            router.push("/rentals/messages"); 
            break;
        case "bookings": 
            router.push("/rentals/my-rentals"); 
            break;
        default: break;
    }
  }

  const closeOverlay = () => router.push("/rentals")

  const wishlistItems = rentalItems.filter((item) => favorites.includes(item.id))

  // --- RENDER ---

  if (loading && rentalItems.length === 0) {
    return (
      <>
        <Navbar onNavigate={handleNavigate} currentUser={currentUser} />
        <main className="min-h-screen bg-gradient-to-br from-background via-secondary to-accent/20 pt-20 pb-24 flex items-center justify-center">
            <div className="flex flex-col items-center gap-4">
                <Loader2 className="w-10 h-10 animate-spin text-primary" />
                <p className="text-muted-foreground">Loading scout equipment...</p>
            </div>
        </main>
      </>
    )
  }

  return (
    <>
      <Navbar onNavigate={handleNavigate} currentUser={currentUser} />

      {/* --- OVERLAYS (MODAIS CENTRAIS) CORRIGIDOS --- */}
      
      {activeView === "profile" && (
        <div className="fixed inset-0 z-[60] flex items-center justify-center p-4">
           {/* Backdrop (Fundo Escuro e Desfocado) */}
           <div className="absolute inset-0 bg-black/60 backdrop-blur-sm" onClick={closeOverlay} />
           
           {/* Modal Card (Conteúdo) - Cores explícitas e sombra forte */}
           <div className="relative z-[70] w-full max-w-lg bg-white dark:bg-slate-900 text-foreground shadow-2xl rounded-xl overflow-hidden max-h-[90vh] flex flex-col min-h-[200px]">
               {/* Cabeçalho Opcional para garantir que fecha */}
               <div className="absolute top-2 right-2 z-50">
                  <button onClick={closeOverlay} className="p-2 bg-black/10 hover:bg-black/20 rounded-full transition-colors">
                    <X size={20} />
                  </button>
               </div>
               
               {/* Área de Scroll para o conteúdo */}
               <div className="flex-1 overflow-y-auto p-1">
                  <ProfileView onClose={closeOverlay} />
               </div>
           </div>
        </div>
      )}

      {activeView === "wishlist" && (
        <div className="fixed inset-0 z-[60] flex items-center justify-center p-4">
           <div className="absolute inset-0 bg-black/60 backdrop-blur-sm" onClick={closeOverlay} />
           
           <div className="relative z-[70] w-full max-w-2xl bg-white dark:bg-slate-900 text-foreground shadow-2xl rounded-xl overflow-hidden max-h-[90vh] flex flex-col min-h-[200px]">
               <div className="absolute top-2 right-2 z-50">
                  <button onClick={closeOverlay} className="p-2 bg-black/10 hover:bg-black/20 rounded-full transition-colors">
                    <X size={20} />
                  </button>
               </div>
               <div className="flex-1 overflow-y-auto p-1">
                  <WishlistView items={wishlistItems} onClose={closeOverlay} />
               </div>
           </div>
        </div>
      )}

      {activeView === "reviews" && (
        <div className="fixed inset-0 z-[60] flex items-center justify-center p-4">
           <div className="absolute inset-0 bg-black/60 backdrop-blur-sm" onClick={closeOverlay} />
           
           <div className="relative z-[70] w-full max-w-2xl bg-white dark:bg-slate-900 text-foreground shadow-2xl rounded-xl overflow-hidden max-h-[90vh] flex flex-col min-h-[200px]">
               <div className="absolute top-2 right-2 z-50">
                  <button onClick={closeOverlay} className="p-2 bg-black/10 hover:bg-black/20 rounded-full transition-colors">
                    <X size={20} />
                  </button>
               </div>
               <div className="flex-1 overflow-y-auto p-1">
                  <RentalHistory onClose={closeOverlay} />
               </div>
           </div>
        </div>
      )}

      {/* Payment Modal */}
      {selectedItemForPayment && (
        <ItemPaymentModal item={selectedItemForPayment} onClose={() => setSelectedItemForPayment(null)} />
      )}

      {/* --- MAIN CONTENT --- */}
      <main className="min-h-screen bg-gradient-to-br from-background via-secondary to-accent/20 pt-20 pb-24">
        <div className="container mx-auto px-4 py-8">
          
          <div className="mb-8">
            <h1 className="text-4xl font-bold text-foreground mb-2">Scout Equipment Rentals</h1>
            <p className="text-muted-foreground">Browse and rent quality scout equipment from verified owners</p>
          </div>

          {/* Category Bar */}
          <div className="mb-8 flex gap-2 overflow-x-auto pb-2 scrollbar-hide">
            <button
                onClick={() => setActiveCategoryId(null)}
                className={`px-4 py-2 rounded-lg font-medium whitespace-nowrap transition-all ${
                  activeCategoryId === null
                    ? "bg-primary text-primary-foreground shadow-lg"
                    : "bg-card border border-border text-foreground hover:border-primary"
                }`}
              >
                All Items
            </button>
            
            {categories.map((category) => (
              <button
                key={category.id}
                onClick={() => setActiveCategoryId(category.id)}
                className={`px-4 py-2 rounded-lg font-medium whitespace-nowrap transition-all ${
                  activeCategoryId === category.id
                    ? "bg-primary text-primary-foreground shadow-lg"
                    : "bg-card border border-border text-foreground hover:border-primary"
                }`}
              >
                {category.name}
              </button>
            ))}
          </div>

          {/* Items Grid */}
          {loading ? (
             <div className="flex justify-center py-20">
                <Loader2 className="w-8 h-8 animate-spin text-primary" />
             </div>
          ) : rentalItems.length === 0 ? (
             <div className="text-center py-12 bg-card rounded-lg border border-dashed">
                <p className="text-muted-foreground">No items found in this category.</p>
                <button 
                    onClick={() => setActiveCategoryId(null)} 
                    className="mt-2 text-primary hover:underline"
                >
                    View all items
                </button>
             </div>
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
                {rentalItems.map((item) => (
                <div
                    key={item.id}
                    onClick={() => router.push(`/rentals/item/${item.id}`)}
                    className="bg-card border border-border rounded-lg overflow-hidden hover:shadow-lg transition-all hover:scale-[1.01] cursor-pointer group"
                >
                    <div className="relative h-48 bg-muted overflow-hidden">
                    <img
                        src={item.image}
                        alt={item.name}
                        className="object-cover w-full h-full group-hover:scale-105 transition-transform duration-500"
                    />
                    <button
                        onClick={(e) => {
                        e.stopPropagation()
                        toggleFavorite(item.id)
                        }}
                        className="absolute top-3 right-3 p-2 rounded-full bg-white/90 hover:bg-white transition-colors shadow-sm"
                        aria-label="Add to favorites"
                    >
                        <Heart
                        size={20}
                        className={`transition-colors ${
                            favorites.includes(item.id) ? "fill-primary text-primary" : "text-muted-foreground"
                        }`}
                        />
                    </button>
                    {item.availability === 'unavailable' && (
                        <div className="absolute inset-0 bg-black/40 flex items-center justify-center backdrop-blur-[1px]">
                            <span className="bg-destructive text-destructive-foreground px-3 py-1 rounded font-bold shadow-lg transform -rotate-12 border-2 border-white/20">
                                Unavailable
                            </span>
                        </div>
                    )}
                    </div>

                    <div className="p-4">
                    <div className="flex justify-between items-start mb-1">
                        <h3 className="font-bold text-foreground line-clamp-1 text-lg">{item.name}</h3>
                    </div>
                    <p className="text-xs text-primary font-medium mb-3 bg-primary/10 inline-block px-2 py-0.5 rounded-full">
                        {item.category}
                    </p>

                    <div className="flex items-center gap-1 mb-3">
                        <div className="flex text-accent">
                        {[...Array(5)].map((_, i) => (
                            <span key={i} className={i < Math.floor(item.rating) ? "fill-current" : "text-muted"}>
                            ★
                            </span>
                        ))}
                        </div>
                        <span className="text-xs text-muted-foreground">
                        {item.rating > 0 ? item.rating.toFixed(1) : "New"} 
                        {item.reviews > 0 && ` (${item.reviews})`}
                        </span>
                    </div>

                    <div className="flex items-center gap-1 mb-3 text-sm text-muted-foreground">
                        <MapPin size={16} />
                        <span className="truncate">{item.location}</span>
                    </div>

                    <div className="flex items-center justify-between mb-4 border-t border-border pt-3">
                        <span className="text-sm font-medium text-foreground truncate max-w-[100px]">{item.owner}</span>
                        <div className="flex items-center gap-1 text-primary font-bold text-xl">
                        <Euro size={20} />
                        {item.price.toFixed(2)}
                        <span className="text-xs font-normal text-muted-foreground self-end mb-1">/day</span>
                        </div>
                    </div>

                    <button
                        onClick={(e) => {
                        e.stopPropagation()
                        if (item.availability === 'available') {
                            router.push(`/rentals/item/${item.id}`)
                        }
                        }}
                        disabled={item.availability === "unavailable"}
                        className="w-full py-2 px-4 rounded-lg bg-primary text-primary-foreground font-medium hover:opacity-90 transition-opacity disabled:opacity-50 disabled:cursor-not-allowed shadow-sm"
                    >
                        {item.availability === "unavailable" ? "Currently Unavailable" : "Rent Now"}
                    </button>
                    </div>
                </div>
                ))}
            </div>
          )}
        </div>
      </main>

      {/* Bottom Navbar */}
      <RenterBottomNavbar
        onNavigate={handleNavigate}
        currentSection={activeView === 'rentals' ? 'home' : activeView}
      />
    </>
  )
}