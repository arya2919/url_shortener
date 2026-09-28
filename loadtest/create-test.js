import http from 'k6/http';
import { check } from 'k6';
export const options = { vus: 10, duration: '1m', thresholds: { http_req_failed: ['rate<0.02'] } };
const base = __ENV.BASE_URL || 'http://localhost:8080';
const token = __ENV.TOKEN;
export default function () { if (!token) throw new Error('Set TOKEN to a valid bearer token'); const r = http.post(`${base}/api/v1/urls`, JSON.stringify({ longUrl: `https://example.com/load/${__VU}/${__ITER}` }), { headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token}` } }); check(r, { 'created URL': x => x.status === 201 }); }
