"use client"

import { useState, useEffect, useCallback } from "react"
import { Search, ChevronDown, Lock, Mail, X, Loader2, RefreshCw, Ban, CheckCircle, Users } from "lucide-react"
import AdminNavbar from "@/components/admin-navbar"
import { useRouter } from "next/navigation"
import { toast } from "sonner"
import AnalyticsDashboard from "@/components/analytics-dashboard"

// Interface User (Frontend)
interface User {
  id: string
  name: string
  email: string
  phone: string
  role: "renter" | "owner" | "admin"
  joinDate: string
  status: "active" | "inactive"
  location: string
  averageRating: number
}

// Interface Stats
interface AdminStats {
  totalUsers: number
  totalOwners: number
  totalItems: number
  totalRentals: number
  completedRentals: number
  activeRentals: number
  disputedRentals: number
  avgRatingPlatform: number
  totalRevenueSimulated: number
}

const API_BASE_URL = `${process.env.NEXT_PUBLIC_API_URL}/api`

export default function AdminPage() {
  const router = useRouter()
  
  // Filtros: "all", "renter" (singular), "owner" (singular) para bater certo com a role
  const [activeTab, setActiveTab] = useState<"all" | "renter" | "owner">("all")
  const [searchTerm, setSearchTerm] = useState("")
  
  const [selectedUser, setSelectedUser] = useState<User | null>(null)
  const [users, setUsers] = useState<User[]>([])
  const [stats, setStats] = useState<AdminStats | null>(null)
  const [isLoading, setIsLoading] = useState(true)
  const [isProcessing, setIsProcessing] = useState(false)

  const [currentAdmin, setCurrentAdmin] = useState({
    id: typeof window !== 'undefined' ? localStorage.getItem('userId') : null,
    name: typeof window !== 'undefined' ? localStorage.getItem('userName') || 'Admin' : 'Admin',
    email: typeof window !== 'undefined' ? localStorage.getItem('userEmail') || 'admin@scoutscouts.com' : 'admin@scoutscouts.com'
  })

  const fetchData = useCallback(async () => {
    if (!currentAdmin.id) return
    setIsLoading(true)
    try {
      // 1. Fetch Stats
      const statsRes = await fetch(`${API_BASE_URL}/admin/stats`, { 
        headers: { "X-User-Id": currentAdmin.id } 
      })
      if (statsRes.ok) setStats(await statsRes.json())

      // 2. Fetch ALL Users (O backend devolve todos)
      const usersRes = await fetch(`${API_BASE_URL}/admin/users`, {
        headers: { "X-User-Id": currentAdmin.id }
      })

      if (usersRes.status === 403) { router.push("/"); return }
      if (!usersRes.ok) throw new Error("Failed to fetch users")

      const data = await usersRes.json()
      
      // Mapeamento
      setUsers(data.map((u: any) => ({
        id: u.id.toString(), 
        name: u.fullName, 
        email: u.email, 
        phone: u.phone || "Not provided",
        role: u.role.toLowerCase(), // "OWNER" -> "owner"
        joinDate: u.memberSince || u.createdAt, 
        status: u.active ? "active" : "inactive",
        location: u.location || "Unknown", 
        averageRating: u.avgRating || 0
      })))

    } catch (error) { 
        toast.error("Could not load dashboard data.") 
    } finally { 
        setIsLoading(false) 
    }
  }, [currentAdmin.id, router])

  useEffect(() => {
    if(currentAdmin.id) fetchData()
  }, [fetchData, currentAdmin.id])

  const handleToggleStatus = async (userId: string, currentStatus: "active" | "inactive") => {
    if (!currentAdmin.id) return
    const newActiveState = currentStatus !== "active" 
    const actionText = newActiveState ? "reactivate" : "deactivate"
    if (!confirm(`Are you sure you want to ${actionText} this account?`)) return
    setIsProcessing(true)
    try {
      const res = await fetch(`${API_BASE_URL}/admin/users/${userId}/status`, {
        method: "POST",
        headers: { "Content-Type": "application/json", "X-User-Id": currentAdmin.id },
        body: JSON.stringify({ setActive: newActiveState })
      })
      if (!res.ok) throw new Error(`Failed to ${actionText} user`)
      toast.success(`User ${actionText}d successfully`)
      
      // Atualizar lista local
      const newStatus = newActiveState ? "active" : "inactive"
      setUsers((prev) => prev.map((u) => (u.id === userId ? { ...u, status: newStatus } : u)))
      if (selectedUser?.id === userId) setSelectedUser((prev) => (prev ? { ...prev, status: newStatus } : null))
      
    } catch (error: any) { toast.error(error.message) } finally { setIsProcessing(false) }
  }

  // --- LÓGICA DE FILTRAGEM CORRIGIDA ---
  const filteredUsers = users.filter(user => {
      // Filtro de Role
      const matchesTab = activeTab === "all" || user.role === activeTab
      // Filtro de Texto
      const matchesSearch = user.name.toLowerCase().includes(searchTerm.toLowerCase()) || 
                            user.email.toLowerCase().includes(searchTerm.toLowerCase())
      return matchesTab && matchesSearch
  })

  return (
    <div className="min-h-screen bg-background pb-20">
      <AdminNavbar currentUser={currentAdmin} />
      
      <div className="max-w-7xl mx-auto p-6 space-y-8">
        
        {/* SECTION 1: PLATFORM OVERVIEW */}
        <section>
             <div className="flex justify-between items-end mb-4 mt-4">
                <div>
                    <h1 className="text-3xl font-bold text-foreground">Admin Dashboard</h1>
                    <p className="text-muted-foreground">Platform Overview & Management</p>
                </div>
                <button onClick={fetchData} className="p-2 hover:bg-accent/10 rounded-full text-primary transition-colors">
                    <RefreshCw size={20} className={isLoading ? "animate-spin" : ""} />
                </button>
            </div>
            
            <AnalyticsDashboard stats={stats} isLoading={!stats && isLoading} />
        </section>

        {/* SECTION 2: USER MANAGEMENT */}
        <section className="bg-card border border-border rounded-lg p-6 min-h-[600px] shadow-sm">
            <div className="flex flex-col md:flex-row justify-between items-center gap-4 mb-6">
                <h2 className="text-xl font-bold text-foreground flex items-center gap-2">
                    <Users size={20} className="text-primary"/> User Management
                </h2>
                
                <div className="flex gap-4 w-full md:w-auto">
                    {/* Search */}
                    <div className="relative flex-1 md:w-64">
                        <Search className="absolute left-3 top-1/2 -translate-y-1/2 text-muted-foreground w-4 h-4" />
                        <input type="text" placeholder="Search users..." value={searchTerm} onChange={(e) => setSearchTerm(e.target.value)} className="w-full pl-9 pr-4 py-2 bg-background border border-border rounded-lg text-sm focus:ring-2 focus:ring-primary outline-none" />
                    </div>
                    {/* Tabs Corrigidas */}
                    <div className="flex bg-muted p-1 rounded-lg">
                        <button onClick={() => {setActiveTab("all"); setSelectedUser(null)}} className={`px-4 py-1.5 text-sm font-medium rounded-md transition-all ${activeTab === "all" ? "bg-background shadow-sm text-foreground" : "text-muted-foreground hover:text-foreground"}`}>All</button>
                        <button onClick={() => {setActiveTab("renter"); setSelectedUser(null)}} className={`px-4 py-1.5 text-sm font-medium rounded-md transition-all ${activeTab === "renter" ? "bg-background shadow-sm text-foreground" : "text-muted-foreground hover:text-foreground"}`}>Renters</button>
                        <button onClick={() => {setActiveTab("owner"); setSelectedUser(null)}} className={`px-4 py-1.5 text-sm font-medium rounded-md transition-all ${activeTab === "owner" ? "bg-background shadow-sm text-foreground" : "text-muted-foreground hover:text-foreground"}`}>Owners</button>
                    </div>
                </div>
            </div>

            <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
                {/* User List */}
                <div className="lg:col-span-2 space-y-3 max-h-[500px] overflow-y-auto pr-2">
                    {isLoading && users.length === 0 ? (
                        <div className="flex justify-center py-10"><Loader2 className="animate-spin text-primary"/></div>
                    ) : filteredUsers.length === 0 ? (
                        <div className="text-center py-10 text-muted-foreground text-sm">No users found.</div>
                    ) : (
                        filteredUsers.map((user) => (
                            <div key={user.id} onClick={() => setSelectedUser(user)} className={`p-4 rounded-lg border cursor-pointer transition-all ${selectedUser?.id === user.id ? "bg-primary/5 border-primary" : "bg-background border-border hover:border-primary/50"}`}>
                                <div className="flex justify-between items-center">
                                    <div>
                                        <div className="flex items-center gap-2">
                                            <span className="font-bold text-foreground">{user.name}</span>
                                            <span className={`text-[10px] px-2 py-0.5 rounded-full uppercase font-bold ${user.status === "active" ? "bg-green-100 text-green-700" : "bg-red-100 text-red-700"}`}>{user.status}</span>
                                        </div>
                                        <div className="text-xs text-muted-foreground flex gap-2 mt-1">
                                            <span className="flex items-center gap-1"><Mail size={12}/> {user.email}</span>
                                        </div>
                                    </div>
                                    <ChevronDown className="w-4 h-4 text-muted-foreground"/>
                                </div>
                            </div>
                        ))
                    )}
                </div>

                {/* User Details Panel */}
                <div className="lg:col-span-1">
                    {selectedUser ? (
                        <div className="bg-muted/10 border border-border rounded-lg p-5 sticky top-4 animate-in slide-in-from-right-4">
                            <div className="flex justify-between items-center mb-4">
                                <h3 className="font-bold text-lg text-foreground">User Details</h3>
                                <button onClick={() => setSelectedUser(null)}><X size={18} className="text-muted-foreground hover:text-foreground"/></button>
                            </div>
                            
                            <div className="space-y-3 text-sm mb-6">
                                <div className="grid grid-cols-3 gap-2"><span className="text-muted-foreground">ID:</span> <span className="col-span-2 font-mono text-foreground">{selectedUser.id}</span></div>
                                <div className="grid grid-cols-3 gap-2"><span className="text-muted-foreground">Name:</span> <span className="col-span-2 font-medium text-foreground">{selectedUser.name}</span></div>
                                <div className="grid grid-cols-3 gap-2"><span className="text-muted-foreground">Email:</span> <span className="col-span-2 break-all text-foreground">{selectedUser.email}</span></div>
                                <div className="grid grid-cols-3 gap-2"><span className="text-muted-foreground">Phone:</span> <span className="col-span-2 text-foreground">{selectedUser.phone}</span></div>
                                <div className="grid grid-cols-3 gap-2"><span className="text-muted-foreground">Role:</span> <span className="col-span-2 uppercase font-bold text-primary">{selectedUser.role}</span></div>
                                <div className="grid grid-cols-3 gap-2"><span className="text-muted-foreground">Joined:</span> <span className="col-span-2 text-foreground">{new Date(selectedUser.joinDate).toLocaleDateString()}</span></div>
                            </div>

                            {/* Botão de Ver Perfil Completo (Aquele que pediste) */}
                            <button 
                                onClick={() => router.push(`/admin/users/${selectedUser.id}`)}
                                className="w-full mb-3 py-2 rounded-lg border border-border bg-card hover:bg-accent text-foreground text-sm font-medium transition-colors"
                            >
                                View Full Profile & Activity
                            </button>

                            {/* Botão de Suspender */}
                            {selectedUser.role !== 'admin' && (
                                <button 
                                    onClick={() => handleToggleStatus(selectedUser.id, selectedUser.status)} 
                                    disabled={isProcessing}
                                    className={`w-full py-2.5 rounded-lg font-bold text-white flex items-center justify-center gap-2 transition-opacity ${
                                        selectedUser.status === 'active' 
                                        ? "bg-destructive hover:opacity-90" 
                                        : "bg-green-600 hover:opacity-90"
                                    }`}
                                >
                                    {isProcessing ? <Loader2 className="animate-spin w-4 h-4"/> : selectedUser.status === 'active' ? <Ban size={16}/> : <CheckCircle size={16}/>}
                                    {selectedUser.status === 'active' ? "Suspend User" : "Reactivate User"}
                                </button>
                            )}
                        </div>
                    ) : (
                        <div className="h-full flex flex-col items-center justify-center text-muted-foreground text-center p-4 border-2 border-dashed border-border/50 rounded-lg">
                            <Users className="w-12 h-12 mb-4 opacity-20" />
                            <p className="text-sm">Select a user to view details</p>
                        </div>
                    )}
                </div>
            </div>
        </section>
      </div>
    </div>
  )
}