"use client"

import { useState, useEffect } from "react"
import Image from "next/image"
import { BarChart3, Box, Calendar, Plus, Trash2, SearchIcon, Clock, History, Eye, CheckCircle, Loader2 } from "lucide-react"
import OwnerNavbar from "@/components/owner-navbar"
import AnalyticsDashboard from "@/components/analytics-dashboard"
import OwnerProfileView from "@/components/owner-profile-view"
import ItemCalendar from "@/components/item-calendar"
import AddItemModal from "@/components/add-item-modal"
import EditItemModal from "@/components/edit-item-modal"
import AvailabilityManager from '@/components/availability-manager'
import { useRouter, useSearchParams } from "next/navigation" // Adicionado useSearchParams
import RentalActionHandler from '@/components/rentals/RentalActionHandler';
import RentalDetailsModal from "@/components/rentals/RentalDetailsModal"

type DashboardView = "inventory" | "profile" | "analytics" | "rentals" 

interface OwnerItem {
  id: string
  name: string
  category: string
  pricePerDay: number
  status: "available" | "occupied"
  image: string
  currentRenter?: string
  rating: number
  reviews: number
  rentalsThisMonth: number
  revenue: number
  description?: string
  rentals?: any[]
  location?: string
  condition?: string
  imageUrls?: string[]
}

interface Rental {
  id: string; 
  renterName: string;
  renterEmail: string;
  startDate: Date;
  endDate: Date;
  totalPrice: number;
  status: string; 
  itemName?: string;
  ownerId?: number;
  renterId?: number;
  itemId: string; // Necessário para a correta contagem de ocupação
}

interface User {
  id: number
  fullName: string
  email: string
  role: string
}

