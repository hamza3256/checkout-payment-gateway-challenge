# Design Considerations & Assumptions

## Architecture

The solution follows a layered architecture with clear separation of concerns:

- **Controller** (`PaymentGatewayController`) — Thin HTTP layer. Accepts requests, delegates to the service, and maps the outcome to the correct HTTP status code.
- **Service** (`PaymentGatewayService`) — Contains all business logic: input validation, bank communication orchestration, response construction, and storage.
- **Client** (`BankClient`) — Isolates the HTTP integration with the acquiring bank simulator behind a dedicated component, making it independently testable and mockable.
- **Repository** (`PaymentsRepository`) — In-memory store backed by `ConcurrentHashMap`. Thread-safe for concurrent web requests.

## Key Design Decisions

### Validation-first, fail-fast

All input fields are validated before any call is made to the acquiring bank. If validation fails the request is immediately rejected with HTTP 400 and a `Rejected` status. This avoids unnecessary network calls and ensures invalid data never reaches the bank.

### Card number and CVV as String

Card numbers and CVVs are accepted and handled as `String` rather than numeric types because:
- Card numbers can be up to 19 digits, exceeding the range of `int`.
- CVVs can have leading zeros (e.g. `"012"`), which would be lost with an `int`.
- Length and character validation is straightforward on strings.

### Sensitive data masking

The `PostPaymentRequest.toString()` method masks the full card number (showing only the last four digits) and completely hides the CVV. This prevents accidental leakage of sensitive payment data into application logs — a critical PCI-DSS consideration even in a simplified exercise.

### Distinct response models per operation

`PostPaymentResponse` is the response for `POST /payment` and is also the internal storage model. `GetPaymentResponse` is the response for `GET /payment/{id}`. The service maps from the stored `PostPaymentResponse` to a `GetPaymentResponse` on retrieval. Although both currently have the same fields, keeping them separate means the POST and GET contracts can evolve independently without coupling.

### Separate bank request/response models

`BankPaymentRequest` and `BankPaymentResponse` are distinct from the merchant-facing request/response models. This decouples the gateway's public API contract from the bank simulator's wire format (e.g. the bank expects `expiry_date` as `"MM/YYYY"`, while the gateway accepts `expiry_month` and `expiry_year` separately).

### HTTP status codes

| Scenario | HTTP Status |
|---|---|
| Payment authorized or declined | 200 OK |
| Validation failure (rejected) | 400 Bad Request |
| Payment not found on retrieval | 404 Not Found |
| Bank simulator unavailable (503) | 502 Bad Gateway |

Authorized and Declined are both successful processing outcomes (the bank responded), so they both return 200. The `status` field in the response body distinguishes them.

### Thread-safe in-memory storage

Although the requirements allow a simple in-memory store, the repository uses `ConcurrentHashMap` instead of `HashMap` because the Spring web container processes requests concurrently. This avoids data corruption or lost writes at negligible cost.

## Assumptions

1. **Currency codes** — The requirement states "no more than 3 currency codes". I chose USD, GBP, and EUR as the supported set.
2. **Expiry date** — "Value must be in the future" is interpreted as: the expiry month/year must not be before the current month. A card expiring in the current month is still valid (standard industry behavior — cards are valid through the last day of the expiry month).
3. **Amount** — Must be a positive integer (> 0). A zero or negative amount has no practical meaning for a payment.
4. **Rejected payments are not stored** — The requirements state "No payment could be created" for rejected requests, so they are not persisted in the repository and have no ID.
5. **Bank errors (503)** — The bank simulator returns 503 for cards ending in `0`. Since this is neither an authorization nor a decline, the gateway surfaces it as HTTP 502 (Bad Gateway) with an error message rather than fabricating a payment status.
6. **No authentication** — The exercise does not mention merchant authentication, so no API key or token mechanism is implemented.
