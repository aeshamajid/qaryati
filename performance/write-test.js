import http from 'k6/http';
import encoding from 'k6/encoding';
import { check, fail, sleep } from 'k6';

/*
 * Write performance test for the Qaryati content endpoints.
 *
 * Writes (POST/PUT/DELETE) require an ADMIN or EDITOR account with HTTP Basic Auth;
 * DELETE requires ADMIN. Credentials are passed as k6 environment variables and are
 * never stored in this file:
 *
 *   k6 run -e ADMIN_EMAIL=admin@example.com -e ADMIN_PASSWORD=secret performance/write-test.js
 *
 * The test needs at least one governorate and one source in the database
 * (run scripts/dev-seed-content.sql on a local database). setup() creates its own
 * test village and teardown() deletes it, so existing data is not changed.
 */

export const options = {
    stages: [
        { duration: '30s', target: 5 },
        { duration: '1m', target: 5 },
        { duration: '30s', target: 0 },
    ],
    thresholds: {
        http_req_failed: ['rate<0.01'],
        http_req_duration: ['p(95)<500'],
        checks: ['rate>0.99'],
    },
};

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8081';
const EMAIL = __ENV.ADMIN_EMAIL;
const PASSWORD = __ENV.ADMIN_PASSWORD;

function authParams(tag) {
    return {
        headers: {
            'Content-Type': 'application/json',
            Authorization: `Basic ${encoding.b64encode(`${EMAIL}:${PASSWORD}`)}`,
        },
        tags: { name: tag },
    };
}

export function setup() {
    if (!EMAIL || !PASSWORD) {
        fail('Set ADMIN_EMAIL and ADMIN_PASSWORD with -e (an ADMIN account is required).');
    }

    const governorates = http.get(`${BASE_URL}/api/v1/governorates`).json();
    const sources = http.get(`${BASE_URL}/api/v1/sources`).json();
    if (!governorates.length || !sources.length) {
        fail('No governorates or sources found. Run scripts/dev-seed-content.sql first.');
    }

    const village = http.post(
        `${BASE_URL}/api/v1/villages`,
        JSON.stringify({
            governorateId: governorates[0].id,
            nameAr: `قرية اختبار الأداء ${Date.now()}`,
            nameEn: 'k6 Write Test Village',
        }),
        authParams('POST /villages'),
    );
    if (village.status !== 201) {
        fail(`Could not create the test village (status ${village.status}): ${village.body}`);
    }

    return { villageId: village.json('id'), sourceId: sources[0].id };
}

export default function (data) {
    const base = `${BASE_URL}/api/v1/villages/${data.villageId}`;

    // A different year per virtual user avoids the unique (village, year, type, source) constraint.
    const year = 1000 + __VU * 150 + (__ITER % 150);

    const created = http.post(
        `${base}/population-records`,
        JSON.stringify({
            referenceYear: year,
            populationCount: 1000 + __ITER,
            recordType: 'ESTIMATE',
            sourceId: data.sourceId,
        }),
        authParams('POST /population-records'),
    );
    check(created, { 'population record created (201)': (r) => r.status === 201 });

    if (created.status === 201) {
        const recordId = created.json('id');

        const updated = http.put(
            `${base}/population-records/${recordId}`,
            JSON.stringify({
                referenceYear: year,
                populationCount: 2000 + __ITER,
                recordType: 'ESTIMATE',
                sourceId: data.sourceId,
            }),
            authParams('PUT /population-records/{id}'),
        );
        check(updated, { 'population record updated (200)': (r) => r.status === 200 });

        const deleted = http.del(
            `${base}/population-records/${recordId}`,
            null,
            authParams('DELETE /population-records/{id}'),
        );
        check(deleted, { 'population record deleted (204)': (r) => r.status === 204 });
    }

    const event = http.post(
        `${base}/historical-events`,
        JSON.stringify({
            title: `k6 event ${__VU}-${__ITER}`,
            description: 'Created by the k6 write performance test.',
            eventYear: year,
            sourceId: data.sourceId,
        }),
        authParams('POST /historical-events'),
    );
    check(event, { 'historical event created (201)': (r) => r.status === 201 });

    if (event.status === 201) {
        const deleted = http.del(
            `${base}/historical-events/${event.json('id')}`,
            null,
            authParams('DELETE /historical-events/{id}'),
        );
        check(deleted, { 'historical event deleted (204)': (r) => r.status === 204 });
    }

    sleep(1);
}

export function teardown(data) {
    http.del(`${BASE_URL}/api/v1/villages/${data.villageId}`, null, authParams('DELETE /villages/{id}'));
}
