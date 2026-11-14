import http from 'k6/http';
import { check, sleep } from 'k6';

export const options = {
    stages: [
        { duration: '30s', target: 5 },
        { duration: '1m', target: 5 },
        { duration: '30s', target: 0 },
    ],
    thresholds: {
        http_req_failed: ['rate<0.01'],
        http_req_duration: ['p(95)<500'],
    },
};

const BASE_URL = 'http://localhost:8081';

export default function () {
    const governorates = http.get(`${BASE_URL}/api/v1/governorates`);
    check(governorates, {
        'Governorates status is 200': (r) => r.status === 200,
    });

    const sources = http.get(`${BASE_URL}/api/v1/sources`);
    check(sources, {
        'Sources status is 200': (r) => r.status === 200,
    });

    sleep(1);
}