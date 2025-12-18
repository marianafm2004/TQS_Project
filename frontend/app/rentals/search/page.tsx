"use client"

import { useState, useEffect, useCallback, useMemo } from "react"
import Image from "next/image"
import { Heart, MapPin, Euro, SearchIcon, Loader2, Filter, SlidersHorizontal, X } from "lucide-react" 
import { useRouter, useSearchParams } from "next/navigation"
import RenterBottomNavbar from "@/components/renter-bottom-navbar"
import Navbar from "@/components/navbar"
import ProfileView from "@/components/profile-view"
import WishlistView from "@/components/wishlist-view"
import RentalHistory from "@/components/rental-history"
import ItemPaymentModal from "@/components/item-payment-modal"
import { toast } from "sonner"

// --- INTERFACES ---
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
  availability: "available" | "partially_available" | "unavailable"
  isFavorite?: boolean // Adicionado para controlo visual
}

interface SearchResponse {
  items: any[]
  totalCount: number
  activeFilters: any
}

interface UserProfile {
  name: string
  email: string
  avatar?: string
}

const API_BASE_URL = `${process.env.NEXT_PUBLIC_API_URL}/api`

export default function SearchPage() {
  const router = useRouter()
  const searchParams = useSearchParams()

  // --- ESTADOS DE DADOS ---
  const [items, setItems] = useState<RentalItem[]>([])
  const [categories, setCategories] = useState<CategoryDto[]>([])
  const [currentUser, setCurrentUser] = useState<UserProfile | undefined>(undefined)

  // --- ESTADOS DE PESQUISA ---
  const [searchTerm, setSearchTerm] = useState("")
  const [selectedCategoryId, setSelectedCategoryId] = useState<number | null>(null)
  
  // --- ORDENAÇÃO E FILTRO ---
  const [sortBy, setSortBy] = useState("relevance") 
  const [showAvailableOnly, setShowAvailableOnly] = useState(false)

  // --- UI & NAV ---
  const [isLoading, setIsLoading] = useState(true)
  const [favorites, setFavorites] = useState<string[]>([])
  
  // Sincronização de Views (Modais)
  const viewParam = searchParams.get("view") as "search" | "profile" | "wishlist" | "reviews" | null
  const [activeView, setActiveView] = useState<"search" | "profile" | "wishlist" | "reviews" | "history">(
    viewParam || "search"
  )
  const [selectedItemForPayment, setSelectedItemForPayment] = useState<RentalItem | null>(null)

  // --- HELPER: IMAGENS ---
  const getImageUrl = (imagePath: any) => {
    if (!imagePath) return "/placeholder.svg"
    if (typeof imagePath === 'object' && imagePath.url) return imagePath.url
    if (typeof imagePath === 'string') {
        if (imagePath.startsWith("http")) return imagePath
        return imagePath 
    }
    return "/placeholder.svg" 
  }

  // --- 1. SYNC URL VIEW ---
  useEffect(() => {
    const view = searchParams.get("view")
    if (view) setActiveView(view as any)
    else setActiveView("search")
  }, [searchParams])

  // --- 2. FETCH DATA (USER & CATEGORIES) ---
  useEffect(() => {
    const initData = async () => {
      try {
        // Fetch User
        const userId = localStorage.getItem("userId")
        if (userId) {
          const userRes = await fetch(`${API_BASE_URL}/users/me`, { headers: { 'X-User-Id': userId } })
          if (userRes.ok) {
            const userData = await userRes.json()
            setCurrentUser({
              name: userData.fullName,
              email: userData.email,
              avatar: getImageUrl(userData.photo)
            })
            // Fetch Wishlist
            const wishRes = await fetch(`${API_BASE_URL}/wishlist/${userId}`, { headers: { 'X-User-Id': userId } })
            if (wishRes.ok) {
                const wishData = await wishRes.json()
                setFavorites(wishData.itemIds || wishData)
            }
          }
        }

        // Fetch Categories
        const catRes = await fetch(`${API_BASE_URL}/categories`)
        if (catRes.ok) {
          setCategories(await catRes.json())
        }
      } catch (error) {
        console.error("Erro ao inicializar dados:", error)
      }
    }
    initData()
  }, [])

  // --- 3. FETCH ITEMS (PESQUISA) ---
  const searchItems = useCallback(async () => {
    setIsLoading(true)
    try {
      const params = new URLSearchParams()
      if (searchTerm.trim()) params.append("searchTerm", searchTerm)
      if (selectedCategoryId !== null) params.append("categoryId", selectedCategoryId.toString())

      const res = await fetch(`${API_BASE_URL}/search/items?${params.toString()}`)
      if (!res.ok) throw new Error("Falha na pesquisa")

      const data: SearchResponse = await res.json()

      const mappedItems: RentalItem[] = data.items.map((dto: any) => ({
        id: dto.id.toString(),
        name: dto.name,
        category: dto.categoryName || dto.category || "General",
        price: dto.price || dto.pricePerDay || 0,
        image: getImageUrl(dto.mainImage || dto.mainImageUrl),
        location: dto.location || "Location not specified",
        owner: dto.ownerName || "Unknown Owner",
        rating: dto.averageRating || dto.avgRating || 0,
        reviews: dto.reviewCount || dto.ratingCount || 0,
        availability: dto.isAvailable ? "available" : "unavailable",
      }))

      setItems(mappedItems)
    } catch (error) {
      console.error("Erro na pesquisa:", error)
      // toast.error("Não foi possível carregar os itens.") // Opcional para não spammar
    } finally {
      setIsLoading(false)
    }
  }, [searchTerm, selectedCategoryId])

  useEffect(() => {
    const timeoutId = setTimeout(() => searchItems(), 500)
    return () => clearTimeout(timeoutId)
  }, [searchItems])

  // --- 4. PROCESSAMENTO LOCAL (SORT & FILTER) ---
  const processedItems = useMemo(() => {
    let result = [...items]

    if (showAvailableOnly) {
      result = result.filter(item => item.availability === "available")
    }

    switch (sortBy) {
      case "price_asc": result.sort((a, b) => a.price - b.price); break
      case "price_desc": result.sort((a, b) => b.price - a.price); break
      case "rating": result.sort((a, b) => b.rating - a.rating); break
      default: break
    }
    return result
  }, [items, sortBy, showAvailableOnly])

  // --- HANDLERS ---
  const toggleFavorite = async (id: string) => {
    const userId = localStorage.getItem('userId');
    if (!userId) {
        toast.error("Please login to manage your wishlist.");
        return;
    }
    const isCurrentlyFavorite = favorites.includes(id);
    const method = isCurrentlyFavorite ? 'DELETE' : 'POST';
    
    // Otimista
    setFavorites(prev => isCurrentlyFavorite ? prev.filter(fid => fid !== id) : [...prev, id]);

    try {
        const res = await fetch(`${API_BASE_URL}/wishlist/${userId}/${id}`, {
            method: method,
            headers: { 'X-User-Id': userId }
        });
        if (!res.ok) throw new Error("Failed");
    } catch (error) {
        // Reverter
        setFavorites(prev => isCurrentlyFavorite ? [...prev, id] : prev.filter(fid => fid !== id));
        toast.error("Network error managing wishlist.");
    }
  }

  const handleNavigate = (section: string) => {
    switch (section) {
        case "home": 
            router.push("/rentals")
            break;
        case "search": 
            router.push("/rentals/search"); // Limpa view params
            break;
        case "profile": 
            router.push("/rentals/search?view=profile") 
            break;
        case "wishlist": 
            router.push("/rentals/search?view=wishlist") 
            break; 
        case "reviews": 
            router.push("/rentals/search?view=reviews") 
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

  // Fechar Modal (mantém na página de search)
  const closeOverlay = () => router.push("/rentals/search")

  // Itens da Wishlist (mapeados a partir de todos os itens carregados ou fetch específico se necessário,
  // aqui usamos os items carregados para simplificar a visualização rápida se estiverem na lista)
  // Nota: Idealmente a WishlistView faz o seu próprio fetch, mas passamos items para preview.
  const wishlistItems = items.filter((item) => favorites.includes(item.id))


  return (
    <>
      <Navbar onNavigate={handleNavigate} currentUser={currentUser} />

      {/* --- MODAIS CENTRAIS (Mesma estrutura de rentals/page.tsx) --- */}

      {activeView === "profile" && (
        <div className="fixed inset-0 z-[60] flex items-center justify-center p-4">
           <div className="absolute inset-0 bg-black/60 backdrop-blur-sm" onClick={closeOverlay} />
           <div className="relative z-[70] w-full max-w-lg bg-white dark:bg-slate-900 text-foreground shadow-2xl rounded-xl overflow-hidden max-h-[90vh] flex flex-col min-h-[200px]">
               <div className="absolute top-2 right-2 z-50">
                  <button onClick={closeOverlay} className="p-2 bg-black/10 hover:bg-black/20 rounded-full transition-colors">
                    <X size={20} />
                  </button>
               </div>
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
                   {/* Passamos items vazios ou filtrados, mas o componente deve lidar com IDs */}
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

      {/* Payment Modal (via URL ?item=...) */}
      {selectedItemForPayment && (
        <ItemPaymentModal item={selectedItemForPayment} onClose={() => setSelectedItemForPayment(null)} />
      )}


      {/* --- MAIN CONTENT --- */}
      <main className="min-h-screen bg-gradient-to-br from-background via-secondary to-accent/20 pb-24 pt-20">
        
        {/* Header Search */}
        <div className="bg-secondary/50 p-6 border-b border-border">
          <div className="container mx-auto">
            <h1 className="text-3xl font-bold text-foreground mb-4">Search Items</h1>
            <div className="relative">
              <SearchIcon className="absolute left-3 top-1/2 transform -translate-y-1/2 text-muted-foreground w-5 h-5" />
              <input
                type="text"
                placeholder="Search for items..."
                value={searchTerm}
                onChange={(e) => setSearchTerm(e.target.value)}
                className="w-full pl-10 pr-4 py-3 rounded-lg bg-background border border-border text-foreground placeholder:text-muted-foreground focus:outline-none focus:ring-2 focus:ring-primary"
              />
            </div>
          </div>
        </div>

        <div className="container mx-auto px-4 py-6">
          {/* Category Filters */}
          <div className="mb-8">
            <h3 className="text-foreground font-semibold mb-3">Categories</h3>
            <div className="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-6 gap-3">
              <button
                  onClick={() => setSelectedCategoryId(null)}
                  className={`p-4 rounded-lg text-center font-medium transition-all ${
                    selectedCategoryId === null
                      ? "bg-primary text-primary-foreground shadow-lg"
                      : "bg-card border border-border text-foreground hover:border-primary"
                  }`}
                >
                  All
              </button>
              {categories.map((cat) => (
                <button
                  key={cat.id}
                  onClick={() => setSelectedCategoryId(selectedCategoryId === cat.id ? null : cat.id)}
                  className={`p-4 rounded-lg text-center font-medium transition-all ${
                    selectedCategoryId === cat.id
                      ? "bg-primary text-primary-foreground shadow-lg"
                      : "bg-card border border-border text-foreground hover:border-primary"
                  }`}
                >
                  {cat.name}
                </button>
              ))}
            </div>
          </div>

          {/* Filters Bar */}
          <div className="flex flex-col md:flex-row justify-between items-center mb-6 bg-card border border-border p-4 rounded-lg gap-4">
            <div className="text-foreground font-semibold">
              {isLoading ? "Searching..." : `${processedItems.length} items found`}
            </div>

            <div className="flex flex-col sm:flex-row gap-4 w-full md:w-auto">
                <label className="flex items-center gap-2 cursor-pointer select-none px-3 py-2 rounded hover:bg-muted transition-colors">
                    <input 
                        type="checkbox" 
                        checked={showAvailableOnly}
                        onChange={(e) => setShowAvailableOnly(e.target.checked)}
                        className="w-4 h-4 text-primary rounded border-gray-300 focus:ring-primary"
                    />
                    <span className="text-sm font-medium">Available only</span>
                </label>

                <div className="relative">
                    <SlidersHorizontal className="absolute left-3 top-1/2 transform -translate-y-1/2 text-muted-foreground w-4 h-4" />
                    <select
                        value={sortBy}
                        onChange={(e) => setSortBy(e.target.value)}
                        className="pl-9 pr-8 py-2 w-full md:w-48 rounded-md border border-border bg-background text-sm focus:outline-none focus:ring-2 focus:ring-primary appearance-none cursor-pointer"
                    >
                        <option value="relevance">Relevance</option>
                        <option value="price_asc">Price: Low to High</option>
                        <option value="price_desc">Price: High to Low</option>
                        <option value="rating">Top Rated</option>
                    </select>
                </div>
            </div>
          </div>

          {/* Results Grid */}
          <div>
            {isLoading && items.length === 0 ? (
                <div className="flex justify-center items-center py-20">
                    <Loader2 className="h-10 w-10 animate-spin text-primary" />
                </div>
            ) : (
                <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
                {processedItems.map((item) => (
                    <div
                    key={item.id}
                    onClick={() => router.push(`/rentals/item/${item.id}`)}
                    className="bg-card border border-border rounded-lg overflow-hidden hover:shadow-lg transition-shadow cursor-pointer"
                    >
                    <div className="relative h-48 bg-muted overflow-hidden group">
                        <Image
                        src={item.image}
                        alt={item.name}
                        fill
                        className="object-cover group-hover:scale-105 transition-transform"
                        />
                        <button
                        onClick={(e) => {
                            e.stopPropagation()
                            toggleFavorite(item.id)
                        }}
                        className="absolute top-3 right-3 p-2 rounded-full bg-white/90 hover:bg-white transition-colors"
                        aria-label="Add to favorites"
                        >
                        <Heart
                            size={20}
                            className={`transition-colors ${
                            favorites.includes(item.id) ? "fill-primary text-primary" : "text-muted-foreground"
                            }`}
                        />
                        </button>
                        {item.availability !== 'available' && (
                            <div className="absolute bottom-2 right-2 bg-black/60 text-white text-xs px-2 py-1 rounded">
                                {item.availability === 'unavailable' ? 'Booked' : 'Partially Booked'}
                            </div>
                        )}
                    </div>

                    <div className="p-4">
                        <h3 className="font-bold text-foreground mb-1 line-clamp-2">{item.name}</h3>
                        <p className="text-xs text-muted-foreground mb-3">{item.category}</p>

                        <div className="flex items-center gap-1 mb-3">
                        <div className="flex">
                            {[...Array(5)].map((_, i) => (
                            <span key={i} className={i < Math.floor(item.rating) ? "text-accent" : "text-muted"}>
                                ★
                            </span>
                            ))}
                        </div>
                        <span className="text-xs text-muted-foreground">
                            {item.rating.toFixed(1)} ({item.reviews})
                        </span>
                        </div>

                        <div className="flex items-center gap-1 mb-3 text-sm text-muted-foreground">
                        <MapPin size={16} />
                        {item.location}
                        </div>

                        <div className="flex items-center justify-between border-t border-border pt-3">
                        <span className="text-sm font-medium text-foreground">{item.owner}</span>
                        <div className="flex items-center gap-1 text-primary font-bold">
                            <Euro size={16} />
                            {item.price.toFixed(2)}/day
                        </div>
                        </div>
                    </div>
                    </div>
                ))}
                </div>
            )}

            {!isLoading && processedItems.length === 0 && (
              <div className="text-center py-12">
                <p className="text-muted-foreground text-lg">
                    No items found matching your criteria.
                </p>
              </div>
            )}
          </div>
        </div>
      </main>

      <RenterBottomNavbar
        onNavigate={handleNavigate}
        currentSection={activeView === 'search' ? 'search' : 'home'}
      />
    </>
  )
}