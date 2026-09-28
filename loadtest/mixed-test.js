import http from 'k6/http';
import { check } from 'k6';
export const options = { vus: 50, duration: '2m', thresholds: { http_req_failed: ['rate<0.02'] } };
const base = __ENV.BASE_URL || 'http://localhost:8080'; const code = __ENV.SHORT_CODE || 'seed-link'; const token = __ENV.TOKEN;
export default function () { if (Math.random() < 0.01) { if (!token) throw new Error('Set TOKEN for mixed create workload'); const r=http.post(`${base}/api/v1/urls`,JSON.stringify({longUrl:`https://example.com/mixed/${__VU}/${__ITER}`}),{headers:{'Content-Type':'application/json',Authorization:`Bearer ${token}`}}); check(r,{'create succeeds':x=>x.status===201}); } else { const r=http.get(`${base}/${code}`,{redirects:0}); check(r,{'redirect succeeds':x=>x.status===302}); } }
