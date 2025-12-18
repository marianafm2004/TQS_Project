"use client"

import { useState, useEffect } from 'react'
import { ChevronLeft, ChevronRight, X, Plus, Trash2, Eraser, Save, Loader2 } from 'lucide-react'
import { format, addMonths, subMonths, startOfMonth, endOfMonth, eachDayOfInterval, areIntervalsOverlapping, addDays, subDays } from 'date-fns'
import { toast } from "sonner"

interface AvailabilityPeriod {
  id?: number
  startDate: string
  endDate: string
}

interface RentalPeriod {
  startDate: string;
  endDate: string;
  status: string;
}

interface AvailabilityManagerProps {
  itemId: string
  itemName: string
  currentPeriods: AvailabilityPeriod[]
  onClose: () => void
  onSave: (periods: AvailabilityPeriod[]) => Promise<void>
}

const API_BASE_URL = `${process.env.NEXT_PUBLIC_API_URL}/api`

export default function AvailabilityManager({
  itemId,
  itemName,
  currentPeriods,
  onClose,
  onSave
}: AvailabilityManagerProps) {
  // Estado local para manipulação antes de salvar
  const [periods, setPeriods] = useState<AvailabilityPeriod[]>(currentPeriods)
  const [rentals, setRentals] = useState<RentalPeriod[]>([])
  
  // Estado do Calendário
  const [currentMonth, setCurrentMonth] = useState(new Date())
  const [editMode, setEditMode] = useState<'add' | 'remove'>('add')
  const [selectionStart, setSelectionStart] = useState<Date | null>(null)
  const [selectionEnd, setSelectionEnd] = useState<Date | null>(null)
  const [isSaving, setIsSaving] = useState(false)

  // Sincronizar se as props mudarem
  useEffect(() => {
    setPeriods(currentPeriods)
    const fetchRentals = async () => {
        const userId = localStorage.getItem('userId')
        if (!userId) return
        try {
            const res = await fetch(`${API_BASE_URL}/rentals/owner`, { headers: { 'X-User-Id': userId } })
            if (res.ok) {
                const data = await res.json()
                const activeRentals = data.filter((r: any) => 
                    String(r.itemId) === String(itemId) && 
                    ['CONFIRMED', 'ACTIVE', 'READY_FOR_PICKUP'].includes(r.status)
                ).map((r: any) => ({ startDate: r.startDate, endDate: r.endDate, status: r.status }))
                setRentals(activeRentals)
            }
        } catch (e) { console.error("Error fetching rentals", e) }
    }
    fetchRentals()
  }, [itemId, currentPeriods])

  // --- HELPERS DE DATA ---
  const normalize = (d: Date | string) => {
    const date = new Date(d); date.setHours(0, 0, 0, 0); return date
  }

  // Verifica se uma data está num período (para pintar de verde)
  const isDateInPeriod = (date: Date) => {
    const d = normalize(date)
    return periods.some(p => d >= normalize(p.startDate) && d <= normalize(p.endDate))
  }

  // Verifica se uma data está alugada (para pintar de azul e bloquear)
  const isDateRented = (date: Date) => {
    const d = normalize(date)
    return rentals.some(r => d >= normalize(r.startDate) && d <= normalize(r.endDate))
  }

  // Verifica se uma data está selecionada (para pintar de azul/vermelho)
  const isDateSelected = (date: Date) => {
    if (!selectionStart) return false
    const d = normalize(date)
    const start = normalize(selectionStart)
    if (!selectionEnd) return d.getTime() === start.getTime()
    
    const end = normalize(selectionEnd)
    const rangeStart = start < end ? start : end
    const rangeEnd = start < end ? end : start
    return d >= rangeStart && d <= rangeEnd
  }

  // Gestão de cliques
  const handleDateClick = (date: Date) => {
    const d = normalize(date)
    const today = normalize(new Date())
    if (d < today) return
    if (isDateRented(d)) { toast.error("Data com aluguer ativo."); return }

    if (editMode === 'remove' && !isDateInPeriod(d)) return

    if (!selectionStart || (selectionStart && selectionEnd)) {
      setSelectionStart(d)
      setSelectionEnd(null)
    } else {
      setSelectionEnd(d)
    }
  }

  // --- LÓGICA CORE: ADICIONAR E REMOVER ---
  const handleApplySelection = () => {
    if (!selectionStart) return

    // 1. Ordenar seleção
    const d1 = normalize(selectionStart)
    const d2 = normalize(selectionEnd || selectionStart)
    const start = d1 < d2 ? d1 : d2
    const end = d1 < d2 ? d2 : d1
    
    const range = { start, end }
    let newPeriods: AvailabilityPeriod[] = []

    if (editMode === 'add') {
        newPeriods = [...periods, { startDate: format(start, 'yyyy-MM-dd'), endDate: format(end, 'yyyy-MM-dd') }]
    } else {
        // REMOVE LOGIC: O algoritmo de "Corte"
        periods.forEach(p => {
            const pStart = normalize(p.startDate); const pEnd = normalize(p.endDate)
            const pRange = { start: pStart, end: pEnd }

            if (!areIntervalsOverlapping(pRange, range)) { newPeriods.push(p); return }

            // Validar se estamos a tentar apagar um aluguer (Segurança Extra)
            const overlapWithRental = rentals.some(r => 
                areIntervalsOverlapping(range, { start: normalize(r.startDate), end: normalize(r.endDate) })
            )
            if (overlapWithRental) { 
                toast.error("Não pode remover datas com alugueres ativos!")
                newPeriods.push(p); 
                return 
            }

            // Lógica de Corte
            if (start <= pStart && end >= pEnd) return // Remove tudo
            if (start > pStart && end < pEnd) { // Corta meio
                newPeriods.push({ startDate: format(pStart, 'yyyy-MM-dd'), endDate: format(subDays(start, 1), 'yyyy-MM-dd') })
                newPeriods.push({ startDate: format(addDays(end, 1), 'yyyy-MM-dd'), endDate: format(pEnd, 'yyyy-MM-dd') })
                return
            }
            if (start <= pStart && end < pEnd) { // Corta início
                newPeriods.push({ startDate: format(addDays(end, 1), 'yyyy-MM-dd'), endDate: format(pEnd, 'yyyy-MM-dd') })
                return
            }
            if (start > pStart && end >= pEnd) { // Corta fim
                newPeriods.push({ startDate: format(pStart, 'yyyy-MM-dd'), endDate: format(subDays(start, 1), 'yyyy-MM-dd') })
                return
            }
        })
    }

    setPeriods(newPeriods)
    setSelectionStart(null)
    setSelectionEnd(null)
    toast.success(editMode === 'add' ? "Dates added to list" : "Dates removed from list")
  }

  const handleRemoveItem = (index: number) => {
    // Validar se o período a remover tem alugueres
    const p = periods[index]
    const pStart = normalize(p.startDate)
    const pEnd = normalize(p.endDate)
    const hasRental = rentals.some(r => areIntervalsOverlapping({start: pStart, end: pEnd}, {start: normalize(r.startDate), end: normalize(r.endDate)}))
    if (hasRental) { toast.error("Period contains active rentals."); return }
    setPeriods(periods.filter((_, i) => i !== index))
  }

  // --- SAVE FINAL ---
  const handleSave = async () => {
    setIsSaving(true)
    try {
        await onSave(periods) // Envia a lista final correta para o backend substituir
        toast.success("Availability saved successfully!")
        onClose()
    } catch (e) {
        toast.error("Error saving availability")
    } finally {
        setIsSaving(false)
    }
  }

  // --- RENDER ---
  const monthStart = startOfMonth(currentMonth)
  const days = eachDayOfInterval({ start: monthStart, end: endOfMonth(currentMonth) })
  const emptyDays = Array(monthStart.getDay()).fill(null)

  return (
    <div className="fixed inset-0 bg-background/80 backdrop-blur-sm flex items-center justify-center z-[99999] p-4 animate-in fade-in duration-200">
      <div className="bg-card border border-border rounded-xl shadow-2xl max-w-4xl w-full max-h-[90vh] overflow-y-auto flex flex-col">
        
        {/* Header */}
        <div className="flex items-center justify-between p-6 border-b border-border sticky top-0 bg-card z-10">
          <div>
            <h2 className="text-2xl font-bold text-foreground">Manage Availability</h2>
            <p className="text-muted-foreground mt-1 text-sm">{itemName}</p>
          </div>
          <button onClick={onClose} className="p-2 hover:bg-muted rounded-full transition-colors"><X size={20}/></button>
        </div>

        <div className="p-6 space-y-6">
          
          {/* Controls (Add/Remove) */}
          <div className="flex gap-2 bg-muted p-1 rounded-lg">
             <button onClick={()=>{setEditMode('add'); setSelectionStart(null); setSelectionEnd(null)}} className={`flex-1 py-2 rounded-md font-medium text-sm flex items-center justify-center gap-2 transition-all ${editMode==='add' ? 'bg-background shadow text-primary' : 'text-muted-foreground'}`}>
                <Plus size={16}/> Add Available Dates
             </button>
             <button onClick={()=>{setEditMode('remove'); setSelectionStart(null); setSelectionEnd(null)}} className={`flex-1 py-2 rounded-md font-medium text-sm flex items-center justify-center gap-2 transition-all ${editMode==='remove' ? 'bg-background shadow text-destructive' : 'text-muted-foreground'}`}>
                <Eraser size={16}/> Remove Dates
             </button>
          </div>
          
          {/* --- LISTA DE ALTERAÇÕES PENDENTES (MOVIDA PARA CIMA E LIMPA) --- */}
          <div>
             <h3 className="text-sm font-bold text-muted-foreground uppercase mb-3">Pending Changes ({periods.length})</h3>
             <div className="space-y-2 max-h-40 overflow-y-auto pr-2">
                {periods.map((p, i) => (
                    <div key={i} className="flex justify-between items-center p-3 bg-muted/30 border border-border rounded text-sm transition-shadow hover:shadow-sm">
                        <div className="flex items-center gap-2 font-medium text-foreground">
                            <div className="w-2 h-2 rounded-full bg-green-500"/>
                            <span>
                                {format(new Date(p.startDate), 'dd MMM')} - {format(new Date(p.endDate), 'dd MMM')}
                            </span>
                        </div>
                        <button 
                            onClick={(e) => {
                                e.stopPropagation();
                                handleRemoveItem(i);
                            }} 
                            className="p-1 text-muted-foreground hover:text-destructive transition-colors"
                            aria-label="Remove period"
                        >
                            <Trash2 size={14}/>
                        </button>
                    </div>
                ))}
             </div>
          </div>
          {/* --- FIM DA LISTA MOVIDA --- */}

          {/* Calendar */}
          <div className="border border-border rounded-lg p-6 bg-card">
             <div className="flex justify-between items-center mb-6">
                <button onClick={()=>setCurrentMonth(subMonths(currentMonth,1))} className="p-1 hover:bg-muted rounded"><ChevronLeft/></button>
                <span className="font-bold text-lg capitalize">{format(currentMonth, 'MMMM yyyy')}</span>
                <button onClick={()=>setCurrentMonth(addMonths(currentMonth,1))} className="p-1 hover:bg-muted rounded"><ChevronRight/></button>
             </div>

             <div className="grid grid-cols-7 gap-2 mb-2 text-center text-xs font-bold text-muted-foreground uppercase">
                {['S','M','T','W','T','F','S'].map(d=><div key={d}>{d}</div>)}
             </div>

             <div className="grid grid-cols-7 gap-2">
                {emptyDays.map((_,i)=><div key={i}/>)}
                {days.map(date => {
                    const today = normalize(new Date())
                    const isPast = normalize(date) < today
                    const selected = isDateSelected(date)
                    const inPeriod = isDateInPeriod(date)
                    const isRented = isDateRented(date)
                    
                    let style = "hover:bg-muted cursor-pointer border-transparent"
                    if (isPast) style = "text-muted-foreground/30 cursor-not-allowed"
                    else if (isRented) style = "bg-blue-100 text-blue-800 border-blue-200 cursor-not-allowed" // RENTED (Blue)
                    else if (selected) style = editMode === 'add' ? "bg-primary text-primary-foreground shadow-md" : "bg-destructive text-destructive-foreground shadow-md"
                    else if (inPeriod) style = "bg-green-500/10 text-green-700 border-green-500/20" // Available (Green)

                    return (
                        <button key={date.toString()} onClick={()=>!isPast && handleDateClick(date)} disabled={isPast} className={`aspect-square rounded-md border flex items-center justify-center text-sm font-medium transition-all ${style}`}>
                            {date.getDate()}
                        </button>
                    )
                })}
             </div>

             {/* Legenda (Reintroduzida) */}
             <div className="mt-4 flex gap-4 text-xs justify-center pt-2 border-t border-border">
                <div className="flex items-center gap-1"><div className="w-3 h-3 bg-green-500/20 border border-green-500/30 rounded"/> Available</div>
                <div className="flex items-center gap-1"><div className="w-3 h-3 bg-blue-100 border border-blue-200 rounded"/> Booked</div>
                <div className="flex items-center gap-1"><div className="w-3 h-3 bg-muted border border-transparent rounded"/> Unavailable</div>
             </div>

             {/* Action Bar (Reintroduzida dentro do Calendário) */}
             {selectionStart && (
                <div className={`mt-4 p-4 rounded-lg flex justify-between items-center animate-in slide-in-from-top-2 border ${editMode==='add'?'bg-primary/5 border-primary/20':'bg-destructive/5 border-destructive/20'}`}>
                    <div className="text-sm">
                        <span className="font-bold block">Selected Range:</span>
                        {format(selectionStart, 'dd MMM')} {selectionEnd && `- ${format(selectionEnd, 'dd MMM')}`}
                    </div>
                    <button onClick={handleApplySelection} className={`px-4 py-2 rounded-lg text-sm font-bold text-white shadow-sm ${editMode==='add'?'bg-primary hover:opacity-90':'bg-destructive hover:opacity-90'}`}>
                        {editMode==='add' ? 'Confirm Add' : 'Confirm Remove'}
                    </button>
                </div>
             )}
          </div>
          
        </div>
        
        {/* Footer com Botão Save (AGORA OPACO E NO TOPO) */}
        <div className="p-6 border-t border-border bg-card sticky bottom-0 flex justify-end gap-3 z-20 shadow-xl">
            <button onClick={onClose} className="px-6 py-2 border border-border rounded-lg hover:bg-muted font-medium">Cancel</button>
            <button onClick={handleSave} disabled={isSaving} className="px-6 py-2 bg-primary text-primary-foreground rounded-lg font-bold hover:opacity-90 flex items-center gap-2 shadow-sm">
                {isSaving ? <Loader2 className="animate-spin w-4 h-4"/> : <Save size={18}/>} Save Changes
            </button>
        </div>
      </div>
    </div>
  )
}