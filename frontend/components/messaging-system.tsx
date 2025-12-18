// scout-scouts/projScoutAndScouts/frontend/components/messaging-system.tsx

"use client"

import { useState, useEffect, useRef, useCallback } from "react"
import { Send, Loader2, MessageSquare, X, User } from "lucide-react"
import { format } from "date-fns"
import { toast } from "sonner" 

// Interfaces matching Backend DTOs (Mantidas)
interface ConversationSummary {
  id: number
  otherUserId: number
  otherUserName: string
  otherUserEmail: string
  itemId: number | null
  itemName: string | null
  lastMessage: string
  lastMessageAt: string
  unreadCount: number
}

interface MessageDetail {
  id: number
  senderId: number
  senderName: string
  content: string
  sentAt: string
  read: boolean
}

// ATUALIZADO: Incluir novos props de Iniciação
interface MessagingSystemProps {
  onClose?: () => void
  initialConversationId?: string | null
  currentUserId?: string | null; 
  
  initialRecipientId?: string | null;
  initialRecipientName?: string | null;
  initialItemId?: string | null;
  initialItemName?: string | null;
}

const API_BASE_URL = `${process.env.NEXT_PUBLIC_API_URL}/api/messages`
const SYSTEM_INIT_PLACEHOLDER = "[SYSTEM_INIT]" // String única para esconder

