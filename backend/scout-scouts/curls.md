#  Documentação Completa da API ScoutScouts

##  Índice
1. [Autenticação](#autenticação)
2. [Utilizadores](#utilizadores)
3. [Administração](#administração)
4. [Itens](#itens)
5. [Categorias](#categorias)
6. [Busca](#busca)
7. [Dashboard](#dashboard)
8. [Disponibilidade e Preços](#disponibilidade-e-preços)
9. [Health Check](#health-check)

---

##  Autenticação

### Registro de Novo Utilizador
```bash
curl -X POST "http://localhost:8080/auth/register" \
  -H "Content-Type: application/json" \
  -d '{
    "fullName": "João Silva",
    "email": "joao@example.com",
    "password": "senha123",
    "role": "RENTER"
  }'
```

### Registro como ADMIN (requer código especial)
```bash
curl -X POST "http://localhost:8080/auth/register" \
  -H "Content-Type: application/json" \
  -d '{
    "fullName": "Admin User",
    "email": "admin@example.com",
    "password": "admin123",
    "role": "ADMIN",
    "adminCode": "codigo_admin_secreto"
  }'
```

### Login
```bash
curl -X POST "http://localhost:8080/auth/login" \
  -H "Content-Type: application/json" \
  -d '{
    "email": "joao@example.com",
    "password": "senha123"
  }'
```

**Resposta de Login:**
```json
{
  "user": {
    "id": 1,
    "fullName": "João Silva",
    "email": "joao@example.com",
    "role": "RENTER",
    "verifiedOwner": false
  }
}
```

---

##  Utilizadores

### Obter Meu Perfil
```bash
curl -H "X-User-Id: 1" "http://localhost:8080/api/users/me"
```

### Obter Perfil Público de Outro Utilizador
```bash
curl "http://localhost:8080/api/users/1/profile"
```

### Atualizar Meu Perfil
```bash
curl -X PUT -H "Content-Type: application/json" \
  -H "X-User-Id: 1" \
  "http://localhost:8080/api/users/me" \
  -d '{
    "fullName": "João Silva Santos",
    "phone": "+351912345678",
    "location": "Lisboa",
    "bio": "Amo camping e aventuras!",
    "notificationsEnabled": true,
    "privateProfile": false
  }'
```

### Mudar Senha
```bash
curl -X PATCH -H "Content-Type: application/json" \
  -H "X-User-Id: 1" \
  "http://localhost:8080/api/users/me/password" \
  -d '{
    "currentPassword": "senha123",
    "newPassword": "novaSenha456"
  }'
```

### Atualização Parcial (PATCH)
```bash
curl -X PATCH -H "Content-Type: application/json" \
  -H "X-User-Id: 1" \
  "http://localhost:8080/api/users/me" \
  -d '{
    "location": "Porto",
    "bio": "Nova bio atualizada!"
  }'
```

---

##  Administração

### 9.1 Listar Todos os Utilizadores (ADMIN apenas)
```bash
curl -H "X-User-Id: 8" "http://localhost:8080/api/admin/users"
```

### 9.2 Filtrar Utilizadores por Role
```bash
# Apenas OWNERS
curl -H "X-User-Id: 8" "http://localhost:8080/api/admin/users?role=OWNER"

# Apenas RENTERS
curl -H "X-User-Id: 8" "http://localhost:8080/api/admin/users?role=RENTER"

# Apenas ADMINS
curl -H "X-User-Id: 8" "http://localhost:8080/api/admin/users?role=ADMIN"
```

### 9.3 Buscar Utilizadores por Nome ou Email
```bash
# Buscar "Maria"
curl -H "X-User-Id: 8" "http://localhost:8080/api/admin/users?search=Maria"

# Buscar por email
curl -H "X-User-Id: 8" "http://localhost:8080/api/admin/users?search=@example.com"
```

### 9.4 Ver Detalhes de Utilizadores Específico
```bash
curl -H "X-User-Id: 8" "http://localhost:8080/api/admin/users/1"
```

### 9.5 Desativar Utilizador (ÚNICA OPERAÇÃO PERMITIDA)
```bash
curl -X PUT -H "Content-Type: application/json" \
  -H "X-User-Id: 8" \
  "http://localhost:8080/api/admin/users/5" \
  -d '{"active": false}'
```

**NOTA:** Admin NÃO PODE:
- Reativar utilizadores
- Mudar role dos utilizadores
- Mudar verifiedOwner status

### 9.8 Estatísticas da Plataforma
```bash
curl -H "X-User-Id: 8" "http://localhost:8080/api/admin/stats"
```

**Resposta:**
```json
{
  "totalUsers": 50,
  "totalOwners": 20,
  "totalRenters": 30,
  "totalItems": 100,
  "totalRentals": 150,
  "activeRentals": 25
}
```

---

##  Itens

### Listar Todos os Itens Visíveis (Marketplace)
```bash
curl "http://localhost:8080/api/items"
```

### Detalhes de um Item
```bash
curl "http://localhost:8080/api/items/1"
```

### Itens por Categoria
```bash
curl "http://localhost:8080/api/categories/1/items"
```

### Itens por Localização
```bash
curl "http://localhost:8080/api/items/location/Lisboa"
```

### Itens de um Owner Específico
```bash
# Itens do utilizador com ID 1
curl "http://localhost:8080/api/owners/1/items"
```

### Meus Itens (Owner autenticado)
```bash
curl -H "X-User-Id: 1" "http://localhost:8080/api/my-items"
```

### Criar Novo Item (Owner)
```bash
curl -X POST -H "Content-Type: application/json" \
  -H "X-User-Id: 1" \
  "http://localhost:8080/api/items" \
  -d '{
    "name": "Tenda 4 pessoas",
    "description": "Tenda impermeável para 4 pessoas, excelente estado",
    "categoryId": 1,
    "location": "Lisboa",
    "condition": "Excelente",
    "pricePerDay": 15.00,
    "imageUrls": [
      "https://example.com/tenda1.jpg",
      "https://example.com/tenda2.jpg"
    ],
    "availabilityPeriods": [
      {
        "startDate": "2024-01-15",
        "endDate": "2024-12-31"
      }
    ]
  }'
```

### Atualizar Item (Owner)
```bash
curl -X PUT -H "Content-Type: application/json" \
  -H "X-User-Id: 1" \
  "http://localhost:8080/api/items/1" \
  -d '{
    "name": "Tenda 4 pessoas Premium",
    "pricePerDay": 18.00,
    "description": "Atualizada com novo kit de reparos"
  }'
```

### Alternar Visibilidade do Item
```bash
# Tornar visível
curl -X PATCH -H "X-User-Id: 1" \
  "http://localhost:8080/api/items/1/visibility?visible=true"

# Ocultar
curl -X PATCH -H "X-User-Id: 1" \
  "http://localhost:8080/api/items/1/visibility?visible=false"
```

### Deletar Item (Soft Delete - Owner)
```bash
curl -X DELETE -H "X-User-Id: 1" "http://localhost:8080/api/items/1"
```

### Deletar Item Permanentemente (ADMIN apenas)
```bash
curl -X DELETE -H "X-User-Id: 8" "http://localhost:8080/api/admin/items/1"
```

### Itens em Destaque
```bash
curl "http://localhost:8080/api/items/featured?limit=6"
```

### Itens Recentes
```bash
curl "http://localhost:8080/api/items/recent?limit=12"
```

### Verificar se é Owner do Item
```bash
curl -H "X-User-Id: 1" "http://localhost:8080/api/items/1/is-owner"
```

### Obter Status do Item
```bash
curl "http://localhost:8080/api/items/1/status"
```

### Atualizar Status do Item
```bash
curl -X PATCH -H "X-User-Id: 1" \
  "http://localhost:8080/api/items/1/status?status=INACTIVE"
```

---

##  Categorias

### Listar Todas as Categorias
```bash
curl "http://localhost:8080/api/categories"
```

### Obter Categoria por ID
```bash
curl "http://localhost:8080/api/categories/1"
```

### Obter Categoria por Slug
```bash
curl "http://localhost:8080/api/categories/slug/tents-shelter"
```

### Criar Nova Categoria (Admin)
```bash
curl -X POST -H "Content-Type: application/json" \
  "http://localhost:8080/api/categories" \
  -d '{
    "name": "Nova Categoria",
    "slug": "nova-categoria"
  }'
```

---

##  Busca

### Busca Avançada de Itens
```bash
curl "http://localhost:8080/api/search/items?categoryId=1&location=Lisboa&minPrice=10&maxPrice=50&searchTerm=tenda"
```

### Busca com Datas Específicas
```bash
curl "http://localhost:8080/api/search/items?startDate=2024-06-01&endDate=2024-06-10&location=Porto"
```

### Parâmetros de Busca Disponíveis:
- `categoryId` - ID da categoria
- `location` - Localização
- `minPrice` - Preço mínimo por dia
- `maxPrice` - Preço máximo por dia
- `startDate` - Data de início (YYYY-MM-DD)
- `endDate` - Data de fim (YYYY-MM-DD)
- `searchTerm` - Termo de busca (nome, descrição)

---

##  Dashboard

### Dashboard do Renter
```bash
curl -H "X-User-Id: 3" "http://localhost:8080/api/dashboard/renter"
```

### Dashboard do Owner
```bash
curl -H "X-User-Id: 1" "http://localhost:8080/api/dashboard/owner"
```

---

##  Disponibilidade e Preços

### Obter Disponibilidade de um Item
```bash
curl "http://localhost:8080/api/items/1/availability"
```

### Verificar Disponibilidade para Datas Específicas
```bash
curl "http://localhost:8080/api/items/1/availability/check?startDate=2024-06-01&endDate=2024-06-05"
```

### Adicionar Períodos de Disponibilidade (Owner)
```bash
curl -X POST -H "Content-Type: application/json" \
  -H "X-User-Id: 1" \
  "http://localhost:8080/api/items/1/availability" \
  -d '[{
    "startDate": "2024-06-01",
    "endDate": "2024-06-10"
  }]'
```

### Bloquear Datas (Owner)
```bash
curl -X POST -H "Content-Type: application/json" \
  -H "X-User-Id: 1" \
  "http://localhost:8080/api/items/1/availability/block" \
  -d '{
    "startDate": "2024-06-15",
    "endDate": "2024-06-20"
  }'
```

### Atualizar Preço (Owner)
```bash
curl -X PUT -H "X-User-Id: 1" \
  "http://localhost:8080/api/items/1/availability/price?newPrice=20.00"
```

### API de Preço/Disponibilidade (nova rota)
```bash
# Atualizar preço
curl -X PUT -H "Content-Type: application/json" \
  -H "X-User-Id: 1" \
  "http://localhost:8080/api/items/1/price-availability/price" \
  -d '{"pricePerDay": 25.00}'

# Definir períodos de disponibilidade
curl -X PUT -H "Content-Type: application/json" \
  -H "X-User-Id: 1" \
  "http://localhost:8080/api/items/1/price-availability/periods" \
  -d '[{
    "startDate": "2024-06-01",
    "endDate": "2024-06-30"
  }]'

# Adicionar período
curl -X POST -H "Content-Type: application/json" \
  -H "X-User-Id: 1" \
  "http://localhost:8080/api/items/1/price-availability/periods" \
  -d '{
    "startDate": "2024-07-01",
    "endDate": "2024-07-15"
  }'

# Bloquear datas
curl -X POST -H "Content-Type: application/json" \
  -H "X-User-Id: 1" \
  "http://localhost:8080/api/items/1/price-availability/block-dates" \
  -d '{
    "startDate": "2024-08-01",
    "endDate": "2024-08-07"
  }'

# Verificar disponibilidade
curl "http://localhost:8080/api/items/1/price-availability/check?startDate=2024-06-01&endDate=2024-06-05"
```

---

##  Health Check

### Verificar Saúde da API
```bash
curl "http://localhost:8080/api/health"
```

---

##  Status Codes Comuns

- `200 OK` - Sucesso
- `201 Created` - Recurso criado
- `400 Bad Request` - Dados inválidos
- `401 Unauthorized` - Não autenticado
- `403 Forbidden` - Sem permissão
- `404 Not Found` - Recurso não encontrado
- `409 Conflict` - Conflito (email já existe)
- `500 Internal Server Error` - Erro no servidor

---

##  Notas Importantes

1. **Autenticação**: Use `X-User-Id` header para operações autenticadas
2. **Admin ID**: O utilizador admin tem ID 8 no seu sistema
3. **Datas**: Sempre usar formato ISO: `YYYY-MM-DD`
4. **Preços**: Usar decimal com 2 casas (ex: 15.00)
5. **Roles**: Valores válidos: `RENTER`, `OWNER`, `ADMIN`

---

##  Exemplo de Fluxo Completo

### 1. Registro e Login:
```bash
# Registrar
curl -X POST "http://localhost:8080/auth/register" \
  -H "Content-Type: application/json" \
  -d '{"fullName":"Maria","email":"maria@example.com","password":"123456","role":"OWNER"}'

# Login (obter ID do utilizador)
curl -X POST "http://localhost:8080/auth/login" \
  -H "Content-Type: application/json" \
  -d '{"email":"maria@example.com","password":"123456"}'
```

### 2. Criar Item:
```bash
curl -X POST -H "Content-Type: application/json" \
  -H "X-User-Id: 2" \
  "http://localhost:8080/api/items" \
  -d '{
    "name": "Mochila 60L",
    "description": "Mochila de hiking 60 litros",
    "categoryId": 3,
    "location": "Porto",
    "pricePerDay": 12.00,
    "imageUrls": ["https://example.com/mochila.jpg"]
  }'
```

### 3. Buscar Item:
```bash
curl "http://localhost:8080/api/search/items?location=Porto&maxPrice=15"
```

---

##  Troubleshooting

### Erro: "Column does not exist"
```bash
# Adicionar coluna missing na BD
docker exec -it scoutscouts-postgres psql -U postgres -d scoutscouts -c "ALTER TABLE app_user ADD COLUMN IF NOT EXISTS active BOOLEAN NOT NULL DEFAULT TRUE;"
```

### Erro: Conexão recusada
```bash
# Verificar se containers estão rodando
docker ps

# Iniciar containers
docker-compose up -d
```

### Erro: "Admin access required"
```bash
# Verificar se está usando ID de admin (8)
curl -H "X-User-Id: 8" "http://localhost:8080/api/admin/users"
```

---

**API Pronta para Uso!**