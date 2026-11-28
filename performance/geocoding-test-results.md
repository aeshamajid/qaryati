# Qaryati - Geocoding API Test Results

## 1. Test Overview

The Geocoding API was tested using Apidog to verify that the application can retrieve geographic coordinates for Palestinian villages.

## 2. Request Details

- **Method:** GET
- **Endpoint:** `/api/v1/geocoding`
- **Village Name:** بيتا
- **Governorate:** نابلس
- **Authentication:** Basic Auth with an `ADMIN` or `EDITOR` account. Since the security module was merged,
  anonymous requests return 401 and other roles return 403.

## 3. Actual Response

**HTTP Status:** 200 OK

```json
{
  "latitude": 32.142272,
  "longitude": 35.2856583
}
```

**Observed Response Time:** 1.07 seconds

## 4. Result

The request completed successfully and returned the expected latitude and longitude for Beita.

This confirms that the application can communicate with the Nominatim geocoding service and return geographic coordinates through its REST API.

A repeated request for the same village is served from the cache without calling Nominatim.
In a local check on 2026-11-28, the first request took about 1.0 s and the cached repeat took about 0.15 s.

## 5. Notes

The response validation warnings in Apidog were caused by a mismatch between the configured API specification and the actual successful response. They did not indicate a failure of the geocoding request.