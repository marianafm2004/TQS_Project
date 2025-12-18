"use client"

import { useState, useEffect } from "react"
import { Edit2, Save, X, Loader2, Lock } from "lucide-react"

interface UserProfile {
  id: number
  fullName: string
  email: string
  role: string
  phone?: string
  location?: string
  bio?: string
  memberSince: string
  verifiedOwner: boolean
  notificationsEnabled: boolean
  privateProfile: boolean
  avgRating: number
  ratingCount: number
}

interface ProfileViewProps {
  onClose: () => void
}

export default function ProfileView({ onClose }: ProfileViewProps) {
  const [isEditing, setIsEditing] = useState(false)
  const [isLoading, setIsLoading] = useState(true)
  const [isSaving, setIsSaving] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [profile, setProfile] = useState<UserProfile | null>(null)
  const [showPasswordModal, setShowPasswordModal] = useState(false)
  const [editData, setEditData] = useState({
    fullName: "",
    phone: "",
    location: "",
    bio: "",
    notificationsEnabled: false,
    privateProfile: false
  })

  useEffect(() => {
    fetchProfile()
  }, [])

  const fetchProfile = async () => {
    const userId = localStorage.getItem('userId')
    if (!userId) {
      setError('User not logged in')
      setIsLoading(false)
      return
    }

    try {
      const response = await fetch(`${process.env.NEXT_PUBLIC_API_URL}/api/users/${userId}`)
      
      if (!response.ok) {
        throw new Error('Failed to fetch profile')
      }

      const data = await response.json()
      setProfile(data)
      setEditData({
        fullName: data.fullName || '',
        phone: data.phone || '',
        location: data.location || '',
        bio: data.bio || '',
        notificationsEnabled: data.notificationsEnabled || false,
        privateProfile: data.privateProfile || false
      })
    } catch (err: any) {
      console.error('Error fetching profile:', err)
      setError(err.message || 'Failed to load profile')
    } finally {
      setIsLoading(false)
    }
  }

  const handleSave = async () => {
    if (!profile) return

    setIsSaving(true)
    setError(null)

    try {
      const response = await fetch(`${process.env.NEXT_PUBLIC_API_URL}/api/users/${profile.id}`, {
        method: 'PUT',
        headers: {
          'Content-Type': 'application/json',
          'X-User-Id': profile.id.toString()
        },
        body: JSON.stringify(editData)
      })

      if (!response.ok) {
        const errorText = await response.text()
        throw new Error(errorText || 'Failed to update profile')
      }

      const updatedProfile = await response.json()
      setProfile(updatedProfile)
      
      // Atualizar localStorage
      localStorage.setItem('userName', updatedProfile.fullName)
      
      setIsEditing(false)
      alert('Profile updated successfully!')
    } catch (err: any) {
      console.error('Error updating profile:', err)
      setError(err.message || 'Failed to update profile')
    } finally {
      setIsSaving(false)
    }
  }

  const formatDate = (dateString: string) => {
    const date = new Date(dateString)
    return date.toLocaleDateString('en-US', { 
      month: 'long', 
      year: 'numeric' 
    })
  }

  const getRoleBadgeColor = (role: string) => {
    switch(role) {
      case 'ADMIN': return 'bg-red-100 text-red-800'
      case 'OWNER': return 'bg-blue-100 text-blue-800'
      case 'RENTER': return 'bg-green-100 text-green-800'
      default: return 'bg-gray-100 text-gray-800'
    }
  }

  if (isLoading) {
    return (
      <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50">
        <div className="bg-card rounded-lg p-8 flex items-center gap-3">
          <Loader2 className="animate-spin" size={24} />
          <span>Loading profile...</span>
        </div>
      </div>
    )
  }

  if (error && !profile) {
    return (
      <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4">
        <div className="bg-card rounded-lg p-8 max-w-md w-full text-center">
          <div className="text-destructive mb-4">
            <X size={48} className="mx-auto mb-2" />
            <p className="font-semibold">{error}</p>
          </div>
          <button
            onClick={onClose}
            className="px-4 py-2 bg-primary text-primary-foreground rounded-lg hover:opacity-90"
          >
            Close
          </button>
        </div>
      </div>
    )
  }

  if (!profile) return null

  return (
    <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4">
      <div className="bg-card rounded-lg shadow-xl max-w-2xl w-full max-h-[90vh] overflow-y-auto border border-border">
        {/* Header */}
        <div className="bg-primary text-primary-foreground p-6 flex items-center justify-between">
          <div>
            <h2 className="text-2xl font-bold">My Profile</h2>
            {profile.verifiedOwner && (
              <span className="text-xs bg-primary-foreground/20 px-2 py-1 rounded-full mt-1 inline-block">
                ✓ Verified Owner
              </span>
            )}
          </div>
          <button
            onClick={onClose}
            className="p-2 hover:bg-primary-foreground/20 rounded-lg transition-colors"
          >
            <X size={24} />
          </button>
        </div>

        {/* Content */}
        <div className="p-6 space-y-6">
          {/* Role & Rating */}
          <div className="flex items-center justify-between pb-4 border-b border-border">
            <span className={`px-4 py-2 rounded-full text-sm font-semibold ${getRoleBadgeColor(profile.role)}`}>
              {profile.role}
            </span>
            {profile.ratingCount > 0 && (
              <div className="text-right">
                <div className="text-lg font-bold text-primary">
                  ⭐ {profile.avgRating.toFixed(1)}
                </div>
                <div className="text-xs text-muted-foreground">
                  {profile.ratingCount} reviews
                </div>
              </div>
            )}
          </div>

          {error && (
            <div className="p-3 bg-red-50 border border-red-200 rounded-lg text-red-800 text-sm">
              {error}
            </div>
          )}

          <div className="grid md:grid-cols-2 gap-4">
            {/* Full Name */}
            <div>
              <label className="text-xs font-semibold text-muted-foreground uppercase">Full Name</label>
              {isEditing ? (
                <input
                  type="text"
                  value={editData.fullName}
                  onChange={(e) => setEditData({ ...editData, fullName: e.target.value })}
                  className="w-full mt-1 px-3 py-2 border border-border rounded-lg focus:outline-none focus:ring-2 focus:ring-primary bg-background"
                />
              ) : (
                <p className="mt-1 font-medium">{profile.fullName}</p>
              )}
            </div>

            {/* Email */}
            <div>
              <label className="text-xs font-semibold text-muted-foreground uppercase">Email</label>
              <p className="mt-1 font-medium">{profile.email}</p>
              <p className="text-xs text-muted-foreground">Cannot be changed</p>
            </div>

            {/* Phone */}
            <div>
              <label className="text-xs font-semibold text-muted-foreground uppercase">Phone</label>
              {isEditing ? (
                <input
                  type="tel"
                  value={editData.phone}
                  onChange={(e) => setEditData({ ...editData, phone: e.target.value })}
                  className="w-full mt-1 px-3 py-2 border border-border rounded-lg focus:outline-none focus:ring-2 focus:ring-primary bg-background"
                  placeholder="+1 (555) 123-4567"
                />
              ) : (
                <p className="mt-1 font-medium">{profile.phone || 'Not provided'}</p>
              )}
            </div>

            {/* Location */}
            <div>
              <label className="text-xs font-semibold text-muted-foreground uppercase">Location</label>
              {isEditing ? (
                <input
                  type="text"
                  value={editData.location}
                  onChange={(e) => setEditData({ ...editData, location: e.target.value })}
                  className="w-full mt-1 px-3 py-2 border border-border rounded-lg focus:outline-none focus:ring-2 focus:ring-primary bg-background"
                  placeholder="City, Country"
                />
              ) : (
                <p className="mt-1 font-medium">{profile.location || 'Not provided'}</p>
              )}
            </div>
          </div>

          {/* Bio */}
          <div>
            <label className="text-xs font-semibold text-muted-foreground uppercase">Bio</label>
            {isEditing ? (
              <textarea
                value={editData.bio}
                onChange={(e) => setEditData({ ...editData, bio: e.target.value })}
                rows={3}
                className="w-full mt-1 px-3 py-2 border border-border rounded-lg focus:outline-none focus:ring-2 focus:ring-primary bg-background resize-none"
                placeholder="Tell us about yourself..."
              />
            ) : (
              <p className="mt-1">{profile.bio || 'No bio provided'}</p>
            )}
          </div>

          {/* Settings */}
          {isEditing && (
            <div className="space-y-3 p-4 bg-muted/30 rounded-lg">
              <label className="flex items-center gap-3 cursor-pointer">
                <input
                  type="checkbox"
                  checked={editData.notificationsEnabled}
                  onChange={(e) => setEditData({ ...editData, notificationsEnabled: e.target.checked })}
                  className="w-4 h-4 text-primary"
                />
                <span className="text-sm">Enable notifications</span>
              </label>
              <label className="flex items-center gap-3 cursor-pointer">
                <input
                  type="checkbox"
                  checked={editData.privateProfile}
                  onChange={(e) => setEditData({ ...editData, privateProfile: e.target.checked })}
                  className="w-4 h-4 text-primary"
                />
                <span className="text-sm">Private profile</span>
              </label>
            </div>
          )}

          {/* Member Since */}
          <div>
            <label className="text-xs font-semibold text-muted-foreground uppercase">Member Since</label>
            <p className="mt-1 font-medium">{formatDate(profile.memberSince)}</p>
          </div>

          {/* Buttons */}
          <div className="flex gap-2 pt-4 border-t border-border">
            {isEditing ? (
              <>
                <button
                  onClick={handleSave}
                  disabled={isSaving}
                  className="flex-1 px-4 py-2 bg-primary text-primary-foreground rounded-lg hover:opacity-90 font-medium flex items-center justify-center gap-2 disabled:opacity-50"
                >
                  {isSaving ? (
                    <>
                      <Loader2 size={18} className="animate-spin" />
                      Saving...
                    </>
                  ) : (
                    <>
                      <Save size={18} />
                      Save Changes
                    </>
                  )}
                </button>
                <button
                  onClick={() => {
                    setEditData({
                      fullName: profile.fullName || '',
                      phone: profile.phone || '',
                      location: profile.location || '',
                      bio: profile.bio || '',
                      notificationsEnabled: profile.notificationsEnabled,
                      privateProfile: profile.privateProfile
                    })
                    setIsEditing(false)
                    setError(null)
                  }}
                  disabled={isSaving}
                  className="px-4 py-2 border border-border rounded-lg hover:bg-accent font-medium disabled:opacity-50"
                >
                  Cancel
                </button>
              </>
            ) : (
              <>
                <button
                  onClick={() => setIsEditing(true)}
                  className="flex-1 px-4 py-2 bg-primary text-primary-foreground rounded-lg hover:opacity-90 font-medium flex items-center justify-center gap-2"
                >
                  <Edit2 size={18} />
                  Edit Profile
                </button>
                <button
                  onClick={() => setShowPasswordModal(true)}
                  className="px-4 py-2 border border-border rounded-lg hover:bg-accent font-medium flex items-center gap-2"
                >
                  <Lock size={18} />
                  Change Password
                </button>
              </>
            )}
          </div>
        </div>
      </div>

      {/* Password Modal - TODO: implement */}
      {showPasswordModal && (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-[60]">
          <div className="bg-card rounded-lg p-6 max-w-md w-full">
            <h3 className="text-lg font-bold mb-4">Change Password</h3>
            <p className="text-sm text-muted-foreground mb-4">Password change feature coming soon!</p>
            <button
              onClick={() => setShowPasswordModal(false)}
              className="w-full px-4 py-2 bg-primary text-primary-foreground rounded-lg hover:opacity-90"
            >
              Close
            </button>
          </div>
        </div>
      )}
    </div>
  )
}
