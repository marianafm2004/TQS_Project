// scout-scouts/projScoutAndScouts/frontend/components/edit-item-modal.tsx

"use client"

import type React from "react"
import { useState, useEffect } from "react"
import { X, Loader2, Trash2, Plus } from "lucide-react"
import Image from "next/image"

// Same category map for consistency
const CATEGORY_MAP: Record<string, number> = {
  "Shelter": 1, "Bags": 2, "Bedding": 3, "Cooking": 4, 
  "Footwear": 5, "Clothing": 6, "Other": 7
}
const CATEGORIES = Object.keys(CATEGORY_MAP)
const CONDITION_OPTIONS = ["New","Good","Fair","Heavily Used"];

interface EditItemModalProps {
  item: any
  onClose: () => void
  onUpdate: (item: any) => void
}

export default function EditItemModal({ item, onClose, onUpdate }: EditItemModalProps) {
  const [formData, setFormData] = useState<any>({})
  // Removido: [initialVisibleState, setInitialVisibleState]
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [errors, setErrors] = useState<Record<string, string>>({})
  const [newImageUrl, setNewImageUrl] = useState("")

  useEffect(() => {
    if (item) {
        // Removido: lógica para 'visible' e 'status'

        setFormData({
            ...item,
            category: item.category || "Other", 
            condition: item.condition || CONDITION_OPTIONS[0],
            imageUrls: Array.isArray(item.imageUrls) && item.imageUrls.length > 0 
                       ? item.imageUrls.filter((url: string) => url && url.trim().length > 0)
                       : (item.image ? [item.image] : []),
            // Nota: O status e visible devem ser lidos/tratados no componente pai
        });
    }
  }, [item])

  const validateForm = () => {
    const newErrors: Record<string, string> = {}
    if (!formData.name?.trim()) newErrors.name = "Item name is required"
    if (!formData.pricePerDay || Number(formData.pricePerDay) <= 0) {
      newErrors.pricePerDay = "Price must be greater than 0"
    }
    if (!formData.condition?.trim()) {
        newErrors.condition = "Condition is required";
    }
    if (!formData.imageUrls || formData.imageUrls.length === 0) {
       newErrors.imageUrls = "At least one image URL is required.";
    }
    setErrors(newErrors)
    return Object.keys(newErrors).length === 0
  }

  const handleAddImage = () => {
    const url = newImageUrl.trim()
    if (url && url.startsWith('http') && !formData.imageUrls.includes(url)) {
      setFormData({ ...formData, imageUrls: [...formData.imageUrls, url] })
      setNewImageUrl("")
    } else if (url && formData.imageUrls.includes(url)) {
      setErrors({ imageUrls: "URL already exists." });
    } else if (url && !url.startsWith('http')) {
      setErrors({ imageUrls: "Invalid URL (must start with http/https)." });
    } else {
      setErrors({});
    }
  }

  const handleRemoveImage = (index: number) => {
    const updatedUrls = formData.imageUrls.filter((_: string, i: number) => i !== index)
    setFormData({ ...formData, imageUrls: updatedUrls })
  }
  
  // Removida a função handleToggleVisibility


  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault()
    if (!validateForm()) return
    setIsSubmitting(true)

    try {
      const userId = localStorage.getItem('userId')
      if (!userId) {
        alert("Session expired. Please login again.")
        return
      }

      const categoryId = CATEGORY_MAP[formData.category] || 7

      // EXECUTAR O PUT (Apenas Metadados)
      const response = await fetch(`${process.env.NEXT_PUBLIC_API_URL}/api/items/${item.id}`, {
        method: 'PUT',
        headers: {
          'Content-Type': 'application/json',
          'X-User-Id': userId
        },
        body: JSON.stringify({
          name: formData.name,
          description: formData.description,
          pricePerDay: Number.parseFloat(formData.pricePerDay),
          // Removido: status: formData.status?.toUpperCase(),
          location: formData.location || '', 
          condition: formData.condition || '',
          categoryId: categoryId,
          // Removido: visible: formData.visible, 
          imageUrls: formData.imageUrls
        }),
      })

      if (!response.ok) {
        throw new Error('Failed to update item metadata')
      }

      const updatedItem = await response.json()
      // Removida a linha que forçava a atualização de updatedItem.visible
      
      onUpdate(updatedItem)
      onClose()

    } catch (error) {
      console.error("Update failed", error)
      setErrors({ form: "Update failed. Please try again." })
    } finally {
      setIsSubmitting(false)
    }
  }

  // Fallback URL para o Next/Image
  const FALLBACK_IMAGE_URL = "/placeholder.svg";

  return (
    <div className="fixed inset-0 bg-black/50 backdrop-blur-sm flex items-center justify-center z-50 p-4" onClick={onClose}>
      <div 
        className="bg-card border border-border rounded-lg max-w-xl w-full shadow-xl max-h-[90vh] overflow-y-auto"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-center justify-between p-6 border-b border-border sticky top-0 bg-card z-10">
          <h2 className="text-2xl font-bold text-foreground">Edit Item</h2>
          <button
            onClick={onClose}
            className="p-2 hover:bg-muted rounded-lg transition-colors"
            aria-label="Close modal"
          >
            <X size={20} />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="p-6 space-y-4">
          
          {/* Item Name */}
          <div>
            <label className="block text-sm font-medium text-foreground mb-2">Item Name</label>
            <input
              type="text"
              value={formData.name || ""}
              onChange={(e) => setFormData({ ...formData, name: e.target.value })}
              className={`w-full px-4 py-2 rounded-lg border ${
                errors.name ? "border-destructive" : "border-border"
              } bg-background text-foreground focus:outline-none focus:ring-2 focus:ring-primary`}
            />
            {errors.name && <p className="text-sm text-destructive mt-1">{errors.name}</p>}
          </div>

          <div className="grid grid-cols-2 gap-4">
            {/* Category */}
            <div>
              <label className="block text-sm font-medium text-foreground mb-2">Category</label>
              <select
                value={formData.category || CATEGORIES[0]}
                onChange={(e) => setFormData({ ...formData, category: e.target.value })}
                className="w-full px-4 py-2 rounded-lg border border-border bg-background text-foreground focus:outline-none focus:ring-2 focus:ring-primary"
              >
                {CATEGORIES.map((cat) => (
                  <option key={cat} value={cat}>
                    {cat}
                  </option>
                ))}
              </select>
            </div>
            
            {/* Condition */}
            <div>
              <label className="block text-sm font-medium text-foreground mb-2">Condition</label>
              <select
                value={formData.condition || ""}
                onChange={(e) => setFormData({ ...formData, condition: e.target.value })}
                className={`w-full px-4 py-2 rounded-lg border ${
                  errors.condition ? "border-destructive" : "border-border"
                } bg-background text-foreground focus:outline-none focus:ring-2 focus:ring-primary`}
              >
                 <option value="" disabled>Select Condition</option>
                 {CONDITION_OPTIONS.map((cond) => (
                    <option key={cond} value={cond}>
                      {cond}
                    </option>
                 ))}
              </select>
              {errors.condition && <p className="text-sm text-destructive mt-1">{errors.condition}</p>}
            </div>
          </div>


          <div className="grid grid-cols-2 gap-4">
            {/* Price Per Day */}
            <div>
              <label className="block text-sm font-medium text-foreground mb-2">Price Per Day (€)</label>
              <input
                type="number"
                value={formData.pricePerDay || ""}
                onChange={(e) => setFormData({ ...formData, pricePerDay: Number.parseFloat(e.target.value) })}
                className={`w-full px-4 py-2 rounded-lg border ${
                  errors.pricePerDay ? "border-destructive" : "border-border"
                } bg-background text-foreground focus:outline-none focus:ring-2 focus:ring-primary`}
                step="0.01"
                min="0"
              />
              {errors.pricePerDay && <p className="text-sm text-destructive mt-1">{errors.pricePerDay}</p>}
            </div>

            {/* Location */}
            <div>
              <label className="block text-sm font-medium text-foreground mb-2">Location (City)</label>
              <input
                type="text"
                value={formData.location || ""}
                onChange={(e) => setFormData({ ...formData, location: e.target.value })}
                className="w-full px-4 py-2 rounded-lg border border-border bg-background text-foreground focus:outline-none focus:ring-2 focus:ring-primary"
                placeholder="Ex: Lisbon, Porto"
              />
            </div>
          </div>
          
          {/* Description */}
          <div>
            <label className="block text-sm font-medium text-foreground mb-2">Description</label>
             <textarea
              value={formData.description || ""}
              onChange={(e) => setFormData({ ...formData, description: e.target.value })}
              className="w-full px-4 py-2 rounded-lg border border-border bg-background text-foreground resize-none focus:outline-none focus:ring-2 focus:ring-primary"
              rows={3}
              placeholder="Detailed description of the item."
            />
          </div>

          {/* Galeria de Imagens */}
          <div className="space-y-3">
            <label className="block text-sm font-medium text-foreground">Item Photos ({formData.imageUrls?.length || 0})</label>
            
            {/* Lista de Miniaturas */}
            <div className="flex flex-wrap gap-3 p-3 border border-border rounded-lg bg-muted/20 min-h-[100px] items-start">
              
              {formData.imageUrls && formData.imageUrls.map((url: string, index: number) => (
                <div 
                  key={index} 
                  className={`relative w-20 h-20 rounded-lg overflow-hidden border-2 ${
                    index === 0 ? 'border-primary' : 'border-border'
                  } group transition-all duration-150 shadow-sm flex-shrink-0`}
                >
                  <Image 
                    src={url && url.trim().length > 0 ? url : FALLBACK_IMAGE_URL} 
                    alt={`Item Photo ${index + 1}`} 
                    layout="fill" 
                    objectFit="cover" 
                    onError={(e) => { (e.target as HTMLImageElement).src = FALLBACK_IMAGE_URL }}
                  />
                  {/* Badge para Imagem Principal */}
                  {index === 0 && (
                    <span className="absolute top-0 left-0 bg-primary text-primary-foreground text-[8px] font-bold px-1 py-0.5 rounded-br-md z-10">MAIN</span>
                  )}
                  
                  {/* Botão de Remoção (X/Caixote do Lixo) */}
                  <button
                    type="button"
                    onClick={() => handleRemoveImage(index)}
                    className="absolute inset-0 flex items-center justify-center bg-black/50 text-white opacity-0 group-hover:opacity-100 transition-opacity z-20"
                    aria-label="Remove image"
                  >
                    <Trash2 size={16} />
                  </button>
                </div>
              ))}

              {/* Placeholder para Lista Vazia */}
              {formData.imageUrls?.length === 0 && (
                 <div className="text-muted-foreground text-center text-sm w-full py-4">
                   No images uploaded yet. Add URLs below.
                 </div>
              )}
            </div>
             {errors.imageUrls && <p className="text-sm text-destructive mt-1">{errors.imageUrls}</p>}

            {/* Input para Adicionar Nova URL */}
            <div className="flex gap-2">
                <input
                    type="url"
                    value={newImageUrl}
                    onChange={(e) => {setNewImageUrl(e.target.value); setErrors({});}} 
                    onKeyDown={(e) => { if (e.key === 'Enter') { e.preventDefault(); handleAddImage(); } }}
                    className="flex-1 px-4 py-2 rounded-lg border border-border bg-background text-foreground focus:outline-none focus:ring-2 focus:ring-primary text-sm"
                    placeholder="Paste new image URL here (e.g., https://example.com/photo.jpg)"
                />
                <button
                    type="button"
                    onClick={handleAddImage}
                    className="p-2.5 bg-primary text-primary-foreground rounded-lg hover:opacity-90 transition-opacity flex items-center gap-1"
                    disabled={!newImageUrl.trim()}
                >
                    <Plus size={18} />
                </button>
            </div>
          </div>
          {/* Fim da Galeria de Imagens */}

          {/* O bloco Status and Visibility Checkboxes FOI REMOVIDO */}


          {errors.form && <div className="text-destructive text-sm text-center">{errors.form}</div>}

          <div className="flex gap-3 pt-4">
            <button
              type="button"
              onClick={onClose}
              className="flex-1 py-2 px-4 rounded-lg border border-border text-foreground font-medium hover:bg-muted transition-colors"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={isSubmitting}
              className="flex-1 py-2 px-4 rounded-lg bg-primary text-primary-foreground font-medium hover:opacity-90 transition-opacity disabled:opacity-50 flex items-center justify-center gap-2"
            >
              {isSubmitting ? <><Loader2 size={18} className="animate-spin" /> Saving...</> : "Save Changes"}
            </button>
          </div>
        </form>
      </div>
    </div>
  )
}