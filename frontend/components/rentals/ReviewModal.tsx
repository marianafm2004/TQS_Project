"use client"

import React, { useState } from 'react';
import { Star, X, Loader2 } from 'lucide-react';
import { toast } from "sonner";

const API_URL = `${process.env.NEXT_PUBLIC_API_URL}/api/reviews`;

interface ReviewModalProps {
    rentalId: number;
    renterId: number;
    itemName: string;
    onSuccess: () => void;
    onClose: () => void;
}

export default function ReviewModal({ rentalId, renterId, itemName, onSuccess, onClose }: ReviewModalProps) {
    const [rating, setRating] = useState(5);
    const [comment, setComment] = useState('');
    const [loading, setLoading] = useState(false);

    const handleSubmit = async () => {
        if (!comment.trim()) {
            toast.error("Please write a comment.");
            return;
        }
        setLoading(true);
        try {
            const res = await fetch(API_URL, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'X-User-Id': String(renterId),
                },
                body: JSON.stringify({ rentalId, rating, comment }),
            });

            if (!res.ok) throw new Error("Failed to submit review");
            
            toast.success("Review submitted!");
            onSuccess();
            onClose();
        } catch (err) {
            toast.error("Error submitting review.");
        } finally {
            setLoading(false);
        }
    };

    return (
        <div className="fixed inset-0 bg-black/50 flex justify-center items-center z-50 p-4">
            <div className="bg-white p-6 rounded-lg shadow-xl w-full max-w-md">
                <div className="flex justify-between items-center mb-4">
                    <h2 className="text-xl font-bold">Review: {itemName}</h2>
                    <button onClick={onClose}><X size={20} /></button>
                </div>
                
                <div className="flex justify-center gap-2 mb-6">
                    {[1, 2, 3, 4, 5].map((star) => (
                        <button key={star} onClick={() => setRating(star)} className="focus:outline-none transition-transform hover:scale-110">
                            <Star size={32} className={star <= rating ? "fill-yellow-400 text-yellow-400" : "text-gray-300"} />
                        </button>
                    ))}
                </div>

                <textarea
                    className="w-full border rounded-lg p-3 mb-4 focus:ring-2 focus:ring-primary outline-none"
                    rows={3}
                    placeholder="Describe your experience..."
                    value={comment}
                    onChange={(e) => setComment(e.target.value)}
                />

                <button
                    onClick={handleSubmit}
                    disabled={loading}
                    className="w-full py-3 bg-primary text-white rounded-lg font-bold hover:opacity-90 flex justify-center gap-2"
                >
                    {loading && <Loader2 className="animate-spin" />} Submit Review
                </button>
            </div>
        </div>
    );
}