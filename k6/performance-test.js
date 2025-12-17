import http from 'k6/http';
import { sleep, check } from 'k6';

export const options = {
  // Simula 50 utilizadores em simultâneo (requisito da tua lista)
  vus: 50, 
  duration: '30s',
  thresholds: {
    // O teste falha se mais de 5% dos pedidos derem erro
    http_req_failed: ['rate<0.05'], 
    // O teste falha se 95% dos pedidos demorarem mais de 500ms
    http_req_duration: ['p(95)<500'], 
  },
};

export default function () {
  // Tenta aceder à tua API (muda o endpoint se necessário)
  const res = http.get('http://localhost:8080/actuator/health'); 

  check(res, {
    'status is 200': (r) => r.status === 200,
  });

  sleep(1);
}