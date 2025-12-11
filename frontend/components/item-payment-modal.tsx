"use client"

import { useState } from "react"
import { X, MapPin, CheckCircle, Loader, ChevronLeft, ChevronRight } from "lucide-react"

interface ItemPaymentModalProps {
  item: {
    id: string
    name: string
    price: number
    location: string
    availability: "available" | "partially_available" | "unavailable"
    owner: string
    rating: number
  }
  onClose: () => void
  onConfirm?: (dates: { startDate: string; endDate: string }) => void
}

const SAMPLE_RENTALS = [
  { startDate: new Date(2025, 11, 5), endDate: new Date(2025, 11, 8) },
  { startDate: new Date(2025, 11, 15), endDate: new Date(2025, 11, 18) },
]

export default function ItemPaymentModal({ item, onClose, onConfirm }: ItemPaymentModalProps) {
  const [startDate, setStartDate] = useState("")
  const [endDate, setEndDate] = useState("")
  const [isProcessing, setIsProcessing] = useState(false)
  const [paymentStep, setPaymentStep] = useState<"dates" | "payment" | "success">("dates")
  const [currentMonth, setCurrentMonth] = useState(new Date())

  const availabilityColor = {
    available: "text-accent bg-accent/20",
    partially_available: "text-primary bg-primary/20",
    unavailable: "text-destructive bg-destructive/20",
  }

  const availabilityLabel = {
    available: "Available",
    partially_available: "Limited Availability",
    unavailable: "Currently Unavailable",
  }

  const calculateDays = () => {
    if (!startDate || !endDate) return 0
    const start = new Date(startDate)
    const end = new Date(endDate)
    return Math.ceil((end.getTime() - start.getTime()) / (1000 * 60 * 60 * 24))
  }

  const totalCost = calculateDays() * item.price

  const handlePayment = async () => {
    setIsProcessing(true)
    // Simulate payment processing
    await new Promise((resolve) => setTimeout(resolve, 2000))
    setIsProcessing(false)
    setPaymentStep("success")
    if (onConfirm) {
      onConfirm({ startDate, endDate })
    }
  }

  const getDaysInMonth = (date: Date) => {
    return new Date(date.getFullYear(), date.getMonth() + 1, 0).getDate()
  }

  const getFirstDayOfMonth = (date: Date) => {
    return new Date(date.getFullYear(), date.getMonth(), 1).getDay()
  }

  const isDateBooked = (day: number) => {
    const checkDate = new Date(currentMonth.getFullYear(), currentMonth.getMonth(), day)
    return SAMPLE_RENTALS.some((rental) => {
      const start = new Date(rental.startDate)
      const end = new Date(rental.endDate)
      return checkDate >= start && checkDate <= end
    })
  }

  const monthDays = getDaysInMonth(currentMonth)
  const firstDay = getFirstDayOfMonth(currentMonth)
  const days: (number | null)[] = Array(firstDay).fill(null)
  for (let i = 1; i <= monthDays; i++) {
    days.push(i)
  }

  const prevMonth = () => {
    setCurrentMonth(new Date(currentMonth.getFullYear(), currentMonth.getMonth() - 1))
  }

  const nextMonth = () => {
    setCurrentMonth(new Date(currentMonth.getFullYear(), currentMonth.getMonth() + 1))
  }

  const monthName = currentMonth.toLocaleString("default", { month: "long", year: "numeric" })

  return (
    <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4">
      <div className="bg-card dark:bg-card rounded-lg shadow-xl max-w-2xl w-full max-h-[90vh] overflow-y-auto border border-border">
        {/* Header */}
        <div className="bg-primary text-primary-foreground p-6 flex items-center justify-between sticky top-0">
          <h2 className="text-2xl font-bold">
            {paymentStep === "dates"
              ? "Select Rental Dates"
              : paymentStep === "payment"
                ? "Confirm Payment"
                : "Booking Confirmed"}
          </h2>
          <button
            onClick={onClose}
            className="p-2 hover:bg-primary-foreground/20 rounded-lg transition-colors"
            aria-label="Close payment modal"
          >
            <X size={24} />
          </button>
        </div>

        {/* Content */}
        <div className="p-6 space-y-6">
          {/* Item Info */}
          <div className="bg-card border border-border rounded-lg p-4">
            <h3 className="font-bold text-foreground mb-1">{item.name}</h3>
            <p className="text-sm text-muted-foreground mb-3">{item.owner}</p>

            {/* Availability Status */}
            <div className="flex items-center gap-2 mb-3 pb-3 border-b border-border">
              <CheckCircle size={16} className={availabilityColor[item.availability]} />
              <span className={`text-sm font-medium ${availabilityColor[item.availability]}`}>
                {availabilityLabel[item.availability]}
              </span>
            </div>

            {/* Location */}
            <div className="flex items-center gap-2 text-sm text-muted-foreground">
              <MapPin size={16} />
              {item.location}
            </div>
          </div>

          {paymentStep === "dates" && (
            <div className="space-y-4">
              {/* Calendar Header */}
              <div className="flex items-center justify-between mb-4">
                <button onClick={prevMonth} className="p-2 hover:bg-muted rounded-lg transition-colors">
                  <ChevronLeft size={20} />
                </button>
                <h3 className="text-lg font-bold text-foreground">{monthName}</h3>
                <button onClick={nextMonth} className="p-2 hover:bg-muted rounded-lg transition-colors">
                  <ChevronRight size={20} />
                </button>
              </div>

              {/* Legend */}
              <div className="grid grid-cols-2 gap-3 text-sm mb-4">
                <div className="flex items-center gap-2">
                  <div className="w-4 h-4 rounded bg-green-100 border border-green-300"></div>
                  <span>Available</span>
                </div>
                <div className="flex items-center gap-2">
                  <div className="w-4 h-4 rounded bg-red-100 border border-red-300"></div>
                  <span>Booked</span>
                </div>
              </div>

              {/* Calendar Grid */}
              <div className="grid grid-cols-7 gap-2 mb-6 bg-card p-4 rounded-lg border border-border">
                {["Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"].map((day) => (
                  <div key={day} className="text-center font-medium text-muted-foreground text-xs py-2">
                    {day}
                  </div>
                ))}

                {days.map((day, idx) => {
                  const isBooked = day ? isDateBooked(day) : false
                  const dateStr = day
                    ? `${currentMonth.getFullYear()}-${String(currentMonth.getMonth() + 1).padStart(2, "0")}-${String(day).padStart(2, "0")}`
                    : ""

                  return (
                    <button
                      key={idx}
                      onClick={() => {
                        if (day && !isBooked) {
                          if (!startDate) {
                            setStartDate(dateStr)
                          } else if (!endDate && dateStr >= startDate) {
                            setEndDate(dateStr)
                          } else {
                            setStartDate(dateStr)
                            setEndDate("")
                          }
                        }
                      }}
                      disabled={!day || isBooked}
                      className={`aspect-square rounded flex items-center justify-center text-sm font-medium transition-all ${
                        !day
                          ? "bg-transparent"
                          : isBooked
                            ? "bg-red-100 border border-red-300 text-red-800 cursor-not-allowed"
                            : startDate === dateStr || endDate === dateStr
                              ? "bg-primary text-primary-foreground border border-primary"
                              : startDate && endDate && dateStr > startDate && dateStr < endDate
                                ? "bg-primary/20 border border-primary"
                                : "bg-green-100 border border-green-300 hover:shadow-md cursor-pointer"
                      }`}
                      title={isBooked ? "Booked" : day ? `Available - Click to select` : ""}
                    >
                      {day}
                    </button>
                  )
                })}
              </div>

              {/* Date Display */}
              {(startDate || endDate) && (
                <div className="bg-card border border-border rounded-lg p-4 space-y-2">
                  <div className="text-sm">
                    <span className="text-muted-foreground">Start Date: </span>
                    <span className="font-semibold text-foreground">{startDate || "Not selected"}</span>
                  </div>
                  <div className="text-sm">
                    <span className="text-muted-foreground">End Date: </span>
                    <span className="font-semibold text-foreground">{endDate || "Not selected"}</span>
                  </div>
                  {calculateDays() > 0 && (
                    <div className="text-sm pt-2 border-t border-border">
                      <span className="text-muted-foreground">Duration: </span>
                      <span className="font-semibold text-primary">{calculateDays()} day(s)</span>
                    </div>
                  )}
                </div>
              )}
            </div>
          )}

          {/* Payment Summary */}
          {paymentStep !== "dates" && calculateDays() > 0 && (
            <div className="bg-card border border-border rounded-lg p-4 space-y-2">
              <div className="flex justify-between text-sm">
                <span className="text-muted-foreground">Duration:</span>
                <span className="font-medium text-foreground">{calculateDays()} day(s)</span>
              </div>
              <div className="flex justify-between text-sm">
                <span className="text-muted-foreground">Price per day:</span>
                <span className="font-medium text-foreground">€{item.price}</span>
              </div>
              <div className="border-t border-border pt-2 flex justify-between">
                <span className="font-semibold text-foreground">Total Cost:</span>
                <span className="text-lg font-bold text-primary">€{totalCost}</span>
              </div>
            </div>
          )}

          {/* Payment Form */}
          {paymentStep === "payment" && (
            <div className="space-y-4">
              <div>
                <label className="text-xs font-semibold text-muted-foreground uppercase mb-2 block">Card Number</label>
                <input
                  type="text"
                  placeholder="1234 5678 9012 3456"
                  className="w-full px-4 py-2 border border-border rounded-lg focus:outline-none focus:ring-2 focus:ring-primary"
                />
              </div>
              <div className="grid grid-cols-2 gap-4">
                <div>
                  <label className="text-xs font-semibold text-muted-foreground uppercase mb-2 block">Expiry</label>
                  <input
                    type="text"
                    placeholder="MM/YY"
                    className="w-full px-4 py-2 border border-border rounded-lg focus:outline-none focus:ring-2 focus:ring-primary"
                  />
                </div>
                <div>
                  <label className="text-xs font-semibold text-muted-foreground uppercase mb-2 block">CVC</label>
                  <input
                    type="text"
                    placeholder="123"
                    className="w-full px-4 py-2 border border-border rounded-lg focus:outline-none focus:ring-2 focus:ring-primary"
                  />
                </div>
              </div>
            </div>
          )}

          {/* Success Message */}
          {paymentStep === "success" && (
            <div className="text-center space-y-4">
              <div className="w-16 h-16 bg-accent/20 rounded-full flex items-center justify-center mx-auto">
                <CheckCircle size={32} className="text-accent" />
              </div>
              <div>
                <h3 className="font-bold text-foreground mb-1">Booking Confirmed!</h3>
                <p className="text-sm text-muted-foreground">
                  Your rental is confirmed. A confirmation email will be sent shortly.
                </p>
              </div>
            </div>
          )}

          {/* Buttons */}
          <div className="flex gap-2 pt-4 border-t border-border">
            {paymentStep === "dates" && (
              <>
                <button
                  onClick={onClose}
                  className="flex-1 px-4 py-2 bg-secondary text-foreground rounded-lg hover:bg-secondary/80 transition-colors font-medium"
                >
                  Cancel
                </button>
                <button
                  onClick={() => setPaymentStep("payment")}
                  disabled={!startDate || !endDate || calculateDays() <= 0}
                  className="flex-1 px-4 py-2 bg-primary text-primary-foreground rounded-lg hover:opacity-90 transition-opacity font-medium disabled:opacity-50 disabled:cursor-not-allowed"
                >
                  Continue to Payment
                </button>
              </>
            )}

            {paymentStep === "payment" && (
              <>
                <button
                  onClick={() => setPaymentStep("dates")}
                  className="flex-1 px-4 py-2 bg-secondary text-foreground rounded-lg hover:bg-secondary/80 transition-colors font-medium"
                >
                  Back
                </button>
                <button
                  onClick={handlePayment}
                  disabled={isProcessing}
                  className="flex-1 px-4 py-2 bg-primary text-primary-foreground rounded-lg hover:opacity-90 transition-opacity font-medium disabled:opacity-50 disabled:cursor-not-allowed flex items-center justify-center gap-2"
                >
                  {isProcessing ? (
                    <>
                      <Loader size={18} className="animate-spin" />
                      Processing...
                    </>
                  ) : (
                    `Pay €${totalCost}`
                  )}
                </button>
              </>
            )}

            {paymentStep === "success" && (
              <button
                onClick={onClose}
                className="w-full px-4 py-2 bg-primary text-primary-foreground rounded-lg hover:opacity-90 transition-opacity font-medium"
              >
                Close
              </button>
            )}
          </div>
        </div>
      </div>
    </div>
  )
}
