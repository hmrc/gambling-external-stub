# MGD Business Search

**GET**

```
/gambling/registered-business/{regime}/{postCode}?pageNo={pageNo}&pageSize={pageSize}
```

Full URL:

```
http://localhost:10405/rds-datacache-proxy/gambling/registered-business/{regime}/{postCode}
```

Controller mapping:

`uk.gov.hmrc.gamblingexternalstub.controllers.rdsDataCacheProxy.MGDBusinessSearchController.getMGDBusinessSearch(regime: String, postCode: String, pageNo: Int, pageSize: Int)`

Query parameters:

| Parameter  | Type | Default | Description                |
|------------|------|---------|----------------------------|
| `pageNo`   | Int  | 1       | Page number (1-based)      |
| `pageSize` | Int  | 10      | Number of records per page |

---

## Regime validation

The `regime` path segment is validated against the `Regime` enum before the postcode is inspected.

Only the following regime is supported (case-insensitive):

| Value | Regime             |
|-------|--------------------|
| `mgd` | Machine Games Duty |

Any other value returns:

```
400 BAD_REQUEST
```

```json
{
  "code": "INVALID_REGIME",
  "message": "regime must be mgd"
}
```

---

## Postcode convention

Once the regime is valid, the stub derives its behaviour from the
postcode. The postcode is trimmed and converted to uppercase.

The following postcodes control the HTTP status and total number
of records returned by the stub.

| Postcode    | Status | Total records | Description                |
|-------------|--------|---------------|----------------------------|
| `SW1A 1AA`  | 200    | 26            | Multiple pages             |
| `SW1A 2AA`  | 200    | 0             | No registered businesses   |
| `SW1A 3AA`  | 500    | n/a           | Unexpected error           |
| `SW1A 4AA`  | 200    | 3             | Missing trading names      |
| `SW1A 5AA`  | 400    | n/a           | Invalid postcode response  |
| `G1 1AA`    | 200    | 25            | Multiple pages             |
| `G5 8NP`    | 200    | 3             | Single page                |
| `S1 1SS`    | 200    | 6             | Small result set           |
| Other       | 200    | 0             | No registered businesses   |
The response returns a paginated slice based on `pageNo` and`pageSize`.

`SW1A 5AA` simulates an invalid postcode error response, even though
the postcode itself has a valid format.

Spaces in postcodes must be URL encoded as `%20`.

---

## Item structure

Each registered business item has the following fields:

| Field          | Type           | Description              |
|----------------|----------------|--------------------------|
| `businessName` | Option[String] | Registered business name |
| `tradingName`  | Option[String] | Trading name             |
| `address`      | Option[String] | Business address         |

Records are generated using the following convention:

- Business name: `Business i`
- Trading name: `Trading i`
- Address: `i Business Street, {postCode}`

Trading names are populated for odd-numbered records and omitted
for even-numbered records.

For postcode `SW1A 4AA`, all records are returned without trading names.

The current stub records always contain a business name and address.

## Response structure

| Field        | Type                       | Description                  |
|--------------|----------------------------|------------------------------|
| `items`      | Seq[MGDBusinessSearchItem] | Paginated registered businesses |
| `totalRows`  | BigDecimal                 | Total matching records       |
| `searchDate` | Option[LocalDate]          | Date the search was performed |

The search date is generated using `LocalDate.now()` and returned in ISO local date format (`yyyy-MM-dd`).

Optional fields are omitted from the JSON response when their value is `None`.

---

## Behaviour

### 400 - Invalid regime

Request:

```
GET /gambling/registered-business/INVALID/SW1A%201AA
```

Response:

```
400 BAD_REQUEST
```

```json
{
  "code": "INVALID_REGIME",
  "message": "regime must be mgd"
}
```

---

### 400 - Invalid postcode

Request:

```
GET /gambling/registered-business/mgd/SW1A%205AA
```

Response:

```
400 BAD_REQUEST
```

```json
{
  "code": "INVALID_POSTCODE",
  "message": "Invalid Postcode"
}
```

---

### 200 - No registered businesses found

Request:

```
GET /gambling/registered-business/mgd/SW1A%202AA
```

Response:

```
200 OK
```

```json
{
  "items": [],
  "totalRows": 0,
  "searchDate": "2026-12-10"
}
```

A postcode with no matching registered businesses returns
`200 OK` with an empty `items` array and `totalRows` equal to 0.

---

---

### 500 - Unexpected error

Request:

```
GET /gambling/registered-business/mgd/SW1A%203AA
```

Response:

```
500 INTERNAL_SERVER_ERROR
```

```json
{
  "code": "UNEXPECTED_ERROR",
  "message": "Unexpected error occurred"
}
```

---

### 200 - Small result set (3 records, fits one page)

Request:

