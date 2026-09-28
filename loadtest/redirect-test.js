import http from 'k6/http';
import { check } from 'k6';
import { Trend, Rate } from 'k6/metrics';
const latency = new Trend('redirect_latency_ms');
const errors = new Rate('redirect_errors');
export const options = { vus: 50, duration: '2m', thresholds: { http_req_failed: ['rate<0.01'], http_req_duration: ['p(95)<500'] } };
const base = __ENV.BASE_URL || 'http://localhost:8080';
const code = __ENV.SHORT_CODE || 'seed-link';
export default function () { const r = http.get(`${base}/${code}`, { redirects: 0 }); latency.add(r.timings.duration); errors.add(r.status !== 302); check(r, { 'redirects with 302': x => x.status === 302 }); }
