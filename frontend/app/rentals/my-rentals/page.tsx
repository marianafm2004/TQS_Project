"use client"

import { useState, useEffect, useCallback } from "react"
import { useRouter, usePathname, useSearchParams } from "next/navigation" 
import RenterBottomNavbar from "@/components/renter-bottom-navbar"
import Navbar from "@/components/navbar" 
import { Loader2, History, Package, Clock, Euro, Eye, Calendar, Star, Edit2, X } from "lucide-react" 
import RentalActionHandler from "@/components/rentals/RentalActionHandler"
import RentalDetailsModal from "@/components/rentals/RentalDetailsModal" 
import ProfileView from "@/components/profile-view"
import WishlistView from "@/components/wishlist-view"
import RentalHistory from "@/components/rental-history" // Modal de "My Reviews"
import Image from "next/image" 
import { toast } from "sonner"

// --- INTERFACES ---

interface ReviewSummary {
    id: number;
    rating: number;
    comment: string;
    createdAt: string;
    rentalId: number;
}

interface Rental {
  id: string
  itemName: string
  itemImageUrl?: string
  ownerName: string
  startDate: string
  endDate: string
  totalPrice: number
  status: string 
  ownerId: number 
  renterId: number 
  review: ReviewSummary | null;
}

interface UserProfile {
  id: number;
  name: string
  email: string
  avatar?: string
}

