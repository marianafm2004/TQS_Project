"use client"

import { BarChart3, Users, Package, ShoppingBag, Euro, AlertCircle, Clock, XCircle} from "lucide-react" // Adicionado Star e Clock

// Interface alinhada com o DTO do Backend (AdminStats)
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

interface AnalyticsDashboardProps {
  stats: AdminStats | null
  isLoading?: boolean
  // Campos opcionais para Owner Dashboard
  totalRevenue?: number
  totalRentals?: number
  averageRating?: number
  occupancyRate?: number
  itemPerformance?: any[]
  pendingRequests?: number
  cancellationRate?: number
}

export default function AnalyticsDashboard({ 
  stats, 
  isLoading, 
  totalRevenue = 0, 
  totalRentals = 0, 
  occupancyRate = 0, 
  pendingRequests = 0, 
  cancellationRate = 0
}: AnalyticsDashboardProps) {
  
  // Lógica para suportar tanto Admin como Owner (fallback)
  const isOwnerMode = !stats && totalRevenue !== undefined;

  if (isLoading) {
    return (
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4 animate-pulse">
        {[1,2,3,4].map(i => <div key={i} className="h-32 bg-muted rounded-lg"></div>)}
      </div>
    )
  }

  // MODO OWNER (Dashboard Pessoal)
  if (isOwnerMode) {
      const ownerCards = [
          {
              title: "Total Revenue",
              value: `€${totalRevenue.toFixed(2)}`,
              subtext: "Total earnings from rentals",
              icon: Euro,
              color: "text-green-500",
              bg: "bg-green-500/10"
          },
          {
              title: "Total Rentals",
              value: totalRentals,
              subtext: "Total number of completed rentals",
              icon: ShoppingBag,
              color: "text-blue-500",
              bg: "bg-blue-500/10"
          },
          {
              title: "Occupancy Rate",
              value: `${occupancyRate.toFixed(1)}%`,
              subtext: "Rate your items are booked",
              icon: Clock,
              color: "text-purple-500",
              bg: "bg-purple-500/10"
          },
          {
              title: "Pending Requests",
              value: pendingRequests,
              subtext: "Actions awaiting approval",
              icon: AlertCircle,
              color: "text-yellow-500",
              bg: "bg-yellow-500/10"
          },
          // CORRIGIDO: Vermelho e Icon de X
          {
              title: "Cancellation Rate",
              value: `${cancellationRate.toFixed(1)}%`,
              subtext: "Percentage of cancelled bookings",
              icon: XCircle,
              color: "text-red-500",
              bg: "bg-red-500/10"
          }
      ];


      return (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
             {ownerCards.map((card, idx) => (
                <div key={idx} className="bg-card border border-border p-6 rounded-xl shadow-sm hover:shadow-md transition-shadow">
                    <div className="flex justify-between items-start">
                        <div>
                            <p className="text-sm font-medium text-muted-foreground">{card.title}</p>
                            <h3 className="text-3xl font-bold text-foreground mt-2">{card.value}</h3>
                            <p className="text-xs text-muted-foreground mt-1">{card.subtext}</p>
                        </div>
                        <div className={`p-3 rounded-lg ${card.bg}`}>
                            <card.icon className={`w-6 h-6 ${card.color}`} />
                        </div>
                    </div>
                </div>
             ))}
        </div>
      )
  }

  // MODO ADMIN (Plataforma Global)
  if (!stats) return null;

  const cards = [
    {
      title: "Total Users",
      value: stats.totalUsers,
      subtext: `${stats.totalOwners} Owners`,
      icon: Users,
      color: "text-blue-500",
      bg: "bg-blue-500/10"
    },
    {
      title: "Active Rentals",
      value: stats.activeRentals,
      subtext: `${stats.completedRentals} Completed`,
      icon: ShoppingBag,
      color: "text-green-500",
      bg: "bg-green-500/10"
    },
    {
      title: "Total Inventory",
      value: stats.totalItems,
      subtext: "Items Listed",
      icon: Package,
      color: "text-purple-500",
      bg: "bg-purple-500/10"
    },
    {
      title: "Platform Health",
      value: `${stats.avgRatingPlatform}★`,
      subtext: `${stats.disputedRentals} Disputes`,
      icon: stats.disputedRentals > 0 ? AlertCircle : BarChart3,
      color: stats.disputedRentals > 0 ? "text-red-500" : "text-yellow-500",
      bg: stats.disputedRentals > 0 ? "bg-red-500/10" : "bg-yellow-500/10"
    }
  ]

  return (
    <div className="space-y-6">
      {/* Top Stats Grid */}
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
        {cards.map((card, idx) => (
          <div key={idx} className="bg-card border border-border p-6 rounded-xl shadow-sm hover:shadow-md transition-shadow">
            <div className="flex justify-between items-start">
              <div>
                <p className="text-sm font-medium text-muted-foreground">{card.title}</p>
                <h3 className="text-3xl font-bold text-foreground mt-2">{card.value}</h3>
                <p className="text-xs text-muted-foreground mt-1">{card.subtext}</p>
              </div>
              <div className={`p-3 rounded-lg ${card.bg}`}>
                <card.icon className={`w-6 h-6 ${card.color}`} />
              </div>
            </div>
          </div>
        ))}
      </div>

      {/* Revenue Simulation */}
      <div className="bg-gradient-to-r from-primary/10 to-primary/5 border border-primary/20 p-6 rounded-xl flex items-center gap-4">
            <div className="p-3 bg-primary text-primary-foreground rounded-full">
                <Euro size={24} />
            </div>
            <div>
                <p className="text-sm font-medium text-primary">Simulated Platform Revenue</p>
                <h3 className="text-2xl font-bold text-foreground">€{stats.totalRevenueSimulated.toFixed(2)}</h3>
            </div>
      </div>
    </div>
  )
}