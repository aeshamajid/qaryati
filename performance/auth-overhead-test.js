import http from 'k6/http';
import { check } from 'k6';
import encoding from 'k6/encoding';

// Isolates the cost of authentication.
// Both scenarios call the same public endpoint (GET /api/v1/governorates). The only
// difference is that the second scenario sends an HTTP Basic header, so Spring Security
// authenticates the request. Any difference in response time is the authentication cost.
//
// Run:
//   k6 run -e ADMIN_EMAIL=<email> -e ADMIN_PASSWORD=<password> performance/auth-overhead-test.js

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8081';
const VUS = Number(__ENV.VUS || 10);
const DURATION = __ENV.DURATION || '30s';

const AUTH_HEADER = {
    Authorization: 'Basic ' + encoding.b64encode(`${__ENV.ADMIN_EMAIL}:${__ENV.ADMIN_PASSWORD}`),
};

export const options = {
    scenarios: {
        anonymous: {
            executor: 'constant-vus',
            vus: VUS,
            duration: DURATION,
            exec: 'anonymous',
        },
        authenticated: {
            executor: 'constant-vus',
            vus: VUS,
            duration: DURATION,
            startTime: DURATION, // runs after the anonymous scenario, never at the same time
            exec: 'authenticated',
        },
    },
    thresholds: {
        'http_req_failed': ['rate<0.01'],
        'http_req_duration{scenario:anonymous}': ['p(95)<500'],
        'http_req_duration{scenario:authenticated}': ['p(95)<500'],
        'http_reqs{scenario:anonymous}': ['count>0'],
        'http_reqs{scenario:authenticated}': ['count>0'],
    },
    summaryTrendStats: ['avg', 'med', 'p(90)', 'p(95)', 'max'],
};

export function anonymous() {
    const res = http.get(`${BASE_URL}/api/v1/governorates`);
    check(res, { 'anonymous 200': (r) => r.status === 200 });
}

export function authenticated() {
    const res = http.get(`${BASE_URL}/api/v1/governorates`, { headers: AUTH_HEADER });
    check(res, { 'authenticated 200': (r) => r.status === 200 });
}
