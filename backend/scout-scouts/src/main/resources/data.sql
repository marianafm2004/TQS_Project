-- Inserir Categorias Obrigatórias
INSERT INTO category (id, name, slug) VALUES (1, 'Shelter', 'shelter') ON CONFLICT (id) DO NOTHING;
INSERT INTO category (id, name, slug) VALUES (2, 'Bags', 'bags') ON CONFLICT (id) DO NOTHING;
INSERT INTO category (id, name, slug) VALUES (3, 'Bedding', 'bedding') ON CONFLICT (id) DO NOTHING;
INSERT INTO category (id, name, slug) VALUES (4, 'Cooking', 'cooking') ON CONFLICT (id) DO NOTHING;
INSERT INTO category (id, name, slug) VALUES (5, 'Footwear', 'footwear') ON CONFLICT (id) DO NOTHING;
INSERT INTO category (id, name, slug) VALUES (6, 'Clothing', 'clothing') ON CONFLICT (id) DO NOTHING;
INSERT INTO category (id, name, slug) VALUES (7, 'Other', 'other') ON CONFLICT (id) DO NOTHING;

-- Opcional: Criar um Admin por defeito (útil para o stor testar)
-- Password 'admin123' (hash BCrypt de exemplo, se o teu sistema usar hashing simples altera)
-- INSERT INTO app_user (id, email, password, role, name) 
-- VALUES (999, 'admin@scout.com', '$2a$10$N.zmdr9k7u.7wAD7.N7y...HASH...', 'ADMIN', 'Admin User') 
-- ON CONFLICT (id) DO NOTHING;