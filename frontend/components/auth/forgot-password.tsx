"use client"

import { useState } from "react"
import { useRouter } from "next/navigation"
import { useForm } from "react-hook-form"
import { zodResolver } from "@hookform/resolvers/zod"
import * as z from "zod"
import { Loader2 } from "lucide-react"
import { toast } from "sonner"
import { Button } from "@/components/ui/button" // Assumindo que tem um componente Button
import { Input } from "@/components/ui/input"   // Assumindo que tem um componente Input
import { Card, CardHeader, CardTitle, CardDescription, CardContent, CardFooter } from "@/components/ui/card" // Assumindo que tem o Card

const recoverySchema = z.object({
  email: z.string().email("Invalid email format."),
})

type RecoveryFormValues = z.infer<typeof recoverySchema>

interface ForgotPasswordProps {
  onSignInClick: () => void
}

export const ForgotPassword = ({ onSignInClick }: ForgotPasswordProps) => {
  const [isSubmitting, setIsSubmitting] = useState(false)
  const router = useRouter()

  const form = useForm<RecoveryFormValues>({
    resolver: zodResolver(recoverySchema),
    defaultValues: {
      email: "",
    },
  })

  const onSubmit = async (data: RecoveryFormValues) => {
    setIsSubmitting(true)
    
    // Simulação da chamada de API para Forgot Password
    // O endpoint POST /api/auth/forgot-password seria chamado aqui.
    try {
      // Aqui faria a chamada real à API
      // const response = await fetch("http://localhost:8080/api/auth/forgot-password", { ... })

      await new Promise(resolve => setTimeout(resolve, 1500)) // Simulação de delay

      toast.success("Recovery link sent!", {
        description: `If an account with ${data.email} exists, a reset link has been sent.`,
      })
      
      // Volta para o login após o sucesso
      onSignInClick() 

    } catch (error) {
      toast.error("Recovery failed.", { description: "Could not process request at this time." })
    } finally {
      setIsSubmitting(false)
    }
  }

  return (
    <Card className="w-full max-w-sm mx-auto my-8">
      <CardHeader>
        <CardTitle className="text-2xl">Password Recovery</CardTitle>
        <CardDescription>
          Enter your email to receive a password reset link.
        </CardDescription>
      </CardHeader>
      
      <CardContent>
        <form onSubmit={form.handleSubmit(onSubmit)} className="grid gap-4">
          <div className="grid gap-2">
            <label htmlFor="email" className="text-sm font-medium">Email</label>
            <Input
              id="email"
              type="email"
              placeholder="seu.email@exemplo.com"
              disabled={isSubmitting}
              {...form.register("email")}
            />
            {form.formState.errors.email && (
              <p className="text-xs text-red-500">{form.formState.errors.email.message}</p>
            )}
          </div>
          
          <Button type="submit" className="w-full" disabled={isSubmitting}>
            {isSubmitting ? (
              <Loader2 className="mr-2 h-4 w-4 animate-spin" />
            ) : (
              "Send Recovery Link"
            )}
          </Button>
        </form>
      </CardContent>
      
      <CardFooter>
        <div className="text-sm w-full text-center">
          <button 
            onClick={onSignInClick}
            className="text-primary hover:underline"
            disabled={isSubmitting}
          >
            Back to Sign In
          </button>
        </div>
      </CardFooter>
    </Card>
  )
}