export default function OwnerDashboard() {
  // O estado ativo será definido pelo useEffect que lê o URL
  const [activeView, setActiveView] = useState<DashboardView>("inventory")
  const [items, setItems] = useState<OwnerItem[]>([])
  
  // Modal States
  const [isAddModalOpen, setIsAddModalOpen] = useState(false)
  const [isEditModalOpen, setIsEditModalOpen] = useState(false)
  const [selectedItem, setSelectedItem] = useState<OwnerItem | null>(null)
  const [isCalendarOpen, setIsCalendarOpen] = useState(false)
  const [calendarItem, setCalendarItem] = useState<OwnerItem | null>(null)
  const [isProfileOpen, setIsProfileOpen] = useState(false)
  const [isAvailabilityModalOpen, setIsAvailabilityModalOpen] = useState(false)
  const [availabilityItem, setAvailabilityItem] = useState<OwnerItem | null>(null)
  const [availabilityPeriods, setAvailabilityPeriods] = useState<any[]>([])

  // NOVO: Estado para o Modal de Detalhes do Rental
  const [selectedRentalId, setSelectedRentalId] = useState<string | null>(null)

  // Data States
  const [searchTerm, setSearchTerm] = useState("")
  const [statusFilter, setStatusFilter] = useState<"all" | "available" | "occupied">("all")
  const [currentUser, setCurrentUser] = useState<User | null>(null)
  const [isLoading, setIsLoading] = useState(true)
  
  // Rentals State
  const [allRentals, setAllRentals] = useState<Rental[]>([]) 

  const router = useRouter()
  const searchParams = useSearchParams() // NOVO: Hook para ler o URL

  useEffect(() => {
    const userId = localStorage.getItem('userId')
    const userName = localStorage.getItem('userName')
    const userEmail = localStorage.getItem('userEmail')
    const userRole = localStorage.getItem('userRole')

    if (userId) {
        setCurrentUser({
          id: Number(userId),
          fullName: userName || '',
          email: userEmail || '',
          role: userRole || 'OWNER'
        })
        
        fetchUserItems(userId)
        fetchAllRentals(userId)
    }

    // LÓGICA CRÍTICA: LER O PARÂMETRO 'view' DO URL
    const viewParam = searchParams.get('view')
    if (viewParam && ['inventory', 'rentals', 'analytics'].includes(viewParam)) {
        setActiveView(viewParam as DashboardView);
    } else {
        setActiveView("inventory"); // Padrão
    }

  }, [router, searchParams]) // Adicionado searchParams como dependência para re-renderizar na mudança de URL

  const fetchAllRentals = async (userId: string) => {
    try {
        const res = await fetch(`http://localhost:8080/api/rentals/owner`, {
            headers: { 'X-User-Id': userId }
        });
        if (res.ok) {
            const data = await res.json();
            const mapped = data.map((r: any) => ({
                id: String(r.id),
                itemName: r.itemName,
                renterName: r.renterName || `User ${r.renterId}`,
                renterEmail: "", 
                status: r.status,
                startDate: new Date(r.startDate),
                endDate: new Date(r.endDate),
                totalPrice: r.totalPrice,
                ownerId: r.ownerId,
                renterId: r.renterId,
                itemId: String(r.itemId || r.item?.id || '0') // Capturar Item ID com fallback para '0'
            }));
            setAllRentals(mapped);
        }
    } catch(e) { console.error("Error fetching rentals", e) }
  }

  // 1. Alugueres que requerem ação (Baseado apenas no status)
  const rentalsForAction = allRentals.filter(r => 
      // Manter os status originais para a lista de gestão
      ['CONFIRMED', 'READY_FOR_PICKUP', 'ACTIVE', 'RETURNED'].includes(r.status)
  );
  
  // --- LÓGICA DE OCUPAÇÃO TEMPORAL CORRIGIDA ---

  // 2. Definir "Hoje" normalizado para comparação
  const today = new Date();
  today.setHours(0, 0, 0, 0);

  // 3. Filtrar Alugueres que estão ATIVOS E que ocorrem HOJE
  const occupiedRentalsToday = allRentals.filter(r => {
      // O status deve ser 'ativo' (confirmado, pronto ou em uso)
      const isActiveStatus = ['CONFIRMED', 'READY_FOR_PICKUP', 'ACTIVE'].includes(r.status);
      
      if (!isActiveStatus) return false;

      // Date Check: startDate <= today <= endDate
      const start = new Date(r.startDate);
      start.setHours(0, 0, 0, 0);

      const end = new Date(r.endDate);
      end.setHours(23, 59, 59, 999); // Incluir o dia inteiro da data de fim

      // Se o status é ativo E a data de hoje cai entre o início e o fim, está ocupado HOJE
      return start <= today && today <= end;
  });

  // 4. CALCULAR OCUPAÇÃO (FIX DE ESCOPO E LÓGICA)
  const occupiedItemIds = new Set(occupiedRentalsToday
      .map(r => r.itemId) 
      .filter(itemId => itemId && itemId !== '0') // Excluir IDs nulos ou o fallback '0'
  );
  const occupiedItemsCount = items.filter(item => occupiedItemIds.has(item.id)).length; 
  // --- FIM LÓGICA DE OCUPAÇÃO TEMPORAL ---

  // Mapeamento de Categoria (string para string, garantindo fallback)
  const getCategoryName = (categoryId: number): string => {
    const map: Record<number, string> = { 1: "Shelter", 2: "Bags", 3: "Bedding", 4: "Cooking", 5: "Footwear", 6: "Clothing", 7: "Other" }
    return map[categoryId] || "Other" 
  }


  // Fetch Inventory
  const fetchUserItems = async (userId: string) => {
    setIsLoading(true)
    try {
      const response = await fetch(`http://localhost:8080/api/my-items`, { headers: { 'X-User-Id': userId } })
      if (!response.ok) throw new Error('Failed')
      const data = await response.json()
      const activeItems = data.filter((item: any) => item.status !== 'INACTIVE' && item.status !== 'DELETED')
      
      const transformedItems: OwnerItem[] = activeItems.map((item: any) => ({
          id: String(item.id),
          name: item.name,
          
          // APLICAÇÃO DA CORREÇÃO: Forçar a conversão de item.categoryId para Number.
          category: getCategoryName(Number(item.categoryId)), 
          
          pricePerDay: item.pricePerDay,
          status: item.status === 'AVAILABLE' ? "available" : "occupied", 
          image: item.imageUrls?.[0] || "/placeholder.svg",
          imageUrls: item.imageUrls || [],
          rating: item.avgRating || 0,
          reviews: item.ratingCount || 0,
          rentalsThisMonth: 0,
          revenue: 0,
          description: item.description,
          location: item.location,
          condition: item.condition,
          rentals: [] 
      }))
      setItems(transformedItems)
    } catch (error) { 
      console.error("Error fetching user items:", error);
      setItems([]) 
    } finally { 
      setIsLoading(false) 
    }
  }

  // --- RESTANTE DOS STATS ---
  const totalRevenue = items.reduce((sum, item) => sum + item.revenue, 0)
  
  const ratedItems = items.filter(item => item.reviews > 0);
  const ratedItemsCount = ratedItems.length;

  const averageRating = ratedItemsCount > 0 
    ? (ratedItems.reduce((sum, item) => sum + item.rating, 0) / ratedItemsCount).toFixed(1) 
    : "0"; 

  const totalRentals = items.reduce((sum, item) => sum + item.rentalsThisMonth, 0)

  const occupancyRate = items.length > 0 ? Math.round((occupiedItemsCount / items.length) * 100) : 0
  // --- FIM STATS ---


  // Navigation Logic Fixed (Para uso interno, mas o Navbar agora usa Query Params para navegação entre views)
  const handleNavigate = (section: string) => {
    if (section === "home" || section === "inventory") {
        setActiveView("inventory");
        setIsProfileOpen(false);
        // Limpa o query param ao voltar para o inventário
        router.push('/dashboard', { shallow: true }); 
    }
    else if (section === "rentals") {
        setActiveView("rentals");
        setIsProfileOpen(false);
    }
    else if (section === "profile") { 
        setIsProfileOpen(true); 
    }
    else if (section === "messages") router.push("/dashboard/messages")
    else if (section === "analytics") {
        setActiveView("analytics");
        setIsProfileOpen(false);
    }
  }

  const handleAddItem = async (newItem: any) => {
    const userId = localStorage.getItem('userId')
    if (userId) await fetchUserItems(userId)
    setIsAddModalOpen(false)
  }
  const handleUpdateItem = async (updatedItem: OwnerItem) => {
    if (!currentUser) return
    try {
        // Mapeia o nome da categoria de volta para ID antes de enviar
        const categoryId = Object.entries({ "Shelter": 1, "Bags": 2, "Bedding": 3, "Cooking": 4, "Footwear": 5, "Clothing": 6, "Other": 7 }).find(([name]) => name === updatedItem.category)?.[1] || 7
        
        const response = await fetch(`http://localhost:8080/api/items/${updatedItem.id}`, {
            method: 'PUT',
            headers: { 'Content-Type': 'application/json', 'X-User-Id': String(currentUser.id) },
            body: JSON.stringify({
                name: updatedItem.name, description: updatedItem.description, pricePerDay: updatedItem.pricePerDay,
                categoryId: categoryId, // Enviar ID numérico para o Backend
                location: updatedItem.location, condition: updatedItem.condition,
                imageUrls: updatedItem.imageUrls || [updatedItem.image], visible: updatedItem.status === "available"
            }),
        })
        if (!response.ok) throw new Error('Failed')
        await fetchUserItems(String(currentUser.id))
        setIsEditModalOpen(false)
    } catch (error) { 
        console.error("Update error:", error);
        alert('Failed to update') 
    }
  }
  const handleDeleteItem = async (itemId: string) => {
    if (!currentUser || !confirm('Apagar?')) return
    try {
      const res = await fetch(`http://localhost:8080/api/items/${itemId}`, { method: 'DELETE', headers: { 'X-User-Id': String(currentUser.id) } })
      if (res.ok) setItems(items.filter(item => item.id !== itemId))
    } catch (e) { 
        console.error("Delete error:", e);
        alert('Erro ao apagar item. Verifique se tem reservas ativas.') 
    }
  }
  const handleOpenCalendar = (item: OwnerItem) => { setCalendarItem(item); setIsCalendarOpen(true) }
  const handleOpenAvailability = async (item: OwnerItem) => {
    setAvailabilityItem(item)
    try {
      const res = await fetch(`http://localhost:8080/api/items/${item.id}/availability`)
      if (res.ok) setAvailabilityPeriods(await res.json())
      else setAvailabilityPeriods([])
    } catch (e) { setAvailabilityPeriods([]) }
    setIsAvailabilityModalOpen(true)
  }
  const handleSaveAvailability = async (periods: any[]) => {
    if (!currentUser || !availabilityItem) return
    try {
      const res = await fetch(`http://localhost:8080/api/items/${availabilityItem.id}/availability`, {
        method: 'POST', headers: { 'Content-Type': 'application/json', 'X-User-Id': String(currentUser.id) }, body: JSON.stringify(periods)
      })
      if (!res.ok) throw new Error('Failed')
      alert('Atualizado!')
      await fetchUserItems(String(currentUser.id))
      setIsAvailabilityModalOpen(false)
    } catch (e) { alert('Erro') }
  }

  // A função filteredItems usa occupiedItemIds que está definido no escopo
  const filteredItems = items.filter((item) => {
    const matchesSearch = item.name.toLowerCase().includes(searchTerm.toLowerCase())
    
    // Usar a ocupação precisa (temporal) para filtrar a lista
    const isOccupied = occupiedItemIds.has(item.id);
    const itemStatus = isOccupied ? "occupied" : "available";
    
    const matchesStatus = statusFilter === "all" || itemStatus === statusFilter;

    return matchesSearch && matchesStatus
  })
  
  const itemPerformance = items.map(i => ({itemName: i.name, rentals: 0, revenue: 0, occupancyRate: 0, rating: i.rating}))

  if (isLoading && items.length === 0) return <div className="min-h-screen flex items-center justify-center"><Loader2 className="animate-spin w-8 h-8 text-primary"/></div>

  return (
    <>
      <main className="min-h-screen bg-gradient-to-br from-background via-secondary to-accent/20 pt-20 pb-24">
        <div className="container mx-auto px-4 py-8">
          
          {/* HEADER: Aparece em Inventory ou Analytics */}
          {activeView !== "rentals" && (
            <div className="mb-8">
                <h1 className="text-4xl font-bold text-foreground mb-2">
                Welcome back, {currentUser?.fullName?.split(' ')[0] || 'Owner'}!
                </h1>
                <p className="text-muted-foreground">Manage your rental inventory and track your business metrics</p>
            </div>
          )}

          {/* Quick Stats (Só em Inventory e Analytics) */}
          {(activeView === "inventory" || activeView === "analytics") && (
            <div className="grid grid-cols-1 md:grid-cols-4 gap-4 mb-8">
                <div className="bg-card border border-border rounded-lg p-6 hover:shadow-lg transition-shadow">
                    <div className="flex items-center justify-between"><div><p className="text-muted-foreground text-sm font-medium">Active Listings</p><p className="text-3xl font-bold text-foreground mt-2">{items.length}</p></div><Box size={32} className="text-primary opacity-20" /></div>
                </div>
                <div className="bg-card border border-border rounded-lg p-6 hover:shadow-lg transition-shadow">
                    <div className="flex items-center justify-between"><div><p className="text-muted-foreground text-sm font-medium">Currently Occupied</p><p className="text-3xl font-bold text-foreground mt-2">{occupiedItemsCount}</p></div><Calendar size={32} className="text-accent opacity-20" /></div>
                </div>
                <div className="bg-card border border-border rounded-lg p-6 hover:shadow-lg transition-shadow">
                    <div className="flex items-center justify-between"><div><p className="text-muted-foreground text-sm font-medium">Average Rating</p><p className="text-3xl font-bold text-foreground mt-2">{averageRating}★</p></div><BarChart3 size={32} className="text-accent opacity-20" /></div>
                </div>
            </div>
          )}


          {/* -------------------- INVENTORY VIEW -------------------- */}
          {activeView === "inventory" && (
            <>
              {/* Search and Filter */}
              <div className="mb-6 space-y-4">
                <div className="flex flex-col md:flex-row gap-4">
                  <div className="flex-1 relative">
                    <SearchIcon className="absolute left-3 top-1/2 transform -translate-y-1/2 text-muted-foreground w-5 h-5" />
                    <input className="w-full pl-10 pr-4 py-2 rounded-lg border border-border bg-background focus:outline-none focus:ring-2 focus:ring-primary" placeholder="Search inventory..." value={searchTerm} onChange={e=>setSearchTerm(e.target.value)} />
                  </div>
                  <div className="flex gap-2">
                    <button onClick={() => setStatusFilter("all")} className={`px-4 py-2 rounded-lg font-medium transition-all ${statusFilter === "all" ? "bg-primary text-primary-foreground shadow-lg" : "bg-card border border-border text-foreground hover:border-primary"}`}>All</button>
                    <button onClick={() => setStatusFilter("available")} className={`px-4 py-2 rounded-lg font-medium transition-all ${statusFilter === "available" ? "bg-primary text-primary-foreground shadow-lg" : "bg-card border border-border text-foreground hover:border-primary"}`}>Available</button>
                    <button onClick={() => setStatusFilter("occupied")} className={`px-4 py-2 rounded-lg font-medium transition-all ${statusFilter === "occupied" ? "bg-primary text-primary-foreground shadow-lg" : "bg-card border border-border text-foreground hover:border-primary"}`}>Occupied</button>
                  </div>
                </div>
              </div>

              {/* Inventory Management */}
              <div className="flex items-center justify-between mb-6">
                <h2 className="text-2xl font-bold text-foreground">Your Inventory ({filteredItems.length})</h2>
                <button onClick={() => setIsAddModalOpen(true)} className="flex items-center gap-2 px-4 py-2 bg-primary text-primary-foreground rounded-lg hover:opacity-90 transition-opacity font-medium">
                  <Plus size={20} /> Add New Item
                </button>
              </div>

              {/* Inventory Grid */}
              <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
                {filteredItems.map((item) => {
                    // Usar a lógica temporal para o badge
                    const isCurrentlyRented = occupiedItemIds.has(item.id);

                    return (
                      <div key={item.id} className="bg-card border border-border rounded-lg overflow-hidden hover:shadow-lg transition-shadow">
                        <div className="relative h-40 bg-muted overflow-hidden">
                          <Image src={item.image} alt={item.name} fill className="object-cover" onError={(e) => { (e.target as HTMLImageElement).src = "/placeholder.svg" }} />
                          {/* FIX VISUAL: Usar a ocupação precisa para o badge */}
                          <div className={`absolute top-3 right-3 px-3 py-1 rounded-full text-xs font-medium ${isCurrentlyRented ? "bg-yellow-100 text-yellow-800" : "bg-green-100 text-green-800"}`}>
                            {isCurrentlyRented ? "Rented" : "Available"}
                          </div>
                        </div>
                        <div className="p-4">
                          <h3 className="font-bold text-foreground mb-1">{item.name}</h3>
                          <p className="text-xs text-muted-foreground mb-3">{item.category}</p>
                          <div className="flex items-center justify-between mb-4 text-sm text-muted-foreground border-t border-border pt-3">
                            <span>€{item.pricePerDay}/day</span>
                            <span>{item.rating}★ ({item.reviews})</span>
                          </div>
                          
                          {/* Botões */}
                          <div className="flex flex-wrap gap-2 text-sm">
                            <button onClick={() => router.push(`/dashboard/item/${item.id}`)} className="w-full sm:w-auto flex-1 py-2 px-3 rounded-lg bg-accent text-accent-foreground font-medium hover:opacity-90 transition-opacity">Details</button>
                            <button onClick={() => { setSelectedItem(item); setIsEditModalOpen(true); }} className="w-full sm:w-auto flex-1 py-2 px-3 rounded-lg bg-primary text-primary-foreground font-medium hover:opacity-90">Edit</button>
                            <button onClick={() => handleOpenCalendar(item)} className="w-full sm:w-auto py-2 px-3 rounded-lg border border-border text-foreground hover:bg-accent/10 transition-colors"><Calendar size={16} className="md:hidden"/> <span className="hidden md:inline">Calendar</span></button>
                            <button onClick={() => handleOpenAvailability(item)} className="w-full sm:w-auto py-2 px-3 rounded-lg border border-primary/50 text-primary text-sm font-medium hover:bg-primary/10 transition-colors"><Clock size={16} className="md:hidden"/> <span className="hidden md:inline">Availability</span></button>
                            <button onClick={() => handleDeleteItem(item.id)} className="w-full sm:w-auto py-2 px-3 rounded-lg border border-destructive text-destructive text-sm font-medium hover:bg-destructive/10 flex justify-center"><Trash2 size={16}/></button>
                          </div>
                        </div>
                      </div>
                    )
                })}
              </div>
            </>
          )}


          {/* -------------------- RENTALS VIEW -------------------- */}
          {activeView === "rentals" && (
            <div className="pt-4">
                <h1 className="text-3xl font-bold text-foreground mb-2">Rental Management</h1>
                <p className="text-muted-foreground mb-8">Manage your active bookings and view history.</p>

                {/* 1. Active Bookings (usa rentalsForAction - status-based) */}
                {rentalsForAction.length > 0 ? (
                    <div className="mb-10 bg-card p-6 rounded-xl border border-primary/20 shadow-sm">
                        <h2 className="text-2xl font-bold mb-4 flex items-center gap-2 text-primary">
                            <Clock className="text-primary" /> Pending Actions ({rentalsForAction.length})
                        </h2>
                        <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
                            {rentalsForAction.map((rental) => (
                                <RentalActionHandler 
                                    key={rental.id}
                                    rental={{
                                        id: Number(rental.id),
                                        itemName: rental.itemName || "Item",
                                        status: rental.status,
                                        ownerId: Number(rental.ownerId),
                                        renterId: Number(rental.renterId),
                                        renterName: rental.renterName,
                                        startDate: new Date(rental.startDate),
                                        endDate: new Date(rental.endDate),
                                        totalPrice: rental.totalPrice
                                    }}
                                    currentUserId={Number(currentUser?.id)}
                                    onUpdate={() => {
                                        fetchAllRentals(String(currentUser?.id))
                                        fetchUserItems(String(currentUser?.id))
                                    }} 
                                />
                            ))}
                        </div>
                    </div>
                ) : (
                    <div className="mb-10 p-8 text-center bg-green-50/50 rounded-lg border border-green-200">
                        <CheckCircle className="mx-auto text-green-600 mb-2" size={32}/>
                        <p className="font-medium text-green-700">No pending actions required! All clear.</p>
                    </div>
                )}
                
                {/* 2. Full History */}
                <div className="bg-card border border-border rounded-lg p-6 shadow-sm">
                    <div className="flex justify-between items-center mb-6">
                        <h2 className="text-xl font-bold text-foreground flex items-center gap-2"><History className="text-muted-foreground"/> Full Rental History</h2>
                        <span className="text-sm text-muted-foreground bg-muted px-2 py-1 rounded">{allRentals.length} Total</span>
                    </div>
                    {allRentals.length === 0 ? (
                        <div className="text-center py-8 text-muted-foreground border-2 border-dashed border-border rounded-lg">No rental history found.</div>
                    ) : (
                        <div className="overflow-x-auto">
                            <table className="w-full text-left text-sm">
                                <thead className="bg-muted/50 text-muted-foreground font-semibold uppercase text-xs">
                                    <tr><th className="p-3 rounded-l-lg">Item</th><th className="p-3">Renter</th><th className="p-3">Dates</th><th className="p-3">Total</th><th className="p-3">Status</th><th className="p-3 rounded-r-lg">Details</th></tr>
                                </thead>
                                <tbody className="divide-y divide-border">
                                    {allRentals.map((rental) => (
                                        <tr key={rental.id} className="hover:bg-muted/5 transition-colors">
                                            <td className="p-3 font-medium text-foreground">{rental.itemName}</td>
                                            <td className="p-3 text-muted-foreground">{rental.renterName}</td>
                                            <td className="p-3 text-muted-foreground">{new Date(rental.startDate).toLocaleDateString()} - {new Date(rental.endDate).toLocaleDateString()}</td>
                                            <td className="p-3 font-bold text-primary">€{rental.totalPrice.toFixed(2)}</td>
                                            <td className="p-3">
                                                <span className={`text-[10px] px-2 py-1 rounded-full uppercase font-bold ${rental.status === 'COMPLETED' ? 'bg-gray-100 text-gray-600' : rental.status === 'CANCELLED' ? 'bg-red-50 text-red-600' : 'bg-blue-50 text-blue-600'}`}>{rental.status}</span>
                                            </td>
                                            <td className="p-3 text-right">
                                                <button onClick={() => setSelectedRentalId(rental.id)} className="p-1 hover:bg-muted rounded-full transition-colors text-muted-foreground hover:text-primary"><Eye size={18} /></button>
                                            </td>
                                        </tr>
                                    ))}
                                </tbody>
                            </table>
                        </div>
                    )}
                </div>
            </div>
          )}


          {activeView === "analytics" && (
            <div>
              <h2 className="text-3xl font-bold text-foreground mb-6">Analytics Dashboard</h2>
              <AnalyticsDashboard totalRevenue={totalRevenue} totalRentals={totalRentals} averageRating={Number.parseFloat(averageRating)} occupancyRate={occupancyRate} itemPerformance={itemPerformance} />
            </div>
          )}

          {/* Renderizar o Profile fora da verificação de activeView */}
          {isProfileOpen && <OwnerProfileView onClose={() => setIsProfileOpen(false)} />}
        </div>
      </main>

      <OwnerNavbar onNavigate={handleNavigate} currentUser={{ name: currentUser?.fullName || '', email: currentUser?.email || '' }} />

      {/* Modais */}
      {selectedRentalId && <RentalDetailsModal rentalId={selectedRentalId} onClose={() => setSelectedRentalId(null)} />}
      {isCalendarOpen && calendarItem && <ItemCalendar itemId={calendarItem.id} itemName={calendarItem.name} rentals={[]} pricePerDay={calendarItem.pricePerDay} onClose={() => setIsCalendarOpen(false)} />}
      {isAddModalOpen && <AddItemModal isOpen={isAddModalOpen} onClose={() => setIsAddModalOpen(false)} onAdd={handleAddItem} />}
      {isEditModalOpen && selectedItem && <EditItemModal item={selectedItem} onClose={() => setIsEditModalOpen(false)} onUpdate={handleUpdateItem} />}
      {isAvailabilityModalOpen && availabilityItem && <AvailabilityManager itemId={availabilityItem.id} itemName={availabilityItem.name} currentPeriods={availabilityPeriods} onClose={() => setIsAvailabilityModalOpen(false)} onSave={handleSaveAvailability} />}
    </>
  )
}