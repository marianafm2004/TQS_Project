# Autenticação
POST   /api/auth/register
POST   /api/auth/login

# Catálogo Público
GET    /api/items
GET    /api/items/{id}

# Gestão de Itens (Proprietário)
GET    /api/owners/{ownerId}/items
POST   /api/owners/{ownerId}/items
PUT    /api/owners/{ownerId}/items/{itemId}
DELETE /api/owners/{ownerId}/items/{itemId}

# Gestão de Disponibilidade
GET    /api/items/{itemId}/availability
GET    /api/items/{itemId}/availability/check
POST   /api/items/{itemId}/availability
POST   /api/items/{itemId}/availability/block