export default function MessagingSystem({
  onClose,
  initialConversationId,
  currentUserId, 
  initialRecipientId,
  initialRecipientName,
  initialItemId,
  initialItemName,
}: MessagingSystemProps) {
  const [userId, setUserId] = useState<number | null>(null)
  
  // Data States
  const [conversations, setConversations] = useState<ConversationSummary[]>([])
  const [selectedConversation, setSelectedConversation] = useState<ConversationSummary | null>(null)
  const [messages, setMessages] = useState<MessageDetail[]>([])
  const [messageText, setMessageText] = useState("")
  
  // UI States
  const [isLoadingConvs, setIsLoadingConvs] = useState(true) // Loading da Lista
  const [isLoadingMsgs, setIsLoadingMsgs] = useState(false)
  const [isSending, setIsSending] = useState(false)
  const [isInitiatingChat, setIsInitiatingChat] = useState(false); // Estado de Iniciação

  const messagesEndRef = useRef<HTMLDivElement>(null)

  // 1. Init: Get User ID 
  useEffect(() => {
    let id: string | null = null;
    
    // 1. Prioriza a prop
    if (currentUserId) {
        id = currentUserId;
    } 
    // 2. Fallback para localStorage se a prop estiver faltando
    else if (typeof window !== 'undefined') {
        id = localStorage.getItem('userId');
    }

    if (id) {
      setUserId(Number(id));
    }
  }, [currentUserId])

  // 2. Fetch Conversations
  const fetchConversations = useCallback(async (selectId: number | null = null) => {
    if (!userId) return

    const currentSelectedId = selectedConversation?.id; 

    try {
      const res = await fetch(`${API_BASE_URL}/conversations`, {
        headers: { 'X-User-Id': String(userId) },
      })
      if (!res.ok) throw new Error("Failed to fetch conversations")
      
      const data: ConversationSummary[] = await res.json()
      setConversations(data)

      let targetConv: ConversationSummary | null = null;
      
      // A. Prioridade 1: ID explícito (usado após iniciar um novo chat)
      if (selectId) {
        targetConv = data.find(c => c.id === selectId) || null;
      } 
      
      // B. Prioridade 2: ID do URL (para reabrir uma conversa via URL)
      if (!targetConv && initialConversationId) {
        targetConv = data.find(c => String(c.id) === initialConversationId) || null;
      }
      
      // C. Prioridade 3: Manter a conversa atualmente selecionada (se ainda existir)
      if (!targetConv && currentSelectedId) {
         targetConv = data.find(c => c.id === currentSelectedId) || null;
      }

      // Final Assignment
      if (targetConv) {
          setSelectedConversation(targetConv);
      } else {
          setSelectedConversation(null); 
      }
      
    } catch (error) {
      console.error("Error fetching conversations:", error)
    } finally {
      setIsLoadingConvs(false)
    }
  }, [userId, initialConversationId, selectedConversation?.id]) 
  
  // --- NOVO: Função para Marcar Mensagens como Lidas ---
  const markConversationAsRead = useCallback(async (conversationId: number, currentUserId: number) => {
    if (conversationId === 0 || currentUserId === null) return;
    
    // Otimista: Tenta marcar localmente antes da chamada, para melhor UX
    setConversations(prev => prev.map(c => 
        c.id === conversationId ? { ...c, unreadCount: 0 } : c
    ));

    try {
        // Assume que existe este endpoint para marcar as mensagens de uma conversa como lidas no backend
        const res = await fetch(`${API_BASE_URL}/conversations/${conversationId}/read`, {
            method: 'PATCH',
            headers: { 'X-User-Id': String(currentUserId) },
        });

        if (!res.ok) throw new Error("Failed to mark messages as read");

    } catch (error) {
        console.error("Error marking conversation as read:", error);
        // Reverte o estado local em caso de falha de rede
        setConversations(prev => prev.map(c => {
            if (c.id === conversationId) {
                // Tenta reverter para a contagem anterior (ou 1 se for uma falha)
                return { ...c, unreadCount: prev.find(p => p.id === conversationId)?.unreadCount || 1 }; 
            }
            return c;
        }));
        toast.error("Failed to update read status.");
    }
  }, [setConversations]);
  // --- FIM NOVO: Função para Marcar Mensagens como Lidas ---


  // 3b. Funçao para Iniciar Novo Chat (Mantida)
  const startNewConversation = useCallback(async () => {
    if (!userId || !initialRecipientId || !initialItemId || isInitiatingChat) return;

    const existingConv = conversations.find(c => 
        String(c.otherUserId) === initialRecipientId
    );

    if (existingConv) {
        setSelectedConversation(existingConv); 
        setMessages([]); 
        fetchConversations(existingConv.id); 
        toast.success(`Conversa existente com ${initialRecipientName || 'Owner'} aberta!`);
        return; 
    }

    setIsInitiatingChat(true);
    toast.info(`A preparar chat com ${initialRecipientName || 'o Owner'}...`);

    try {
        const payload = {
            recipientId: Number(initialRecipientId),
            itemId: Number(initialItemId),
            content: SYSTEM_INIT_PLACEHOLDER 
        };

        const res = await fetch(API_BASE_URL, {
            method: 'POST',
            headers: { 'X-User-Id': String(userId), 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });

        if (!res.ok) throw new Error("Failed to start conversation");

        const newConvData: ConversationSummary = await res.json();
        
        setMessages([]); 
        
        await fetchConversations(newConvData.id); 
        
        toast.success("Conversa aberta, comece a escrever!");

    } catch (error) {
        console.error("Error starting new conversation:", error);
        toast.error("Não foi possível iniciar a conversa.");
    } finally {
        setIsInitiatingChat(false);
    }
  }, [userId, conversations, initialRecipientId, initialItemId, initialItemName, isInitiatingChat, fetchConversations])

  // 4. Fetch Messages (when conversation is selected)
  useEffect(() => {
    if (!selectedConversation || !userId) return
    
    // CRÍTICO: Se a conversa selecionada tem mensagens não lidas, marca como lida no backend.
    if (selectedConversation.unreadCount > 0) {
        markConversationAsRead(selectedConversation.id, userId);
    }
    
    const fetchMessages = async () => {
      if (messages.length === 0) setIsLoadingMsgs(true)
      
      try {
        const res = await fetch(`${API_BASE_URL}/conversations/${selectedConversation.id}`, {
          headers: { 'X-User-Id': String(userId) },
        })
        if (!res.ok) throw new Error("Failed to fetch messages")

        const data: MessageDetail[] = await res.json()
        setMessages(data)
        
        // NOTA: A atualização local para unreadCount=0 foi movida para markConversationAsRead.
        // Se a chamada acima falhar, o contador local não será limpo.

      } catch (error) {
        console.error("Error fetching messages:", error)
      } finally {
        setIsLoadingMsgs(false)
      }
    }

    fetchMessages()
    
    const interval = setInterval(fetchMessages, 3000)
    return () => clearInterval(interval)

  }, [selectedConversation, userId, markConversationAsRead]) // Adicionada dependência

  // Scroll to bottom helper
  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: "smooth" })
  }, [messages])


  // 5. Send Message (Lógica mantida)
  const handleSendMessage = async () => {
    if (!messageText.trim() || !selectedConversation || !userId || isSending) return

    setIsSending(true)
    const content = messageText.trim()
    
    try {
      const payload = {
        recipientId: selectedConversation.otherUserId,
        itemId: selectedConversation.itemId, 
        content: content
      }

      const res = await fetch(API_BASE_URL, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', 'X-User-Id': String(userId) },
        body: JSON.stringify(payload)
      })

      if (!res.ok) throw new Error("Failed to send")
      
      const newMessage: MessageDetail = await res.json()
      
      setMessages(prev => [...prev, newMessage])
      setMessageText("")
      
      // CRÍTICO: Re-fetch das conversas para atualizar a lista e o lastMessage (e o navbar/notificações)
      fetchConversations() 

    } catch (error) {
      console.error("Error sending message:", error)
    } finally {
      setIsSending(false)
    }
  }
  
  // 6. Fetch Conversations Efetivo (Inicial)
  useEffect(() => {
    if (userId) {
        fetchConversations()
    }
  }, [userId, fetchConversations])


  // 7. Init Chat Effect: (Mantido)
  useEffect(() => {
      if (!isLoadingConvs && userId && initialRecipientId && initialItemId) {
          
          const isExistingConvSelected = selectedConversation && String(selectedConversation.otherUserId) === initialRecipientId;
          if (isExistingConvSelected) return;

          startNewConversation();
      }
      
  }, [userId, initialRecipientId, initialItemId, selectedConversation, startNewConversation, isLoadingConvs])


  // --- RENDER ---
  const isLoadingData = isLoadingConvs; 

  return (
    <div className="flex h-full w-full bg-card shadow-xl overflow-hidden rounded-lg">
      
      {/* SIDEBAR: Conversations List */}
      <div className="w-80 border-r border-border bg-muted/10 flex flex-col">
        <div className="p-4 border-b border-border bg-card flex items-center justify-between sticky top-0">
          <h2 className="font-bold text-foreground flex items-center gap-2">
            <MessageSquare size={18} className="text-primary"/> Messages
          </h2>
          {onClose && <button onClick={onClose} className="p-1 hover:bg-muted rounded"><X size={18}/></button>}
        </div>

        <div className="flex-1 overflow-y-auto p-2 space-y-1">
          {isLoadingData ? ( 
            <div className="text-center py-4"><Loader2 className="animate-spin w-6 h-6 mx-auto text-primary"/></div>
          ) : conversations.length === 0 && !initialRecipientId ? ( 
            <div className="p-4 text-center text-muted-foreground text-sm">No conversations yet.</div>
          ) : (
            conversations.map((conv) => {
                const displayLastMessage = conv.lastMessage === SYSTEM_INIT_PLACEHOLDER 
                    ? `Interest in ${conv.itemName || 'item'} established.` 
                    : conv.lastMessage;

                return (
                    <button
                        key={conv.id}
                        onClick={() => setSelectedConversation(conv)}
                        className={`w-full p-3 rounded-lg text-left transition-all text-sm ${
                            selectedConversation?.id === conv.id
                                ? "bg-primary/10 border border-primary/20 text-foreground shadow-sm"
                                : "hover:bg-muted border border-transparent text-muted-foreground hover:text-foreground"
                        }`}
                    >
                        <div className="flex justify-between items-center mb-1">
                            <span className="font-semibold truncate">{conv.otherUserName}</span>
                            {conv.unreadCount > 0 && (
                                <span className="bg-primary text-primary-foreground text-[10px] font-bold px-1.5 py-0.5 rounded-full min-w-[20px] text-center">
                                {conv.unreadCount}
                                </span>
                            )}
                        </div>
                        <p className="text-xs opacity-70 truncate mb-1">
                            {conv.itemName ? `Item: ${conv.itemName}` : "Direct Message"}
                        </p>
                        <div className="flex justify-between items-center text-[10px] opacity-50">
                            <span className="truncate max-w-[120px]">{displayLastMessage}</span>
                            <span>
                                {conv.lastMessageAt && !isNaN(new Date(conv.lastMessageAt).getTime())
                                    ? format(new Date(conv.lastMessageAt), 'HH:mm')
                                    : ''}
                            </span>
                        </div>
                    </button>
                )
            })
          )}
        </div>
      </div>

      {/* CHAT AREA */}
      <div className="flex-1 flex flex-col bg-card">
        {selectedConversation ? (
          <>
            {/* Chat Header */}
            <div className="p-4 border-b border-border bg-card flex justify-between items-center shadow-sm z-10">
              <div className="flex items-center gap-3">
                 <div className="w-8 h-8 bg-primary/20 rounded-full flex items-center justify-center text-primary">
                    <User size={16} />
                 </div>
                 <div>
                    <h3 className="font-bold text-foreground text-sm">{selectedConversation.otherUserName}</h3>
                    <p className="text-xs text-muted-foreground">{selectedConversation.itemName || "Chat"}</p>
                 </div>
              </div>
            </div>

            {/* Messages List */}
            <div className="flex-1 overflow-y-auto p-4 space-y-4 bg-muted/5">
                {messages.length === 0 && !isLoadingMsgs && !isInitiatingChat ? (
                     <div className="text-center text-xs text-muted-foreground mt-4">
                        Converse por aqui!
                    </div>
                ) : (
                    messages.map((msg) => {
                        const isMe = msg.senderId === userId;
                        
                        // CRÍTICO: Oculta a mensagem de placeholder no chat principal
                        if (msg.content === SYSTEM_INIT_PLACEHOLDER) return null; 
                        
                        return (
                            <div key={msg.id} className={`flex ${isMe ? "justify-end" : "justify-start"}`}>
                                <div className={`max-w-[75%] px-4 py-2 rounded-2xl text-sm shadow-sm ${
                                    isMe 
                                    ? "bg-primary text-primary-foreground rounded-br-none" 
                                    : "bg-muted text-foreground border border-border rounded-bl-none"
                                }`}>
                                    <p>{msg.content}</p>
                                    <p className={`text-[10px] mt-1 text-right ${isMe ? "opacity-70" : "text-muted-foreground"}`}>
                                        {format(new Date(msg.sentAt), 'HH:mm')}
                                    </p>
                                </div>
                            </div>
                        )
                    })
                )}
                <div ref={messagesEndRef} />
            </div>

            {/* Message Input */}
            <div className="p-4 border-t border-border bg-card">
              <form 
                className="flex gap-2"
                onSubmit={(e) => { e.preventDefault(); handleSendMessage(); }}
              >
                <input
                  type="text"
                  value={messageText}
                  onChange={(e) => setMessageText(e.target.value)}
                  placeholder="Type a message..."
                  disabled={isSending}
                  className="flex-1 px-4 py-2.5 rounded-full border border-border bg-muted/20 text-foreground focus:outline-none focus:ring-2 focus:ring-primary focus:border-transparent text-sm disabled:opacity-50"
                />
                <button
                  type="submit"
                  disabled={!messageText.trim() || isSending}
                  className="p-3 bg-primary text-primary-foreground rounded-full hover:opacity-90 disabled:opacity-50 transition-all shadow-md flex-shrink-0"
                >
                  {isSending ? <Loader2 size={18} className="animate-spin" /> : <Send size={18} />}
                </button>
              </form>
            </div>
          </>
        ) : (
          <div className="flex-1 flex flex-col items-center justify-center text-muted-foreground bg-muted/5">
            <MessageSquare size={48} className="opacity-20 mb-4" />
            <p>
                {isInitiatingChat 
                    ? <><Loader2 size={18} className="animate-spin inline mr-2" /> Starting chat with {initialRecipientName || 'Owner'}...</>
                    : "Select a conversation to start messaging"
                }
            </p>
          </div>
        )}
      </div>
    </div>
  )
}