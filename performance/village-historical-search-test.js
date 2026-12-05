import http from 'k6/http';
import { check, sleep } from 'k6';

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8081';

export const options = {
    stages: [
        { duration: '30s', target: 5 },
        { duration: '1m', target: 5 },
        { duration: '30s', target: 0 },
    ],
    thresholds: {
        http_req_failed: ['rate<0.01'],
        http_req_duration: ['p(95)<500'],
        checks: ['rate==1'],
    },
};

const CASES = [
    { term: 'Sebaste', expected: 'Sebastia' },
    { term: 'Asiret el Hatab', expected: 'Asira ash-Shamaliya' },
    { term: 'SEBASTE', expected: 'Sebastia' },
    { term: 'asiret el hatab', expected: 'Asira ash-Shamaliya' },
];

export default function () {
    const item = CASES[Math.floor(Math.random() * CASES.length)];

    const response = http.get(
        `${BASE_URL}/api/v1/villages?search=${encodeURIComponent(item.term)}&status=pending&governorateId=1&page=0&size=1`,
        { tags: { name: 'GET /villages (historical search)' } }
    );

    check(response, {
        'status is 200': (r) => r.status === 200,
        'exactly one village': (r) =>
            r.json('page.totalElements') === 1,
        'correct village returned': (r) =>
            r.json('content.0.nameEn') === item.expected,
        'no duplicate results': (r) =>
            r.json('content').length === 1,
    });

    sleep(1);
}