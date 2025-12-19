"use client"

import { useState, useEffect } from "react"
import { ChevronLeft, ChevronRight, X, Loader2 } from "lucide-react"

// Interface interna para os dados da API
interface Rental {
  id: string
  renterName: string
  renterEmail: string
  startDate: Date
  endDate: Date
  totalPrice: number
  status: string
}

interface AvailabilityPeriod {
  startDate: string
  endDate: string
}

interface ItemCalendarProps {
  itemId: string
  itemName: string
  rentals?: any[] // Opcional, pois vamos buscar internamente
  pricePerDay: number
  onClose: () => void
}

const API_BASE_URL = `${process.env.NEXT_PUBLIC_API_URL}/api`

export default function ItemCalendar({ 
  itemId, 
  itemName, 
  pricePerDay, 
  onClose 
}: ItemCalendarProps) {
  const [currentDate, setCurrentDate] = useState(new Date())
  const [availabilityPeriods, setAvailabilityPeriods] = useState<AvailabilityPeriod[]>([])
  const [localRentals, setLocalRentals] = useState<Rental[]>([])
  const [isLoading, setIsLoading] = useState(true)

  // 1. CARREGAR DADOS (Disponibilidade + Rentals)
  useEffect(() => {
    const loadData = async () => {
        setIsLoading(true)
        const userId = localStorage.getItem('userId')
        if (!userId) return

        try {
            // A. Buscar Disponibilidade (Verde)
            const resAvail = await fetch(`${API_BASE_URL}/items/${itemId}/availability`)
            if (resAvail.ok) {
                setAvailabilityPeriods(await resAvail.json())
            }

            // B. Buscar Alugueres (Azul/Amarelo)
            const resRentals = await fetch(`${API_BASE_URL}/rentals/owner`, {
                headers: { 'X-User-Id': userId }
            })
            
            if (resRentals.ok) {
                const data = await resRentals.json()
                
                // Filtrar e Mapear
                const itemRentals = data
                    .filter((r: any) => 
                        String(r.itemId) === String(itemId) && 
                        
                    )
                    .map((r: any) => ({
                        id: String(r.id),
                        renterName: r.renterName || `User ${r.renterId}`,
                        renterEmail: r.renterEmail || "hidden",
                        startDate: new Date(r.startDate),
                        endDate: new Date(r.endDate),
                        totalPrice: r.totalPrice,
                        status: r.status // CONFIRMED, ACTIVE, ETC.
                    }))
                
                setLocalRentals(itemRentals)
            }
        } catch (e) {
            console.error("Error loading calendar data", e)
        } finally {
            setIsLoading(false)
        }
    }
    loadData()
  }, [itemId])

  // --- LÓGICA DE DATAS ---
  const getDaysInMonth = (date: Date) => new Date(date.getFullYear(), date.getMonth() + 1, 0).getDate()
  const getFirstDayOfMonth = (date: Date) => new Date(date.getFullYear(), date.getMonth(), 1).getDay()

  const normalize = (d: Date | string) => {
    const date = new Date(d); date.setHours(0,0,0,0); return date
  }

  const isDateAvailable = (day: number): boolean => {
    const checkDate = new Date(currentDate.getFullYear(), currentDate.getMonth(), day)
    checkDate.setHours(0,0,0,0)
    
    return availabilityPeriods.some(period => {
      const start = normalize(period.startDate)
      const end = normalize(period.endDate)
      return checkDate >= start && checkDate <= end
    })
  }

  const getDateStatus = (day: number) => {
    const checkDate = new Date(currentDate.getFullYear(), currentDate.getMonth(), day)
    checkDate.setHours(0, 0, 0, 0)
    const today = new Date(); today.setHours(0,0,0,0)
    
    // Verificar Alugueres
    const rental = localRentals.find((r) => {
      const start = normalize(r.startDate)
      const end = normalize(r.endDate)
      return checkDate >= start && checkDate <= end && r.status !== 'CANCELLED'
    })

    if (rental) {
      if (rental.status === 'PENDING') return { type: 'pending', rental }
      
      const rentalEnd = normalize(rental.endDate)
      // Se acabou antes de hoje -> Past
      if (rentalEnd < today) return { type: 'rented-past', rental }
      
      // Se não, é Upcoming ou Active
      return { type: 'rented-upcoming', rental }
    }

    const isAvailable = isDateAvailable(day)
    return { type: isAvailable ? 'available' : 'unavailable' }
  }

  // --- RENDER ---
  const monthDays = getDaysInMonth(currentDate)
  const firstDay = getFirstDayOfMonth(currentDate)
  const days: (number | null)[] = Array(firstDay).fill(null)
  for (let i = 1; i <= monthDays; i++) days.push(i)

  const prevMonth = () => setCurrentDate(new Date(currentDate.getFullYear(), currentDate.getMonth() - 1))
  const nextMonth = () => setCurrentDate(new Date(currentDate.getFullYear(), currentDate.getMonth() + 1))
  const monthName = currentDate.toLocaleString("default", { month: "long", year: "numeric" })

  const colorClasses: Record<string, string> = {
    'available': 'bg-green-100 border-green-300',
    'unavailable': 'bg-red-100 border-red-300',
    'rented-upcoming': 'bg-yellow-100 border-yellow-300',
    'rented-past': 'bg-blue-100 border-blue-300',
    'pending': 'bg-orange-100 border-orange-300'
  }

  return (
    <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-[99999] p-4">
      <div className="bg-card border border-border rounded-lg max-w-2xl w-full shadow-xl max-h-[90vh] overflow-y-auto">
        <div className="flex items-center justify-between p-6 border-b border-border sticky top-0 bg-card z-10">
          <div>
            <h2 className="text-2xl font-bold text-foreground">{itemName}</h2>
            <p className="text-sm text-muted-foreground">€{pricePerDay}/day</p>
          </div>
          <button onClick={onClose} className="p-2 hover:bg-muted rounded-lg transition-colors text-muted-foreground hover:text-foreground">
            <X size={20} />
          </button>
        </div>

        <div className="p-6">
          <div className="flex items-center justify-between mb-6">
            <button onClick={prevMonth} className="p-2 hover:bg-muted rounded-lg transition-colors"><ChevronLeft size={20} /></button>
            <h3 className="text-xl font-bold text-foreground capitalize">{monthName}</h3>
            <button onClick={nextMonth} className="p-2 hover:bg-muted rounded-lg transition-colors"><ChevronRight size={20} /></button>
          </div>

          <div className="grid grid-cols-2 md:grid-cols-4 gap-3 mb-6 text-sm">
            <div className="flex items-center gap-2"><div className="w-4 h-4 rounded bg-green-100 border border-green-300"></div><span className="text-foreground">Available</span></div>
            <div className="flex items-center gap-2"><div className="w-4 h-4 rounded bg-red-100 border border-red-300"></div><span className="text-foreground">Unavailable</span></div>
            <div className="flex items-center gap-2"><div className="w-4 h-4 rounded bg-yellow-100 border border-yellow-300"></div><span className="text-foreground">Upcoming Rental</span></div>
            <div className="flex items-center gap-2"><div className="w-4 h-4 rounded bg-blue-100 border border-blue-300"></div><span className="text-foreground">Past Rental</span></div>
          </div>

          {isLoading ? (
            <div className="text-center py-8 text-muted-foreground"><Loader2 className="animate-spin inline mr-2"/> Loading calendar...</div>
          ) : (
            <>
              <div className="grid grid-cols-7 gap-2 mb-6">
                {["Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"].map((day) => (
                  <div key={day} className="text-center font-medium text-muted-foreground text-sm py-2">{day}</div>
                ))}

                {days.map((day, idx) => {
                  if (!day) return <div key={`empty-${idx}`} className="aspect-square" />

                  const status = getDateStatus(day)
                  
                  return (
                    <div
                      key={idx}
                      className={`aspect-square rounded border-2 flex items-center justify-center text-sm font-medium cursor-default transition-all ${colorClasses[status.type as string] || 'bg-gray-100'}`}
                      title={status.rental ? `${status.rental.renterName} (${status.rental.status})` : (status.type === 'available' ? 'Available' : 'Unavailable')}
                    >
                      {day}
                    </div>
                  )
                })}
              </div>
            </>
          )}

          <div className="border-t border-border pt-6">
            <h4 className="font-bold text-foreground mb-4">Scheduled Rentals</h4>
            {localRentals.length === 0 ? (
              <p className="text-muted-foreground text-sm italic">No bookings found for this item.</p>
            ) : (
              <div className="space-y-3">
                {localRentals.map((rental) => (
                  <div key={rental.id} className="bg-muted p-4 rounded-lg">
                    <div className="flex items-start justify-between mb-2">
                      <div>
                        <p className="font-medium text-foreground">{rental.renterName}</p>
                        <p className="text-sm text-muted-foreground">{rental.renterEmail}</p>
                      </div>
                      <span className={`px-3 py-1 rounded-full text-xs font-medium uppercase ${
                          ['CONFIRMED', 'ACTIVE', 'READY_FOR_PICKUP'].includes(rental.status) ? "bg-green-100 text-green-800" : 
                          rental.status === 'RETURNED' || rental.status === 'COMPLETED' ? "bg-blue-100 text-blue-800" :
                          "bg-orange-100 text-orange-800"
                        }`}>
                        {rental.status}
                      </span>
                    </div>
                    <div className="flex items-center justify-between text-sm">
                      <span className="text-muted-foreground">
                        {rental.startDate.toLocaleDateString()} - {rental.endDate.toLocaleDateString()}
                      </span>
                      <span className="font-bold text-primary">€{rental.totalPrice.toFixed(2)}</span>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  )
}
