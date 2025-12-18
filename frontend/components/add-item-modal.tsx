"use client"

import type React from "react"
import { useState } from "react"
import { X, Plus, Trash2, Image as ImageIcon } from "lucide-react"

// Map categories to Backend IDs
const CATEGORY_MAP: Record<string, number> = {
  "Shelter": 1,
  "Bags": 2,
  "Bedding": 3,
  "Cooking": 4,
  "Footwear": 5,
  "Clothing": 6,
  "Other": 7
}

const CATEGORIES = Object.keys(CATEGORY_MAP)

interface AddItemModalProps {
  isOpen: boolean
  onClose: () => void
  onAdd: (item: any) => void
}

export default function AddItemModal({ isOpen, onClose, onAdd }: AddItemModalProps) {
  const [formData, setFormData] = useState({
    name: "",
    category: CATEGORIES[0],
    pricePerDay: "",
    description: "",
    location: "",
    condition: "Good",
    photoUrlInput: "",
    photos: [] as string[],
  })
  
  const [errors, setErrors] = useState<Record<string, string>>({})
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [successMessage, setSuccessMessage] = useState("")

  if (!isOpen) return null

  const validateForm = () => {
    const newErrors: Record<string, string> = {}
    if (!formData.name.trim()) newErrors.name = "Item name is required"
    if (!formData.pricePerDay || Number.parseFloat(formData.pricePerDay) <= 0) {
      newErrors.pricePerDay = "Price must be greater than 0"
    }
    if (!formData.description.trim()) newErrors.description = "Description is required"
    if (!formData.location.trim()) newErrors.location = "Location is required"
    if (formData.photos.length === 0) newErrors.photos = "At least one photo URL is required"
    
    setErrors(newErrors)
    return Object.keys(newErrors).length === 0
  }

  const handleInputChange = (field: string, value: string) => {
    setFormData({ ...formData, [field]: value })
    
    // Clear errors safely
    setErrors((prev) => {
      const newErrors = { ...prev }
      // If there is an error for this specific field, delete it
      if (newErrors[field]) {
        delete newErrors[field]
      }
      // If there is a generic form error, delete it too
      if (newErrors.form) {
        delete newErrors.form
      }
      return newErrors
    })

    // Clear success message
    if (successMessage) {
      setSuccessMessage("")
    }
  }

  const handleAddPhotoUrl = () => {
    if (!formData.photoUrlInput.trim()) {
      setErrors(prev => ({...prev, photos: "Please enter a URL"}))
      return
    }

    // Basic URL validation
    if (!formData.photoUrlInput.startsWith('http')) {
      setErrors(prev => ({...prev, photos: "URL must start with http:// or https://"}))
      return
    }

    setFormData(prev => ({
      ...prev,
      photos: [...prev.photos, formData.photoUrlInput],
      photoUrlInput: "" 
    }))
    
    // Clear photos error when adding photo
    setErrors(prev => {
      const newErrors = {...prev}
      delete newErrors.photos
      return newErrors
    })
  }

  const removePhoto = (index: number) => {
    const newPhotos = formData.photos.filter((_, i) => i !== index)
    
    setFormData((prev) => ({
      ...prev,
      photos: newPhotos,
    }))
    
    // Clear photos error if at least one photo remains, add error if none remain
    setErrors((prev) => {
      const newErrors = {...prev}
      if (newPhotos.length > 0) {
        delete newErrors.photos
      } else {
        newErrors.photos = "At least one photo URL is required"
      }
      return newErrors
    })
  }

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault()
    if (!validateForm()) return

    setIsSubmitting(true)
    setSuccessMessage("")
    setErrors({})

    try {
      const userId = localStorage.getItem('userId')

      if (!userId) {
        setErrors({ form: "You must be logged in to add items." })
        setIsSubmitting(false)
        return
      }

      const categoryId = CATEGORY_MAP[formData.category] || 7

      const payload = {
        name: formData.name.trim(),
        description: formData.description.trim(),
        pricePerDay: Number.parseFloat(formData.pricePerDay),
        categoryId: categoryId,
        location: formData.location.trim(),
        condition: formData.condition,
        imageUrls: formData.photos,
        visible: true
      }

      const response = await fetch(`${process.env.NEXT_PUBLIC_API_URL}/api/items`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'X-User-Id': userId
        },
        body: JSON.stringify(payload),
      })

      let result = null
      const text = await response.text()

      if (text) {
        try {
          result = JSON.parse(text)
        } catch (parseError) {
          console.error('JSON parse error:', parseError)
        }
      }

      if (!response.ok) {
        const errorMsg = result?.message || result?.error || `Server returned ${response.status}: ${response.statusText}`
        throw new Error(errorMsg)
      }

      setSuccessMessage("Item added successfully!")
      onAdd(result || { ...payload, id: Date.now() })
      
      setTimeout(() => {
        setFormData({
          name: "",
          category: CATEGORIES[0],
          pricePerDay: "",
          description: "",
          location: "",
          condition: "Good",
          photoUrlInput: "",
          photos: [],
        })
        setSuccessMessage("")
        setErrors({})
        onClose()
      }, 1000)

    } catch (error) {
      console.error("Error adding item:", error)
      let errorMessage = "Failed to save item. Please try again."
      
      if (error instanceof Error) {
        errorMessage = error.message
      }
      
      if (errorMessage.includes('403')) {
        errorMessage += " - You may not have permission to add items. Please check if you're logged in as an OWNER."
      } else if (errorMessage.includes('401')) {
        errorMessage = "Authentication required. Please log in again."
      }
      
      setErrors({ form: errorMessage })
    } finally {
      setIsSubmitting(false)
    }
  }

  const isFormValid = 
    formData.name.trim() !== "" &&
    formData.pricePerDay !== "" &&
    Number.parseFloat(formData.pricePerDay) > 0 &&
    formData.description.trim() !== "" &&
    formData.location.trim() !== "" &&
    formData.photos.length > 0 &&
    !errors.name &&
    !errors.pricePerDay &&
    !errors.description &&
    !errors.location &&
    !errors.photos

  return (
    <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4">
      <div className="bg-card border border-border rounded-lg max-w-md w-full shadow-xl max-h-[90vh] overflow-y-auto">
        <div className="flex items-center justify-between p-6 border-b border-border sticky top-0 bg-card z-10">
          <h2 className="text-2xl font-bold text-foreground">Add New Item</h2>
          <button
            onClick={onClose}
            className="p-2 hover:bg-muted rounded-lg transition-colors"
            aria-label="Close modal"
          >
            <X size={20} />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="p-6 space-y-4">
          {successMessage && (
            <div className="p-3 rounded-lg bg-accent/20 text-accent border border-accent/30 text-sm font-medium">
              ✓ {successMessage}
            </div>
          )}

          {errors.form && (
            <div className="p-3 bg-destructive/10 text-destructive border border-destructive/20 text-sm rounded-lg">
              ✕ {errors.form}
            </div>
          )}

          <div>
            <label className="block text-sm font-medium text-foreground mb-2">Item Name</label>
            <input
              type="text"
              value={formData.name}
              onChange={(e) => handleInputChange('name', e.target.value)}
              disabled={isSubmitting}
              className={`w-full px-4 py-2 rounded-lg border ${
                errors.name ? "border-destructive" : "border-border"
              } bg-background text-foreground focus:outline-none focus:ring-2 focus:ring-primary disabled:opacity-50`}
              placeholder="e.g., Camping Tent 4-Person"
            />
            {errors.name && <p className="text-sm text-destructive mt-1">{errors.name}</p>}
          </div>

          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="block text-sm font-medium text-foreground mb-2">Category</label>
              <select
                value={formData.category}
                onChange={(e) => handleInputChange('category', e.target.value)}
                disabled={isSubmitting}
                className="w-full px-4 py-2 rounded-lg border border-border bg-background text-foreground focus:outline-none focus:ring-2 focus:ring-primary disabled:opacity-50"
              >
                {CATEGORIES.map((cat) => (
                  <option key={cat} value={cat}>
                    {cat}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-sm font-medium text-foreground mb-2">Condition</label>
              <select
                value={formData.condition}
                onChange={(e) => handleInputChange('condition', e.target.value)}
                disabled={isSubmitting}
                className="w-full px-4 py-2 rounded-lg border border-border bg-background text-foreground focus:outline-none focus:ring-2 focus:ring-primary disabled:opacity-50"
              >
                <option value="New">New</option>
                <option value="Good">Good</option>
                <option value="Fair">Fair</option>
                <option value="Heavily Used">Heavily Used</option>
              </select>
            </div>
          </div>

          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="block text-sm font-medium text-foreground mb-2">Price Per Day (€)</label>
              <input
                type="number"
                value={formData.pricePerDay}
                onChange={(e) => handleInputChange('pricePerDay', e.target.value)}
                disabled={isSubmitting}
                className={`w-full px-4 py-2 rounded-lg border ${
                  errors.pricePerDay ? "border-destructive" : "border-border"
                } bg-background text-foreground focus:outline-none focus:ring-2 focus:ring-primary disabled:opacity-50`}
                placeholder="0.00"
                step="0.01"
                min="0"
              />
              {errors.pricePerDay && <p className="text-sm text-destructive mt-1">{errors.pricePerDay}</p>}
            </div>
            <div>
              <label className="block text-sm font-medium text-foreground mb-2">Location</label>
              <input
                type="text"
                value={formData.location}
                onChange={(e) => handleInputChange('location', e.target.value)}
                disabled={isSubmitting}
                className={`w-full px-4 py-2 rounded-lg border ${
                  errors.location ? "border-destructive" : "border-border"
                } bg-background text-foreground focus:outline-none focus:ring-2 focus:ring-primary disabled:opacity-50`}
                placeholder="City, District"
              />
              {errors.location && <p className="text-sm text-destructive mt-1">{errors.location}</p>}
            </div>
          </div>

          <div>
            <label className="block text-sm font-medium text-foreground mb-2">Description</label>
            <textarea
              value={formData.description}
              onChange={(e) => handleInputChange('description', e.target.value)}
              disabled={isSubmitting}
              className={`w-full px-4 py-2 rounded-lg border ${
                errors.description ? "border-destructive" : "border-border"
              } bg-background text-foreground focus:outline-none focus:ring-2 focus:ring-primary resize-none disabled:opacity-50`}
              placeholder="Describe your item in detail..."
              rows={3}
            />
            {errors.description && <p className="text-sm text-destructive mt-1">{errors.description}</p>}
          </div>

          {/* Photos Section */}
          <div className="p-4 border border-border rounded-lg bg-muted/30">
            <label className="block text-sm font-medium text-foreground mb-2">Item Photos</label>
            <div className="flex gap-2 mb-3">
              <input 
                type="url"
                value={formData.photoUrlInput}
                onChange={(e) => {
                  setFormData({...formData, photoUrlInput: e.target.value})
                  // Clear photo error when user starts typing
                  if (errors.photos && e.target.value.trim()) {
                    setErrors(prev => {
                      const newErrors = {...prev}
                      delete newErrors.photos
                      return newErrors
                    })
                  }
                }}
                onKeyDown={(e) => {
                  if (e.key === 'Enter') {
                    e.preventDefault()
                    handleAddPhotoUrl()
                  }
                }}
                disabled={isSubmitting}
                placeholder="Paste image URL (http://...)"
                className={`flex-1 px-3 py-2 rounded-md border ${
                  errors.photos ? "border-destructive" : "border-border"
                } bg-background text-sm focus:outline-none focus:ring-2 focus:ring-primary disabled:opacity-50`}
              />
              <button 
                type="button" 
                onClick={handleAddPhotoUrl}
                disabled={isSubmitting || !formData.photoUrlInput.trim()}
                className="px-3 py-2 bg-secondary text-secondary-foreground rounded-md hover:bg-secondary/80 flex items-center justify-center disabled:opacity-50 disabled:cursor-not-allowed transition-opacity"
              >
                <Plus size={18} />
              </button>
            </div>
            
            {errors.photos && <p className="text-xs text-destructive mb-2">✕ {errors.photos}</p>}

            {/* Photo List */}
            {formData.photos.length > 0 ? (
               <div className="space-y-2 max-h-32 overflow-y-auto">
                 {formData.photos.map((url, idx) => (
                   <div key={idx} className="flex items-center gap-2 bg-background p-2 rounded border border-border group hover:border-primary/50 transition-colors">
                     <div className="w-8 h-8 bg-muted rounded overflow-hidden flex-shrink-0">
                       <img 
                         src={url} 
                         alt={`Photo ${idx + 1}`}
                         className="w-full h-full object-cover" 
                         onError={(e) => {
                           const target = e.target as HTMLImageElement
                           target.src = 'https://placehold.co/100x100/gray/white?text=Invalid'
                         }} 
                       />
                     </div>
                     <span className="text-xs truncate flex-1 text-foreground">{url}</span>
                     <button 
                       type="button" 
                       onClick={() => removePhoto(idx)} 
                       disabled={isSubmitting}
                       className="text-destructive hover:bg-destructive/10 p-1 rounded disabled:opacity-50 disabled:cursor-not-allowed opacity-0 group-hover:opacity-100 transition-opacity"
                       title="Remove photo"
                     >
                       <Trash2 size={14} />
                     </button>
                   </div>
                 ))}
               </div>
            ) : (
              <div className="text-center text-xs text-muted-foreground py-4 flex flex-col items-center border-2 border-dashed border-border rounded-lg">
                <ImageIcon className="w-10 h-10 mb-2 opacity-30" />
                <p>Add at least one image URL</p>
                <p className="text-[10px] mt-1 opacity-70">Press Enter or click + to add</p>
              </div>
            )}
          </div>

          <div className="flex gap-3 pt-4">
            <button
              type="button"
              onClick={onClose}
              disabled={isSubmitting}
              className="flex-1 py-2 px-4 rounded-lg border border-border text-foreground font-medium hover:bg-muted transition-colors disabled:opacity-50 disabled:cursor-not-allowed"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={isSubmitting || !isFormValid}
              className="flex-1 py-2 px-4 rounded-lg bg-primary text-primary-foreground font-medium hover:opacity-90 transition-opacity disabled:opacity-50 disabled:cursor-not-allowed flex items-center justify-center gap-2"
            >
              {isSubmitting && (
                <span className="inline-block w-4 h-4 border-2 border-primary-foreground border-t-transparent rounded-full animate-spin" />
              )}
              {isSubmitting ? "Adding Item..." : "Add Item"}
            </button>
          </div>
        </form>
      </div>
    </div>
  )
}