// Interface simplificada de Item para a Wishlist
interface WishlistItemDto {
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

const API_BASE_URL = `${process.env.NEXT_PUBLIC_API_URL}/api`

// *** DEFINIÇÃO DA RENTER BOOKINGS PAGE ***
export default function RenterBookingsPage() {
  const router = useRouter()
  const currentPath = usePathname() 
  const searchParams = useSearchParams() // Hook para ler URL

  // --- ESTADOS ---
  const [rentals, setRentals] = useState<Rental[]>([])
  const [isLoading, setIsLoading] = useState(true)
  const [currentUserId, setCurrentUserId] = useState<number | null>(null)
  const [currentUserProfile, setCurrentUserProfile] = useState<UserProfile | null>(null) 
  const [selectedRentalId, setSelectedRentalId] = useState<string | null>(null)
  const [activeTab, setActiveTab] = useState<'active' | 'history'>('active')

  // --- ESTADOS PARA MODAIS (URL Sync) ---
  const viewParam = searchParams.get("view") as "bookings" | "profile" | "wishlist" | "reviews" | null
  const [activeView, setActiveView] = useState<"bookings" | "profile" | "wishlist" | "reviews">(
    viewParam === "bookings" || !viewParam ? "bookings" : (viewParam as any)
  )

  // Estado para dados da Wishlist (carregado apenas se necessário)
  const [wishlistItems, setWishlistItems] = useState<WishlistItemDto[]>([])

  // --- EFEITOS DE URL ---
  useEffect(() => {
    const view = searchParams.get("view")
    if (view) setActiveView(view as any)
    else setActiveView("bookings")
  }, [searchParams])

  // --- FETCH DE USUÁRIO E DADOS ---
  useEffect(() => {
    const userIdStr = localStorage.getItem('userId')
    if (!userIdStr) {
      router.push('/login')
      return
    }
    const userId = Number(userIdStr)
    setCurrentUserId(userId)
    fetchRenterRentals(userIdStr)
    fetchUserProfile(userIdStr)
  }, [router])
  
  // --- FETCH WISHLIST DATA (Lazy Load) ---
  // Carrega os detalhes dos itens favoritos apenas quando a view da wishlist é aberta
  useEffect(() => {
    if (activeView === 'wishlist' && currentUserId) {
        const fetchWishlistData = async () => {
            try {
                // 1. Obter IDs da Wishlist
                const wishRes = await fetch(`${API_BASE_URL}/wishlist/${currentUserId}`, {
                    headers: { 'X-User-Id': String(currentUserId) }
                })
                if (!wishRes.ok) return;
                
                const wishData = await wishRes.json()
                const ids: string[] = wishData.itemIds || wishData

                // 2. Obter Detalhes dos Itens (Hack: Busca itens do search e filtra, 
                // idealmente existiria um endpoint /items/batch?ids=...)
                if (ids.length > 0) {
                     const itemsRes = await fetch(`${API_BASE_URL}/search/items`)
                     if (itemsRes.ok) {
                         const data = await itemsRes.json()
                         const allItems = data.items || data
                         const filtered = allItems.filter((i: any) => ids.includes(String(i.id)))
                         
                         const mapped: WishlistItemDto[] = filtered.map((dto: any) => ({
                            id: dto.id.toString(),
                            name: dto.name,
                            category: dto.categoryName || "General",
                            price: dto.pricePerDay || 0,
                            image: dto.mainImageUrl || "/placeholder.svg",
                            location: dto.location || "",
                            owner: dto.ownerName || "",
                            rating: dto.avgRating || 0,
                            reviews: dto.ratingCount || 0,
                            availability: dto.isAvailable ? "available" : "unavailable",
                            isFavorite: true
                         }))
                         setWishlistItems(mapped)
                     }
                } else {
                    setWishlistItems([])
                }
            } catch (error) {
                console.error("Error loading wishlist details:", error)
            }
        }
        fetchWishlistData()
    }
  }, [activeView, currentUserId])


  const fetchUserProfile = async (userId: string) => {
    try {
        const res = await fetch(`${API_BASE_URL}/users/me`, {
            headers: { 'X-User-Id': userId }
        })
        if (res.ok) {
            const data = await res.json()
            setCurrentUserProfile({
                id: data.id,
                name: data.fullName,
                email: data.email,
                avatar: data.photo
            })
        }
    } catch (error) {
        console.error("Error fetching user profile:", error)
    }
  }

  const fetchRenterRentals = async (userId: string) => {
    setIsLoading(true)
    try {
      const [rentalsRes, reviewsRes] = await Promise.all([
          fetch(`${API_BASE_URL}/rentals/renter`, { headers: { 'X-User-Id': userId } }),
          fetch(`${API_BASE_URL}/reviews/user/${userId}`, { headers: { 'X-User-Id': userId } }) 
      ]);
      
      if (!rentalsRes.ok) throw new Error("Failed to fetch rentals")
      
      const rentalsData: any[] = await rentalsRes.json()
      const reviewsData: ReviewSummary[] = reviewsRes.ok ? await reviewsRes.json() : [];
      
      const reviewsMap = new Map<string, ReviewSummary>();
      reviewsData.forEach(r => reviewsMap.set(String(r.rentalId), r));

      const mappedRentals: Rental[] = rentalsData.map((r: any) => ({
        id: String(r.id),
        itemName: r.itemName,
        itemImageUrl: r.itemImageUrl,
        ownerName: r.ownerName,
        startDate: r.startDate,
        endDate: r.endDate,
        totalPrice: r.totalPrice,
        status: r.status,
        ownerId: r.ownerId,
        renterId: r.renterId,
        review: reviewsMap.get(String(r.id)) || null 
      }));
      
      setRentals(mappedRentals)

    } catch (error) {
      console.error("Error fetching renter rentals:", error)
      setRentals([])
    } finally {
      setIsLoading(false)
    }
  }
  
  // --- NAVEGAÇÃO ---
  const handleNavigate = (section: string) => {
    switch (section) {
        case "home":
            router.push("/rentals");
            break;
        case "search":
            router.push("/rentals/search");
            break;
        case "messages":
            router.push("/rentals/messages");
            break;
        case "bookings":
            // Já estamos aqui, limpa params
            router.push("/rentals/my-rentals"); 
            break;
        case "profile":
            router.push("/rentals/my-rentals?view=profile"); 
            break;
        case "wishlist":
            router.push("/rentals/my-rentals?view=wishlist");
            break;
        case "reviews":
             // "My Reviews" Modal
            router.push("/rentals/my-rentals?view=reviews"); 
            break;
        default:
            break;
    }
  }

  const closeOverlay = () => router.push("/rentals/my-rentals")
  
  // Filtros
  const activeRentals = rentals.filter(r => 
    ['CONFIRMED', 'READY_FOR_PICKUP', 'ACTIVE', 'RETURNED'].includes(r.status)
  )
  
  const historyRentals = rentals.filter(r => 
    ['COMPLETED', 'CANCELLED', 'DISPUTED'].includes(r.status)
  )
  
  const rentalsToDisplay = activeTab === 'active' ? activeRentals : historyRentals;

  const handleRentalUpdate = () => {
    if (currentUserId) {
        fetchRenterRentals(String(currentUserId));
    }
  }

  const getStatusClasses = (status: string) => {
    switch (status) {
        case 'ACTIVE':
        case 'READY_FOR_PICKUP': return 'bg-green-100 text-green-800';
        case 'CONFIRMED': return 'bg-blue-100 text-blue-800';
        case 'RETURNED': return 'bg-yellow-100 text-yellow-800';
        case 'COMPLETED': return 'bg-primary/20 text-primary';
        case 'CANCELLED':
        case 'DISPUTED': return 'bg-red-100 text-red-800';
        default: return 'bg-gray-100 text-gray-800';
    }
  };


  if (isLoading && rentals.length === 0) {
    return (
      <div className="min-h-screen flex items-center justify-center">
        <Loader2 className="h-10 w-10 animate-spin text-primary" />
      </div>
    )
  }

  return (
    <>
        {/* --- MODAIS CENTRAIS --- */}
        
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


        <div className="min-h-screen bg-background pt-20 pb-24">
            
            {/* TOP NAVBAR */}
            <Navbar 
                onNavigate={handleNavigate} 
                currentUser={currentUserProfile ? {
                    name: currentUserProfile.name,
                    email: currentUserProfile.email,
                    avatar: currentUserProfile.avatar
                } : undefined}
            />

        <div className="container mx-auto px-4 py-8">
            <h1 className="text-3xl font-bold text-foreground mb-2">My Rentals</h1>
            <p className="text-muted-foreground mb-8">Track your active bookings and view past history.</p>

            {/* Tabs */}
            <div className="flex border-b border-border mb-6">
            <button
                onClick={() => setActiveTab('active')}
                className={`flex-1 py-3 font-medium transition-colors ${
                activeTab === 'active' 
                    ? 'text-primary border-b-2 border-primary' 
                    : 'text-muted-foreground hover:text-foreground'
                }`}
            >
                Active/Pending ({activeRentals.length})
            </button>
            <button
                onClick={() => setActiveTab('history')}
                className={`flex-1 py-3 font-medium transition-colors ${
                activeTab === 'history' 
                    ? 'text-primary border-b-2 border-primary' 
                    : 'text-muted-foreground hover:text-foreground'
                }`}
            >
                History ({historyRentals.length})
            </button>
            </div>

            {/* Content Area */}
            {rentalsToDisplay.length === 0 ? (
            <div className="text-center py-12 bg-muted/50 rounded-lg border border-border">
                <History size={48} className="mx-auto text-muted-foreground mb-4" />
                <p className="text-foreground font-medium">No {activeTab === 'active' ? 'active' : 'historical'} rentals found.</p>
            </div>
            ) : (
            <div className="space-y-6">
                {rentalsToDisplay.map((rental) => (
                <div key={rental.id} className="bg-card border border-border rounded-lg shadow-sm p-4 md:p-6 space-y-4">
                    
                    {/* Header / Status */}
                    <div className="flex justify-between items-start border-b border-border pb-3">
                        <div className="flex items-center gap-3">
                            <Package size={20} className="text-primary"/>
                            <div>
                                <h2 className="font-bold text-lg text-foreground">{rental.itemName}</h2>
                                <p className="text-sm text-muted-foreground">Owner: {rental.ownerName}</p>
                            </div>
                        </div>
                        <span className={`text-xs px-3 py-1 rounded-full uppercase font-bold ${getStatusClasses(rental.status)}`}>
                            {rental.status.replace(/_/g, ' ')}
                        </span>
                    </div>

                    {/* Dates & Price */}
                    <div className="grid grid-cols-2 text-sm text-muted-foreground">
                        <p className="flex items-center gap-2"><Calendar size={16}/> Start Date: <span className="font-medium text-foreground">{new Date(rental.startDate).toLocaleDateString()}</span></p>
                        <p className="flex items-center gap-2"><Clock size={16}/> End Date: <span className="font-medium text-foreground">{new Date(rental.endDate).toLocaleDateString()}</span></p>
                        <p className={`flex items-center gap-2 mt-2 col-span-2 text-lg font-bold ${rental.status === 'CANCELLED' ? 'text-muted-foreground line-through decoration-red-500/50' : 'text-primary'}`}>
                            <Euro size={18}/> Total: {rental.totalPrice.toFixed(2)}
                        </p>
                    </div>
                    
                    {/* REVIEW DISPLAY */}
                    {activeTab === 'history' && rental.review && (
                        <div className="mt-4 p-4 border-2 border-primary rounded-lg bg-primary/10 shadow-sm">
                            <div className="flex items-start justify-between">
                                <h4 className="font-bold text-primary flex items-center gap-2">
                                    <Star size={18} fill="currentColor" /> My Review
                                </h4>
                                <div className="flex gap-0.5">
                                    {[...Array(5)].map((_, i) => (
                                        <Star
                                            key={i}
                                            size={16}
                                            className={i < rental.review!.rating ? "fill-accent text-accent" : "text-muted"}
                                        />
                                    ))}
                                </div>
                            </div>
                            <p className="text-sm text-foreground/80 mt-2 whitespace-pre-wrap line-clamp-2">{rental.review.comment}</p>
                        </div>
                    )}
                    
                    {/* Action Handler */}
                    {currentUserId && (
                        <RentalActionHandler
                            rental={{
                                id: Number(rental.id),
                                itemName: rental.itemName,
                                status: rental.status,
                                ownerId: rental.ownerId,
                                renterId: rental.renterId,
                                startDate: new Date(rental.startDate),
                                endDate: new Date(rental.endDate),
                                totalPrice: rental.totalPrice,
                                renterName: "" 
                            }}
                            currentUserId={currentUserId}
                            onUpdate={handleRentalUpdate}
                            isOwnerView={false} 
                            hasReview={!!rental.review} 
                            onViewDetails={setSelectedRentalId} 
                        />
                    )}
                    
                </div>
                ))}
            </div>
            )}

        </div>
        
        {/* Modal de Detalhes (Interno da página de Bookings) */}
        {selectedRentalId && (
            <RentalDetailsModal 
                rentalId={selectedRentalId} 
                onClose={() => setSelectedRentalId(null)} 
            />
        )} 

        {/* Bottom Navbar */}
        <RenterBottomNavbar 
            onNavigate={handleNavigate} 
            currentSection={activeView === 'bookings' ? 'bookings' : 'bookings'} 
        />
        </div>
    </>
  )
}