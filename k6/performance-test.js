import http from 'k6/http';
import { check, sleep } from 'k6';

function randomString(length) {
    const charset = 'abcdefghijklmnopqrstuvwxyz0123456789';
    let res = '';
    for (let i = 0; i < length; i++) {
        res += charset[Math.floor(Math.random() * charset.length)];
    }
    return res;
}

export const options = {
    thresholds: {
        http_req_duration: ['p(95)<2000'],
        http_req_failed: ['rate<0.05'],
    },
    stages: [
        { duration: '20s', target: 50 },
        { duration: '40s', target: 50 },
        { duration: '10s', target: 0 },
    ],
};

const BASE_URL = __ENV.API_URL || 'http://localhost:8080';

export default function () {
    const uniqueId = randomString(6);
    const email = `scout_${uniqueId}@test.com`;
    const password = 'Password123!'; // Tem mais de 8 caracteres conforme o teu @Size

    const params = {
        headers: { 'Content-Type': 'application/json' },
    };

    // --- Passo 1: Registo ---
    // Batendo certo com o teu RegisterRequest
    const registerPayload = JSON.stringify({
        fullName: `Scout Tester ${uniqueId}`,
        email: email,
        password: password,
        role: 'RENTER'
    });

    const regRes = http.post(`${BASE_URL}/api/auth/register`, registerPayload, params);

    check(regRes, {
        'registo ok (200/201)': (r) => r.status === 200 || r.status === 201,
        'user criado tem id': (r) => r.json('user.id') !== undefined,
    });

    sleep(1);

    // --- Passo 2: Login ---
    // Batendo certo com o teu LoginRequest
    const loginPayload = JSON.stringify({
        email: email,
        password: password,
    });

    const loginRes = http.post(`${BASE_URL}/api/auth/login`, loginPayload, params);

    check(loginRes, {
        'login ok (200)': (r) => r.status === 200,
        'user logado tem email certo': (r) => r.json('user.email') === email,
    });

    // NOTA: Como o teu AuthResponse não tem token (pelo que mostraste no DTO),
    // os passos seguintes de pedidos autenticados foram removidos para não dar erro.
    
    sleep(2);
}