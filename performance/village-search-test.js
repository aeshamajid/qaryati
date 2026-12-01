// k6 test: village search and listing (public, no authentication).
//
// The most common user action: listing villages and searching them by name,
// with filtering, sorting and pagination.
//
// Run (application must be running on BASE_URL, real dataset loaded):
//   k6 run performance/village-search-test.js
//   k6 run --summary-export performance/results/village-search.json performance/village-search-test.js

import http from 'k6/http';
import { check, sleep } from 'k6';

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8081';

export const options = {
    stages: [
        { duration: '30s', target: 5 },  // ramp up to 5 virtual users
        { duration: '1m', target: 5 },   // hold
        { duration: '30s', target: 0 },  // ramp down
    ],
    thresholds: {
        http_req_failed: ['rate<0.01'],     // less than 1% errors
        http_req_duration: ['p(95)<500'],   // 95% of requests under 500 ms
    },
};

// Search terms from the real dataset, plus one with no match.
const SEARCH_TERMS = ['Sebastia', 'Burqa', 'Awarta', 'Asira', "Jamma'in", 'sha', 'a', 'NoSuchVillage'];

const SORTS = [
    'sortBy=nameEn&direction=asc',
    'sortBy=nameEn&direction=desc',
    'sortBy=createdAt&direction=desc',
];

function pick(list) {
    return list[Math.floor(Math.random() * list.length)];
}

export default function () {
    // 1. List villages, first page, default sort
    const list = http.get(`${BASE_URL}/api/v1/villages?page=0&size=10`, {
        tags: { name: 'GET /villages (list)' },
    });
    check(list, {
        'list: status 200': (r) => r.status === 200,
        'list: has page info': (r) => r.json('page') !== null,
    });

    // 2. Search by name, with a random sort
    const term = encodeURIComponent(pick(SEARCH_TERMS));
    const search = http.get(
        `${BASE_URL}/api/v1/villages?search=${term}&page=0&size=10&${pick(SORTS)}`,
        { tags: { name: 'GET /villages?search' } },
    );
    check(search, {
        'search: status 200': (r) => r.status === 200,
        'search: content is a list': (r) => Array.isArray(r.json('content')),
    });

    // 3. Filter by verification status, second page size
    const filtered = http.get(`${BASE_URL}/api/v1/villages?status=PENDING&page=0&size=5`, {
        tags: { name: 'GET /villages?status' },
    });
    check(filtered, { 'filter: status 200': (r) => r.status === 200 });

    sleep(1);
}