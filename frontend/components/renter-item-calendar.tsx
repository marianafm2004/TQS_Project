"use client"

import { useState, useEffect, useCallback } from "react"
import { ChevronLeft, ChevronRight, X, Loader2, CreditCard, Lock, Calendar } from "lucide-react"
import { toast } from "sonner"
import { useRouter } from "next/navigation"

interface AvailabilityPeriod {
  startDate: string
  endDate: string
}

interface Rental {
    id: string;
    startDate: Date; 
    endDate: Date;
    status: string;
}

interface RenterItemCalendarProps {
  itemId: string
  itemName: string
  availablePeriods: AvailabilityPeriod[]
  pricePerDay: number
  onClose: () => void
}

type Step = 'calendar' | 'payment' | 'success'

const API_BASE_URL = `${process.env.NEXT_PUBLIC_API_URL}/api`

export default function RenterItemCalendar({ 
  itemId, 
  itemName, 
  availablePeriods = [],
  pricePerDay, 
  onClose 
}: RenterItemCalendarProps) {
  
  const router = useRouter()
  const [step, setStep] = useState<Step>('calendar')
  
  const [currentDate, setCurrentDate] = useState(new Date())
  const [selection, setSelection] = useState<{ start: Date | null; end: Date | null }>({
    start: null,
    end: null
  })

  const [activeRentals, setActiveRentals] = useState<Rental[]>([])
  const [isFetchingRentals, setIsFetchingRentals] = useState(true)

  const [isSubmitting, setIsSubmitting] = useState(false)
  const [cardNumber, setCardNumber] = useState("")
  const [expiry, setExpiry] = useState("")
  const [cvc, setCvc] = useState("")

  // --- FUNÇÕES AUXILIARES DE DATA ---

  const normalizeDate = (d: Date | string) => {
    const date = new Date(d);
    return new Date(date.getFullYear(), date.getMonth(), date.getDate());
  }

  const getDaysInMonth = (date: Date) => new Date(date.getFullYear(), date.getMonth() + 1, 0).getDate()
  const getFirstDayOfMonth = (date: Date) => new Date(date.getFullYear(), date.getMonth(), 1).getDay()

  const isDateBookedByOthers = (checkDate: Date): boolean => {
    const normalizedCheckDate = normalizeDate(checkDate);
    const timeToCheck = normalizedCheckDate.getTime();
    
    return activeRentals.some(rental => {
        return timeToCheck >= rental.startDate.getTime() && timeToCheck <= rental.endDate.getTime();
    });
  }

  const isDateAvailableByOwner = (checkDate: Date): boolean => {
    const normalizedCheckDate = normalizeDate(checkDate);
    const today = normalizeDate(new Date());
    
    if (normalizedCheckDate < today) return false

    if (!availablePeriods || availablePeriods.length === 0) return false;

    return availablePeriods.some(period => {
      const start = normalizeDate(period.startDate);
      const end = normalizeDate(period.endDate);
      return normalizedCheckDate >= start && normalizedCheckDate <= end
    })
  }

  const isDateBlocked = (checkDate: Date) => !isDateAvailableByOwner(checkDate) || isDateBookedByOthers(checkDate);

  const isDateSelected = (checkDate: Date): boolean => {
    if (!selection.start) return false
    const normalizedCheckDate = normalizeDate(checkDate);
    const normalizedStart = normalizeDate(selection.start);

    if (selection.start && !selection.end) return normalizedCheckDate.getTime() === normalizedStart.getTime()
    
    if (selection.start && selection.end) {
        const normalizedEnd = normalizeDate(selection.end);
        const start = normalizedStart < normalizedEnd ? normalizedStart : normalizedEnd;
        const end = normalizedStart > normalizedEnd ? normalizedStart : normalizedEnd;

        return normalizedCheckDate >= start && normalizedCheckDate <= end
    }
    return false
  }
  
  const calculateTotalDays = () => {
    if (!selection.start) return 0;
    if (!selection.end) return 1; 

    const start = normalizeDate(selection.start);
    const end = normalizeDate(selection.end);

    const timeDiff = Math.abs(end.getTime() - start.getTime());
    const days = Math.ceil(timeDiff / (1000 * 60 * 60 * 24));
    
    return days + 1;
  }
  
// Dentro de RenterItemCalendar.tsx

// Fetch Active Rentals
const fetchActiveRentals = useCallback(async () => {
  const userId = localStorage.getItem('userId');
  if (!userId) { setIsFetchingRentals(false); return; }

  // CRITICAL FIX: Mudança do endpoint para buscar reservas ativas pelo ITEM ID
  try {
      const res = await fetch(`${API_BASE_URL}/rentals/item/${itemId}/active`, {
          headers: { 'X-User-Id': userId } // Mantemos o header para autenticação
      });
      
      if (res.ok) {
          const data = await res.json();
          
          // Filtramos apenas por status relevante. Não é necessário filtrar por itemId se a API já fizer isso.
          const itemRentals: Rental[] = data.filter((r: any) => 
              ['CONFIRMED', 'ACTIVE', 'READY_FOR_PICKUP'].includes(r.status)
          ).map((r: any) => ({
              id: String(r.id),
              // Usamos normalizeDate para garantir que as datas são comparáveis
              startDate: normalizeDate(r.startDate), 
              endDate: normalizeDate(r.endDate),
              status: r.status
          }));
          setActiveRentals(itemRentals);
      } else {
          console.error(`Failed to fetch active rentals for item ${itemId}. Status: ${res.status}`);
      }
  } catch (e) {
      console.error("Error fetching active rentals:", e);
  } finally {
      setIsFetchingRentals(false);
  }
}, [itemId])

  useEffect(() => {
    fetchActiveRentals();
  }, [fetchActiveRentals])
  
  // --- LÓGICA DE CLIQUE E SUBMISSÃO ---
  
  const handleDateClick = (day: number) => {
    const clickedDate = new Date(currentDate.getFullYear(), currentDate.getMonth(), day)
    const normalizedClickedDate = normalizeDate(clickedDate);
    
    if (isDateBlocked(normalizedClickedDate)) return

    if (!selection.start || (selection.start && selection.end)) {
      setSelection({ start: normalizedClickedDate, end: null })
    } else {
      const normalizedStart = normalizeDate(selection.start);
      
      if (normalizedClickedDate.getTime() === normalizedStart.getTime() || normalizedClickedDate < normalizedStart) {
        setSelection({ start: normalizedClickedDate, end: null })
      } else {
        let hasBlocked = false
        const test = new Date(normalizedStart)
        while(test <= normalizedClickedDate) {
            if (isDateBlocked(test)) { hasBlocked = true; break; }
            test.setDate(test.getDate() + 1)
        }
        
        if (hasBlocked) {
            toast.error("Selection includes unavailable dates.")
            setSelection({ start: normalizedClickedDate, end: null }) 
        } else {
            setSelection({ ...selection, end: normalizedClickedDate })
        }
      }
    }
  }

  const totalDays = calculateTotalDays();
  const totalPrice = totalDays * pricePerDay
  
  const handleExpiryChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    let value = e.target.value.replace(/\D/g, ''); 
    if (value.length > 2) {
        value = value.substring(0, 2) + '/' + value.substring(2, 4);
    }
    setExpiry(value.substring(0, 5));
  }
  
  const handleCardNumberChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    let value = e.target.value.replace(/\D/g, '');
    setCardNumber(value.substring(0, 16));
  }

 // Dentro de src/main/components/renter-item-calendar.tsx

 const handleConfirmPayment = async () => {
  console.log("--- ATTEMPTING PAYMENT SUBMISSION ---"); // DIAGNÓSTICO
  
  if (totalDays <= 0) {
      console.error("ERROR: Total days is zero or less.");
      toast.error("Please select a valid rental period.");
      return;
  }
  
  // VERIFICAÇÃO DE CARTÃO: Esta é a secção mais provável de falhar e retornar silenciosamente.
  if (cardNumber.length < 16 || expiry.length < 5 || cvc.length < 3) {
      console.error(`VALIDATION FAILED. Card: ${cardNumber.length}/16, Expiry: ${expiry.length}/5, CVC: ${cvc.length}/3.`);
      toast.error("Invalid card details. Check number, expiry (MM/YY), and CVC.");
      return;
  }
  
  const userId = localStorage.getItem("userId")
  if (!userId) {
      console.error("ERROR: User ID missing from localStorage.");
      toast.error("User not authenticated. Please log in again.");
      return;
  }
  
  setIsSubmitting(true)

  try {
      const formatDate = (d: Date) => {
         const offset = d.getTimezoneOffset()
         const d2 = new Date(d.getTime() - (offset*60*1000))
         return d2.toISOString().split('T')[0]
      }
      
      const start = selection.start!;
      const end = selection.end || selection.start!; 
      
      const effectiveStart = start < end ? start : end;
      const effectiveEnd = start > end ? start : end;

      const payload = {
          startDate: formatDate(effectiveStart),
          endDate: formatDate(effectiveEnd),
          itemId: Number(itemId),
          notes: "Instant Booking",
          cardNumber, cardExpiry: expiry, cardCvc: cvc
      }

      console.log("API CALL PAYLOAD:", payload); // DIAGNÓSTICO
      
      const res = await fetch(`${API_BASE_URL}/rentals`, {
          method: 'POST',
          headers: { 'Content-Type': 'application/json', 'X-User-Id': userId },
          body: JSON.stringify(payload)
      })

      if (!res.ok) {
          let errorText = `Booking failed. Server responded with status ${res.status}.`;
          try {
              const errorData = await res.json();
              errorText = errorData.message || errorData.error || errorText;
          } catch (jsonError) {
              errorText = await res.text();
          }
          throw new Error(errorText);
      }
      
      setStep('success')
      toast.success("Booking successfully paid and confirmed!");

  } catch (e: any) {
      console.error("PAYMENT PROCESSING ERROR:", e);
      toast.error(e.message || "An unknown error occurred during processing.");
  } finally {
      setIsSubmitting(false)
  }
}
  // --- RENDER ---
  const getDaysInMonthRender = () => {
    const monthDays = getDaysInMonth(currentDate)
    const firstDay = getFirstDayOfMonth(currentDate)
    const days = Array(firstDay).fill(null)
    for (let i = 1; i <= monthDays; i++) days.push(i)
    return days;
  }
  
  const daysToRender = getDaysInMonthRender();
  
  const prevMonth = () => setCurrentDate(new Date(currentDate.getFullYear(), currentDate.getMonth() - 1))
  const nextMonth = () => setCurrentDate(new Date(currentDate.getFullYear(), currentDate.getMonth() + 1))
  const monthName = currentDate.toLocaleString("default", { month: "long", year: "numeric" })

  return (
    <div className="fixed inset-0 bg-black/60 backdrop-blur-sm flex items-center justify-center z-[9999] p-4 animate-in fade-in duration-200">
      <div className="bg-card text-foreground rounded-xl shadow-2xl max-w-md w-full overflow-hidden flex flex-col max-h-[90vh]">
        
        {/* Header */}
        <div className="p-5 border-b border-border bg-background flex justify-between items-center">
            <div>
                <h2 className="text-lg font-bold truncate max-w-[250px]">{itemName}</h2>
                <p className="text-sm text-muted-foreground">€{pricePerDay}/day</p>
            </div>
            <button onClick={onClose} className="p-2 hover:bg-muted rounded-full transition-colors"><X size={20}/></button>
        </div>

        <div className="overflow-y-auto p-6">
            
            {/* SUCCESS */}
            {step === 'success' && (
                <div className="text-center py-8">
                    <div className="w-16 h-16 bg-primary/10 rounded-full flex items-center justify-center mx-auto mb-4">
                        <Lock className="w-8 h-8 text-primary" />
                    </div>
                    <h3 className="text-2xl font-bold mb-2">Booking Confirmed!</h3>
                    <p className="text-muted-foreground mb-6">The rental has been paid for and the owner notified.</p>
                    <button onClick={() => router.push("/rentals/my-rentals")} className="w-full bg-primary text-primary-foreground py-3 rounded-lg font-bold hover:opacity-90 transition">
                        View My Rentals
                    </button>
                </div>
            )}

            {/* PAYMENT */}
            {step === 'payment' && (
                <div className="space-y-4">
                    <div className="bg-muted p-4 rounded-lg border border-border text-sm mb-4">
                        <div className="flex justify-between mb-1"><span>Dates:</span> <span className="font-medium">{selection.start?.toLocaleDateString()} - {selection.end?.toLocaleDateString()}</span></div>
                        <div className="flex justify-between pt-2 border-t border-border mt-2 text-base"><span>Total:</span> <span className="font-bold text-primary">€{totalPrice.toFixed(2)}</span></div>
                    </div>
                    
                    <div className="space-y-3">
                        {/* Card Number */}
                        <input type="text" className="w-full border border-border p-3 rounded-lg focus:ring-2 focus:ring-primary outline-none bg-background" placeholder="Card Number" value={cardNumber} onChange={handleCardNumberChange} maxLength={16} inputMode="numeric" />
                        <div className="grid grid-cols-2 gap-3">
                            {/* Expiry */}
                            <input type="text" className="border border-border p-3 rounded-lg focus:ring-2 focus:ring-primary outline-none bg-background" placeholder="MM/YY" value={expiry} onChange={handleExpiryChange} maxLength={5} inputMode="numeric" />
                            {/* CVC */}
                            <input type="text" className="border border-border p-3 rounded-lg focus:ring-2 focus:ring-primary outline-none bg-background" placeholder="CVC" value={cvc} onChange={e=>setCvc(e.target.value)} maxLength={4} inputMode="numeric" />
                        </div>
                    </div>
                    
                    <div className="flex gap-3 mt-6">
                        <button onClick={() => setStep('calendar')} className="flex-1 py-3 border border-border rounded-lg hover:bg-muted font-medium">Back to Calendar</button>
                        <button onClick={handleConfirmPayment} disabled={isSubmitting || totalDays <= 0} className="flex-1 py-3 bg-primary text-primary-foreground rounded-lg font-bold hover:opacity-90 flex justify-center items-center gap-2 transition-colors disabled:opacity-50">
                            {isSubmitting ? <Loader2 className="animate-spin w-5 h-5" /> : `Pay €${totalPrice.toFixed(2)}`}
                        </button>
                    </div>
                    
                    <div className="text-center text-xs text-muted-foreground flex items-center justify-center gap-1">
                        <Lock size={12}/> Secure Payment via Stripe (Simulated)
                    </div>
                </div>
            )}

            {/* CALENDAR */}
            {step === 'calendar' && (
                <>
                    <div className="flex justify-between mb-6 items-center">
                        <button onClick={prevMonth} className="p-1 hover:bg-muted rounded"><ChevronLeft/></button>
                        <span className="font-bold text-lg capitalize">{monthName}</span>
                        <button onClick={nextMonth} className="p-1 hover:bg-muted rounded"><ChevronRight/></button>
                    </div>

                    <div className="grid grid-cols-7 gap-2 mb-2 text-center text-xs font-bold text-muted-foreground uppercase">
                        {['Sun','Mon','Tue','Wed','Thu','Fri','Sat'].map(d=><div key={d}>{d}</div>)}
                    </div>

                    {isFetchingRentals ? (
                         <div className="text-center py-8"><Loader2 className="animate-spin w-6 h-6 mx-auto text-primary"/></div>
                    ) : (
                        <div className="grid grid-cols-7 gap-2 mb-6">
                            {daysToRender.map((day, idx) => {
                                if(!day) return <div key={idx}/>
                                const d = new Date(currentDate.getFullYear(), currentDate.getMonth(), day)
                                const blocked = isDateBlocked(d)
                                const selected = isDateSelected(d)
                                
                                let cls = "hover:bg-accent/20 border-accent/50 text-foreground cursor-pointer bg-background"
                                if(blocked) cls = "bg-muted text-muted-foreground/50 cursor-not-allowed border-transparent"
                                else if(selected) cls = "bg-primary text-primary-foreground border-primary shadow-md transform scale-105"

                                return (
                                    <div key={idx} onClick={()=>handleDateClick(day)} className={`aspect-square rounded-lg flex items-center justify-center text-sm font-medium border transition-all ${cls}`}>
                                        {day}
                                    </div>
                                )
                            })}
                        </div>
                    )}

                    <div className="flex justify-center gap-4 text-xs text-muted-foreground">
                        <div className="flex items-center gap-1"><div className="w-3 h-3 bg-primary rounded-full"/> Selected</div>
                        <div className="flex items-center gap-1"><div className="w-3 h-3 bg-background border border-accent/50 rounded-full"/> Available</div>
                        <div className="flex items-center gap-1"><div className="w-3 h-3 bg-muted rounded-full"/> Unavailable/Rented</div>
                    </div>


                    <div className="pt-4 border-t border-border mt-6 flex items-center justify-between">
                        <div>
                            <p className="text-xs text-muted-foreground">Days ({totalDays})</p>
                            <p className="text-2xl font-bold text-foreground">€{totalPrice.toFixed(2)}</p>
                        </div>
                        <button 
                            disabled={!selection.start || totalDays <= 0} 
                            onClick={() => setStep('payment')} 
                            className="bg-primary text-primary-foreground px-6 py-3 rounded-lg font-bold hover:opacity-90 disabled:opacity-50 disabled:cursor-not-allowed transition-colors shadow-lg"
                        >
                            Book Now
                        </button>
                    </div>
                </>
            )}
        </div>
      </div>
    </div>
  )
}