```
GET /gambling/registered-business/mgd/G5%208NP
```

Response:

```
200 OK
```

```json
{
  "items": [
    {
      "businessName": "Business 1",
      "tradingName": "Trading 1",
      "address": "1 Business Street, G5 8NP"
    },
    {
      "businessName": "Business 2",
      "address": "2 Business Street, G5 8NP"
    },
    {
      "businessName": "Business 3",
      "tradingName": "Trading 3",
      "address": "3 Business Street, G5 8NP"
    }
  ],
  "totalRows": 3,
  "searchDate": "2026-12-10"
}
```

---

### 200 - Records without trading names

Request:

```
GET /gambling/registered-business/mgd/SW1A%204AA
```

Response:

```
200 OK
```

```json
{
  "items": [
    {
      "businessName": "Business 1",
      "address": "1 Business Street, SW1A 4AA"
    },
    {
      "businessName": "Business 2",
      "address": "2 Business Street, SW1A 4AA"
    },
    {
      "businessName": "Business 3",
      "address": "3 Business Street, SW1A 4AA"
    }
  ],
  "totalRows": 3,
  "searchDate": "2026-12-10"
}
```

---

### 200 - Large result set with pagination (26 records)

Request - page 1 of 3:

```
GET /gambling/registered-business/mgd/SW1A%201AA?pageNo=1&pageSize=10
```

Response:

```
200 OK
```

```json
{
  "items": [
    {
      "businessName": "Business 1",
      "tradingName": "Trading 1",
      "address": "1 Business Street, SW1A 1AA"
    },
    {
      "businessName": "Business 2",
      "address": "2 Business Street, SW1A 1AA"
    },
    {
      "businessName": "Business 3",
      "tradingName": "Trading 3",
      "address": "3 Business Street, SW1A 1AA"
    },
    {
      "businessName": "Business 4",
      "address": "4 Business Street, SW1A 1AA"
    },
    {
      "businessName": "Business 5",
      "tradingName": "Trading 5",
      "address": "5 Business Street, SW1A 1AA"
    },
    {
      "businessName": "Business 6",
      "address": "6 Business Street, SW1A 1AA"
    },
    {
      "businessName": "Business 7",
      "tradingName": "Trading 7",
      "address": "7 Business Street, SW1A 1AA"
    },
    {
      "businessName": "Business 8",
      "address": "8 Business Street, SW1A 1AA"
    },
    {
      "businessName": "Business 9",
      "tradingName": "Trading 9",
      "address": "9 Business Street, SW1A 1AA"
    },
    {
      "businessName": "Business 10",
      "address": "10 Business Street, SW1A 1AA"
    }
  ],
  "totalRows": 26,
  "searchDate": "2026-12-10"
}
```

Pagination behaviour:

| Page number | Page size | Items returned | Total rows |
|-------------|-----------|----------------|------------|
| 1           | 10        | 10             | 26         |
| 2           | 10        | 10             | 26         |
| 3           | 10        | 6              | 26         |
| 4           | 10        | 0              | 26         |

`totalRows` always reflects the full count regardless of the page requested. The caller uses this to determine how many pages exist.

---

### 200 - Empty result set for an out-of-range page

Request:

```
GET /gambling/registered-business/mgd/SW1A%201AA?pageNo=4&pageSize=10
```

Response:

```
200 OK
```

```json
{
  "items": [],
  "totalRows": 26,
  "searchDate": "2026-12-10"
}
```

An out-of-range page returns an empty `items` array while retaining the total number of matching records.

An unknown postCode returns `200 OK` with an empty`items` array and `totalRows` equal to 0.

The `searchDate` values shown in the response examples are illustrative.

---

## Example curl

### Successful search

```
curl "http://localhost:10405/rds-datacache-proxy/gambling/registered-business/mgd/SW1A%201AA"
```

### Pagination - page 2

```
curl "http://localhost:10405/rds-datacache-proxy/gambling/registered-business/mgd/SW1A%201AA?pageNo=2&pageSize=10"
```

### Pagination - page 3

```
curl "http://localhost:10405/rds-datacache-proxy/gambling/registered-business/mgd/SW1A%201AA?pageNo=3&pageSize=10"
```

### Missing trading names

```
curl "http://localhost:10405/rds-datacache-proxy/gambling/registered-business/mgd/SW1A%204AA"
```

### No registered businesses found

```
curl "http://localhost:10405/rds-datacache-proxy/gambling/registered-business/mgd/SW1A%202AA"
```

### Invalid postcode

```
curl "http://localhost:10405/rds-datacache-proxy/gambling/registered-business/mgd/SW1A%205AA"
```

### Unexpected error

```
curl "http://localhost:10405/rds-datacache-proxy/gambling/registered-business/mgd/SW1A%203AA"
```
