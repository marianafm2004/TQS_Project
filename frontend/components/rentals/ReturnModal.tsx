"use client"

import React, { useState, useEffect } from 'react';
import { createPortal } from 'react-dom';
import { Loader2, Undo2, X, Plus, Trash2, Image as ImageIcon } from 'lucide-react';
import { toast } from "sonner";

const API_URL = `${process.env.NEXT_PUBLIC_API_URL}/api/rentals`;

interface ReturnModalProps {
    rentalId: number;
    renterId: number;
    itemName: string;
    onSuccess: (newStatus: string) => void;
    onClose: () => void;
}

export default function ReturnModal({ rentalId, renterId, itemName, onSuccess, onClose }: ReturnModalProps) {
    const [notes, setNotes] = useState('');
    const [photoUrlInput, setPhotoUrlInput] = useState('');
    const [photos, setPhotos] = useState<string[]>([]);
    const [loading, setLoading] = useState(false);
    const [mounted, setMounted] = useState(false);

    useEffect(() => {
        setMounted(true);
        document.body.style.overflow = 'hidden';
        return () => { document.body.style.overflow = 'unset'; };
    }, []);

    const handleAddPhoto = (e?: React.MouseEvent | React.KeyboardEvent) => {
        if (e) e.preventDefault();
        
        if (!photoUrlInput.trim()) {
            toast.error("Please enter an image URL.");
            return;
        }
        if (!photoUrlInput.startsWith('http')) {
            toast.error("URL must start with http:// or https://");
            return;
        }
        setPhotos([...photos, photoUrlInput]);
        setPhotoUrlInput('');
    };

    const handleRemovePhoto = (idx: number) => {
        setPhotos(photos.filter((_, i) => i !== idx));
    };

    const handleSubmit = async () => {
        if (photos.length === 0) {
            toast.error("At least one return proof photo is required.");
            return;
        }
        setLoading(true);
        try {
            const res = await fetch(`${API_URL}/${rentalId}/return`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json', 'X-User-Id': String(renterId) },
                body: JSON.stringify({
                    returnNotes: notes || "Returned at original location.",
                    proofImageUrls: photos
                }),
            });

            if (!res.ok) throw new Error("Return failed");
            
            toast.success("Item returned successfully!");
            onSuccess("RETURNED");
            onClose();
        } catch (err) {
            toast.error("Error processing return.");
        } finally {
            setLoading(false);
        }
    };

    if (!mounted) return null;

    return createPortal(
        <div className="fixed inset-0 bg-background/80 backdrop-blur-sm flex justify-center items-center z-[99999] p-4 animate-in fade-in duration-200">
            <div className="bg-card border border-border p-6 rounded-lg shadow-2xl w-full max-w-md relative">
                <div className="flex justify-between items-center mb-4 border-b border-border pb-3">
                    <h2 className="text-xl font-bold flex gap-2 text-foreground">
                        <Undo2 className="text-primary"/> Return Item
                    </h2>
                    <button onClick={onClose} className="text-muted-foreground hover:text-foreground transition-colors">
                        <X size={20}/>
                    </button>
                </div>
                
                <div className="space-y-4">
                    <div>
                        <label className="text-sm font-medium text-foreground">Return Notes</label>
                        <textarea 
                            className="w-full bg-background border border-input p-2 rounded mt-1 text-foreground focus:ring-2 focus:ring-primary outline-none placeholder:text-muted-foreground" 
                            rows={2} 
                            placeholder="Where did you leave the item?" 
                            value={notes} 
                            onChange={e => setNotes(e.target.value)} 
                        />
                    </div>

                    <div>
                        <label className="text-sm font-medium text-foreground block mb-2">Return Proof Photos</label>
                        <div className="flex gap-2 mb-2">
                            <input 
                                type="text" 
                                className="flex-1 bg-background border border-input p-2 rounded text-sm focus:ring-2 focus:ring-primary outline-none text-foreground placeholder:text-muted-foreground" 
                                placeholder="Paste image URL..." 
                                value={photoUrlInput} 
                                onChange={e => setPhotoUrlInput(e.target.value)} 
                                onKeyDown={(e) => {
                                    if (e.key === 'Enter') {
                                        e.preventDefault();
                                        handleAddPhoto();
                                    }
                                }}
                            />
                            <button 
                                type="button"
                                onClick={handleAddPhoto} 
                                className="bg-secondary text-secondary-foreground p-2 rounded hover:bg-secondary/80 transition-colors border border-border"
                            >
                                <Plus size={18}/>
                            </button>
                        </div>

                        {photos.length > 0 ? (
                            <div className="flex gap-2 overflow-x-auto pb-2 scrollbar-hide">
                                {photos.map((url, idx) => (
                                    <div key={idx} className="relative w-20 h-20 flex-shrink-0 group border border-border rounded-md overflow-hidden bg-muted">
                                        <img src={url} alt={`Proof ${idx}`} className="w-full h-full object-cover"/>
                                        <button 
                                            type="button"
                                            onClick={() => handleRemovePhoto(idx)} 
                                            className="absolute top-1 right-1 bg-destructive text-destructive-foreground rounded-full p-1 opacity-0 group-hover:opacity-100 transition-opacity"
                                        >
                                            <Trash2 size={12}/>
                                        </button>
                                    </div>
                                ))}
                            </div>
                        ) : (
                            <div className="text-center p-6 border-2 border-dashed border-border rounded-lg text-muted-foreground text-xs flex flex-col items-center justify-center bg-muted/20">
                                <ImageIcon className="w-8 h-8 mb-2 opacity-50"/>
                                <p>Proof photos required</p>
                            </div>
                        )}
                    </div>

                    <button 
                        onClick={handleSubmit} 
                        disabled={loading} 
                        className="w-full py-3 bg-primary text-primary-foreground rounded-lg font-bold flex justify-center gap-2 hover:opacity-90 transition-opacity disabled:opacity-50"
                    >
                        {loading ? <Loader2 className="animate-spin"/> : "Confirm Return"}
                    </button>
                </div>
            </div>
        </div>,
        document.body
    );
}