# ShopFlow — Customer Order API Specification

> Thay đổi đang phát triển SF-160 bổ sung lựa chọn size trong đơn hàng. Xem
> [contract size và sản phẩm liên quan](./api-product-sizes-spec.md).

**Phiên bản:** 1.7 (authenticated ownership SF-148)
**Ngày cập nhật:** 06/11/2026

> SF-148 đã triển khai authenticated checkout trong source: owner lấy từ phiên,
> gán trong transaction và không có owner field ở JSON. Production chỉ đổi sau
> release được duyệt. Xem [Customer Identity Contract](api-customer-identity-spec.md).

**Liên quan:**
- [SF-3: Create Customer Order](https://tuanwork.atlassian.net/browse/SF-3)
- [SF-46: Fix Customer Order Validation and Payment Handoff Gaps](https://tuanwork.atlassian.net/browse/SF-46)
- [SF-44: Define Customer Order API Contract](https://tuanwork.atlassian.net/browse/SF-44)
- [SF-12: Define Order Data Model](https://tuanwork.atlassian.net/browse/SF-12)
- [SF-11: Implement Stock Validation and Reservation](https://tuanwork.atlassian.net/browse/SF-11)
- [SF-35: Implement Order Creation Flow](https://tuanwork.atlassian.net/browse/SF-35)
- [SF-43: Implement Order Creation Frontend](https://tuanwork.atlassian.net/browse/SF-43)
- [SF-13: Verify Customer Order Scenarios](https://tuanwork.atlassian.net/browse/SF-13)
- [`database-schema.md`](./database-schema.md) — Database schema reference
- [`database-schema.sql`](./database-schema.sql) — DDL PostgreSQL
- [`SRS.md`](./SRS.md) — FR-02, BR-01 đến BR-04, BR-15
- [`api-product-catalog-spec.md`](./api-product-catalog-spec.md) — Product Catalog (read model trước khi đặt hàng)

---

## Mục lục

1. [Tổng quan](#1-tổng-quan)
2. [POST /orders](#2-post-orders)
3. [Stock validation và reservation](#3-stock-validation-và-reservation)
4. [Concurrency](#4-concurrency)
5. [Error responses](#5-error-responses)
6. [Database Reference](#6-database-reference)
7. [Implementation Notes](#7-implementation-notes)
8. [Test Cases](#8-test-cases)
9. [Version History](#9-version-history)

---

## 1. Tổng quan

Cung cấp API tạo customer order — khách hàng gửi danh sách sản phẩm và thông tin
giao hàng; hệ thống kiểm tra available stock, tạo order `PENDING_PAYMENT`, snapshot
giá/tên, và reserve inventory theo quantity (all-or-nothing).

Tài liệu này là API contract được duy trì trong repository. Kết quả kiểm tra
và lệnh chạy nằm trong [QA Customer Order](./qa-customer-order.md).

### Quyền truy cập và CSRF

- Guest xem/thêm giỏ tự do nhưng `POST /orders` cần phiên hợp lệ. CUSTOMER,
  WAREHOUSE, SHOP_OWNER và demo đều được mua; owner lấy từ principal nội bộ.
- `POST /orders` vẫn yêu cầu cookie `XSRF-TOKEN` và header `X-XSRF-TOKEN`
  chứa cùng giá trị. Thiếu/sai CSRF bị từ chối trước side effect; guest có token
  hợp lệ vẫn401. Client không gửi `accountUserId`, `userId` hoặc `role`; root
  field ngoài schema bị400. Customer email có thể khác email account.
- Client gọi `GET /auth/session` trước khi gửi đơn và giữ cookie được cấp. Nếu
  chưa có cookie token, response từ chối request ghi thiếu token cũng cấp
  `XSRF-TOKEN`; client giữ cookie rồi gửi lại với header đúng. Vòng cookie/header
  được kiểm tra trong [QA Authorization](./qa-authorization.md).
- Frontend cùng origin dùng Axios để gửi cookie/header. Token phải được lấy
  lại sau khi đăng nhập hoặc đăng xuất; xem [xác thực](./api-authentication-spec.md)
  và [phân quyền](./api-authorization-spec.md).
- Backend local dùng URL bên dưới; qua frontend production dùng
  `POST /api/orders`. Lỗi CSRF không dùng error shape nghiệp vụ ở mục 5.

### Phạm vi nghiệp vụ

Giá và amount là số nguyên theo đơn vị VND. Các field khai báo integer không
chấp nhận số có phần lẻ hoặc số được gửi dưới dạng JSON string.

| Thuộc tính | Giá trị |
|---|---|
| Base URL | `http://localhost:8080` |
| Content-Type | `application/json` |
| Currency | `VND` |
| Phạm vi | Create order only (`POST /orders`). Payment, delivery, cancel ngoài scope SF-3/SF-44. |

**Quy tắc nghiệp vụ cốt lõi (FR-02):**

- Request phải có customer name, receiver name/phone, address line, city, và ít nhất một item `quantity > 0`.
- Email, customer phone, district là optional.
- Trước khi persist: kiểm tra available stock cho **mọi** item.
- Thiếu stock ở bất kỳ item nào → **không** tạo order, order item, reservation, hay stock movement.
- Thành công → order `PENDING_PAYMENT`, `delivery_status = NONE`, reserve đúng quantity trong cùng transaction.
- Snapshot `product_name`, `unit_price`, customer và shipping fields tại thời điểm tạo.
- `totalAmount` = `SUM(unitPrice × quantity)` của các order item.
- `totalAmount` tối đa là `9,999,999,999` VND để khớp `NUMERIC(12,2)` và quy tắc whole-VND.
- `paymentMethod` trong MVP chỉ nhận `CARD`; `COD` bị từ chối vì COD workflow
  chưa thuộc baseline.
- Response tối thiểu có order identifier và status để tiếp tục payment (SF-4).

---

## 2. POST /orders

Tạo order mới từ danh sách product và thông tin giao hàng.

### Request

**Body:**

```json
{
  "customer": {
    "fullName": "Nguyen Van A",
    "email": "a@example.com",
    "phone": "0901234567"
  },
  "shippingAddress": {
    "receiverName": "Nguyen Van A",
    "phone": "0901234567",
    "addressLine": "123 Nguyen Hue",
    "district": "District 1",
    "city": "Ho Chi Minh"
  },
  "paymentMethod": "CARD",
  "items": [
    {
      "productId": 1,
      "quantity": 2
    },
    {
      "productId": 3,
      "quantity": 1
    }
  ]
}
```

**Request fields:**

| Field | Type | Required | Notes |
|---|---|---|---|
| `customer` | object | yes | Snapshot khách hàng lúc đặt |
| `customer.fullName` | string | yes | → `orders.customer_name`; non-blank, tối đa 255 ký tự |
| `customer.email` | string or omit/null | no | → `orders.customer_email`; đúng định dạng email, tối đa 255 ký tự |
| `customer.phone` | string or omit/null | no | → `orders.customer_phone`; tối đa 20 ký tự |
| `shippingAddress` | object | yes | Địa chỉ giao |
| `shippingAddress.receiverName` | string | yes | → `orders.receiver_name`; non-blank, tối đa 255 ký tự |
| `shippingAddress.phone` | string | yes | → `orders.receiver_phone`; non-blank, tối đa 20 ký tự |
| `shippingAddress.addressLine` | string | yes | → `orders.address_line`; non-blank, tối đa 500 ký tự |
| `shippingAddress.district` | string or omit/null | no | → `orders.district`; tối đa 100 ký tự |
| `shippingAddress.city` | string | yes | → `orders.city`; non-blank, tối đa 100 ký tự |
| `paymentMethod` | string enum | yes | Chỉ `CARD` → `orders.payment_method`; `COD` bị từ chối trong MVP. |
| `items` | array | yes | Ít nhất 1 phần tử |
| `items[].productId` | number (long) | yes | JSON integer; không nhận fraction/string; `products.id`; mỗi `productId` chỉ xuất hiện **một lần** trong `items` |
| `items[].quantity` | number (int) | yes | JSON integer `> 0`; không nhận fraction/string |

**Không chấp nhận từ client (server tự tính / snapshot):**

- `unitPrice`, `productName`, `totalAmount`
- `status`, `deliveryStatus`, order `id`
- `customerId` (MVP: guest checkout; `orders.customer_id` = null)

### Response: `201 Created`

```json
{
  "id": 42,
  "orderRef": "3f2a1c9e-7b44-4d1a-9f0e-5c8d2a6b1e73",
  "status": "PENDING_PAYMENT",
  "deliveryStatus": "NONE",
  "paymentMethod": "CARD",
  "totalAmount": 46970000,
  "customer": {
    "fullName": "Nguyen Van A",
    "email": "a@example.com",
    "phone": "0901234567"
  },
  "shippingAddress": {
    "receiverName": "Nguyen Van A",
    "phone": "0901234567",
    "addressLine": "123 Nguyen Hue",
    "district": "District 1",
    "city": "Ho Chi Minh"
  },
  "items": [
    {
      "productId": 1,
      "productName": "iPhone 15",
      "unitPrice": 19990000,
      "quantity": 2,
      "lineTotal": 39980000
    },
    {
      "productId": 3,
      "productName": "AirPods Pro",
      "unitPrice": 6990000,
      "quantity": 1,
      "lineTotal": 6990000
    }
  ],
  "createdAt": "2026-07-13T10:15:30.000Z"
}
```

**Response fields:**

| Field | Type | Source | Notes |
|---|---|---|---|
| `id` | number (long) | `orders.id` | BIGSERIAL PK; định danh nội bộ, không dùng cho đường thanh toán |
| `orderRef` | string (UUID) | `orders.order_ref` | Tham chiếu không đoán được, dùng cho payment |
| `status` | string enum | `orders.status` | Luôn `PENDING_PAYMENT` khi create thành công |
| `deliveryStatus` | string enum | `orders.delivery_status` | Luôn `NONE` khi create |
| `paymentMethod` | string enum | `orders.payment_method` | Luôn là `CARD` khi create thành công |
| `totalAmount` | number | `orders.total_amount` | NUMERIC(12,2); số nguyên VND; = sum line totals; tối đa `9,999,999,999` |
| `customer.*` | object | snapshot columns | Echo thông tin đã lưu |
| `shippingAddress.*` | object | snapshot columns | Echo thông tin đã lưu; `district` có thể `null` |
| `items[].productId` | number (long) | `order_items.product_id` | |
| `items[].productName` | string | `order_items.product_name` | Snapshot từ `products.name` |
| `items[].unitPrice` | number | `order_items.unit_price` | Snapshot số nguyên VND từ `products.price` |
| `items[].quantity` | number (int) | `order_items.quantity` | |
| `items[].lineTotal` | number | computed | `unitPrice * quantity` theo VND (không lưu cột riêng) |
| `createdAt` | string (ISO-8601) | `orders.created_at` | UTC |

**Side effects khi 201 (cùng một DB transaction):**

1. Insert `orders` (`status = PENDING_PAYMENT`, `delivery_status = NONE`), sinh `order_ref` UUID.
2. Insert `order_items` với snapshot name/price.
3. Với mỗi item: `inventory_items.reserved_stock += quantity`.
4. Với mỗi item: insert `stock_movements` (`type = ORDER_RESERVED`, `reference_type = ORDER`, `reference_id = order.id`).
5. **Không** giảm `on_hand_stock` (BR-04).

---

## 3. Stock validation và reservation

### Available stock

Tính runtime (không lưu DB), giống catalog:

```text
available_stock = on_hand_stock - reserved_stock
```

| Điều kiện | Ý nghĩa |
|---|---|
| Product `active = true` và có `inventory_items` | Dùng công thức trên |
| Product không tồn tại | Invalid product → reject request |
| Product `active = false` | Coi như không bán → reject request |
| Không có row `inventory_items` | `available_stock = 0` → insufficient nếu `quantity > 0` |

### Validation order (trước khi ghi)

1. Validate schema/body (required fields, `quantity > 0`, `paymentMethod` enum, không duplicate `productId`, `items` non-empty).
2. Load products + inventory cho mọi `productId` trong request.
3. Reject nếu bất kỳ product missing/inactive.
4. Reject nếu bất kỳ item có `quantity > available_stock` (liệt kê **tất cả** item thiếu trong một response — FR-02.8).
5. Chỉ khi tất cả pass → persist order + reserve trong **một transaction**.

### Atomicity (BR-03)

Order nhiều item: fail một item → fail toàn bộ request. Không partial order, không partial reserve.

---

## 4. Concurrency

**Expectation (chống over-reservation):**

Hai (hoặc nhiều) `POST /orders` đồng thời cùng tranh available stock của một product **không** được làm `reserved_stock` vượt quá `on_hand_stock`, và không được tạo order khi sau khi khóa dữ liệu stock không còn đủ.

**Cách đáp ứng expectation (bắt buộc cho implementer SF-11 / SF-35):**

1. Toàn bộ validate-final + insert order/items + tăng `reserved_stock` + insert `ORDER_RESERVED` movements chạy trong **một database transaction**.
2. Khóa các row `inventory_items` liên quan trước khi đọc available stock lần cuối, ví dụ `SELECT … FOR UPDATE` theo `product_id` (hoặc `UPDATE … WHERE … AND (on_hand_stock - reserved_stock) >= :qty` với kiểm tra row count).
3. Nếu sau khi khóa, stock không đủ → rollback transaction, trả error insufficient stock (giống case tuần tự).
4. Commit chỉ khi mọi item đã reserve thành công.

**Không chấp nhận:** đọc stock không khóa, rồi insert order, rồi update reserved — khoảng trống giữa read và write cho phép over-reservation.

> Ghi chú: SF-11 từng nêu limitation MVP về race. Contract này **chốt expectation** phải chống over-reservation; implementation SF-11/SF-35 bám section này.

---

## 5. Error responses

Error shape thống nhất với catalog (`message` + `status`). Order API luôn trả các
collection chi tiết; collection không áp dụng cho lỗi hiện tại có giá trị rỗng.

```json
{
  "message": "…",
  "status": 400,
  "unavailableProductIds": [],
  "insufficientItems": [],
  "fieldErrors": {}
}
```

### 5.1 Validation / bad request — `400 Bad Request`

| Case | `message` (ví dụ) | Chi tiết thêm |
|---|---|---|
| Missing/blank/too-long field | `Invalid order request` | `fieldErrors: { "field.path": "reason" }` |
| Fraction/string cho `productId` hoặc `quantity` | `Malformed request body` | Không coercion/truncation |
| `quantity` ≤ 0 hoặc không phải integer dương | `Invalid item quantity` | |
| `items` rỗng | `Order must contain at least one item` | |
| Duplicate `productId` trong `items` | `Duplicate productId in items` | |
| `paymentMethod` không phải `CARD` (bao gồm `COD`) | `Invalid payment method` | |
| Product không tồn tại hoặc inactive | `Product not available` | `unavailableProductIds: number[]` |
| Insufficient available stock | `Insufficient stock` | `insufficientItems` (xem dưới) |
| `totalAmount` vượt giới hạn DB | `Order total exceeds supported maximum` | Không ghi order/reservation/movement |

**Insufficient stock example:**

```json
{
  "message": "Insufficient stock",
  "status": 400,
  "insufficientItems": [
    {
      "productId": 2,
      "requestedQuantity": 5,
      "availableStock": 1
    }
  ]
}
```

| Field | Notes |
|---|---|
| `insufficientItems[].productId` | Product không đủ |
| `insufficientItems[].requestedQuantity` | Quantity client yêu cầu |
| `insufficientItems[].availableStock` | Available tại thời điểm validate (sau lock nếu concurrent) |
| `fieldErrors` | Map từ JSON field path sang lý do validation; rỗng với business error/malformed body |

HTTP **400** cho insufficient stock (khớp sequence diagram trong `database-schema.md` §14.1). Không dùng 409/422 trong MVP contract này.

### 5.2 Malformed JSON — `400 Bad Request`

Body không parse được JSON: framework default hoặc:

```json
{
  "message": "Malformed request body",
  "status": 400
}
```

### 5.3 Không có `404` cho create flow

`POST /orders` không trả 404. Product missing/inactive gộp vào **400** + `unavailableProductIds` để multi-item request có một semantics thống nhất.

---

## 6. Database Reference

### Schema: `shopflow`

**`orders` (create path):**

| Column | Type | Value khi create |
|---|---|---|
| `id` | BIGSERIAL | Generated |
| `order_ref` | VARCHAR(36) | UUID dạng chuỗi; generated; UNIQUE NOT NULL; migration `V4__add_order_ref.sql` |
| `customer_id` | BIGINT nullable | `NULL` (guest MVP) |
| `customer_name` | VARCHAR(255) | `customer.fullName` |
| `customer_phone` | VARCHAR(20) | `customer.phone` hoặc null |
| `customer_email` | VARCHAR(255) | `customer.email` hoặc null |
| `receiver_name` | VARCHAR(255) | `shippingAddress.receiverName` |
| `receiver_phone` | VARCHAR(20) | `shippingAddress.phone` |
| `address_line` | VARCHAR(500) | `shippingAddress.addressLine` |
| `district` | VARCHAR(100) | `shippingAddress.district` hoặc null |
| `city` | VARCHAR(100) | `shippingAddress.city` |
| `status` | VARCHAR(30) | `PENDING_PAYMENT` |
| `delivery_status` | VARCHAR(30) | `NONE` |
| `payment_method` | VARCHAR(20) | `CARD` trong MVP; schema còn giữ `COD` cho mở rộng |
| `total_amount` | NUMERIC(12,2) | Computed sum theo VND nguyên |
| `created_at` / `updated_at` | TIMESTAMPTZ | Now |

**`order_items`:**

| Column | Type | Value |
|---|---|---|
| `order_id` | BIGINT | FK → new order |
| `product_id` | BIGINT | Request `productId` |
| `product_name` | VARCHAR(255) | Snapshot `products.name` |
| `unit_price` | NUMERIC(12,2) | Snapshot số nguyên VND từ `products.price` |
| `quantity` | INT | Request `quantity` (> 0) |

**`inventory_items`:**

| Column | Change |
|---|---|
| `reserved_stock` | `+= quantity` per product |
| `on_hand_stock` | unchanged |

Constraint: `reserved_stock <= on_hand_stock` vẫn phải giữ sau update.

**`stock_movements`:**

| Column | Value |
|---|---|
| `product_id` | Item product |
| `type` | `ORDER_RESERVED` |
| `quantity` | Reserved qty (positive) |
| `reference_type` | `ORDER` |
| `reference_id` | `orders.id` |

### Lệch model đã chốt

| Nguồn | Ghi chú | Quyết định contract |
|---|---|---|
| SF-12: Order id UUID | Schema dùng BIGSERIAL | **API dùng `number` (long)** theo schema |
| AC text "Pending Payment" | Enum DB/SRS: `PENDING_PAYMENT` | **API string `PENDING_PAYMENT`** |
| SF-12 field names (embedded objects) | JSON camelCase | Map như bảng request/response ở trên |

---

## 7. Implementation Notes

### Backend (SF-11, SF-12, SF-35)

Cấu trúc sau refactor SF-130, dưới `dev.hoangtuan.shopflow`:

```text
controller/OrderController.java
service/OrderService.java
service/StockReservationService.java
repository/jpa/OrderRepository.java
repository/jdbc/StockReservationRepository.java
model/order/                           # Order, OrderItem và snapshot
model/inventory/                       # Dữ liệu kiểm tra/giữ tồn kho
dto/order/                             # CreateOrderRequest, OrderResponse
exception/handler/OrderErrorHandler.java
exception/order/OrderValidationException.java
```

**Key conventions:**

- Google Java Format, constructor injection.
- `@Transactional` trên use case tạo đơn; reservation yêu cầu transaction có sẵn.
- JPA và JDBC tham gia cùng transaction; giữ flush trước khi JDBC đọc đơn vừa tạo.
- SQL/row locking nằm trong repository; service quyết định thứ tự khóa và validation.
- DTO dùng Java records và mapping thuần; không tin `unitPrice`/`productName` từ client.
- `OrderItem` được persist qua cascade của `Order`; không có `OrderItemRepository` riêng.
- Xem [kiến trúc backend](architecture/backend.md).

**Pseudo-flow:**

```text
@Transactional
create(request):
  validateRequest(request)
  lockInventoryRows(productIds)          // FOR UPDATE
  products = loadActiveProducts(productIds)
  fail if any missing/inactive
  fail if any insufficient available
  order = insert order + items (snapshots)
  for each item: reserved += qty; movement ORDER_RESERVED
  return 201 OrderResponse
```

### Frontend (SF-43)

Base: `import { request } from '@/api/httpClient'`

Expected:

```typescript
// src/api/order.ts
export type PaymentMethod = 'CARD'

export interface CreateOrderRequest {
  customer: {
    fullName: string
    email?: string | null
    phone?: string | null
  }
  shippingAddress: {
    receiverName: string
    phone: string
    addressLine: string
    district?: string | null
    city: string
  }
  paymentMethod: PaymentMethod
  items: Array<{ productId: number; quantity: number }>
}

export interface OrderResponse {
  id: number
  orderRef: string
  status: 'PENDING_PAYMENT'
  deliveryStatus: 'NONE'
  paymentMethod: PaymentMethod
  totalAmount: number
  customer: {
    fullName: string
    email: string | null
    phone: string | null
  }
  shippingAddress: {
    receiverName: string
    phone: string
    addressLine: string
    district: string | null
    city: string
  }
  items: Array<{
    productId: number
    productName: string
    unitPrice: number
    quantity: number
    lineTotal: number
  }>
  createdAt: string
}

export function createOrder(body: CreateOrderRequest) {
  return request<OrderResponse>({ method: 'POST', url: '/orders', data: body })
}
```

**UI notes:**

- Checkout form: customer + shipping + line items (từ catalog selection)
- Disable submit khi có item `OUT_OF_STOCK` ở catalog (UX); server vẫn là source of truth
- Map `ApiClientError` / 400 `insufficientItems` thành thông báo per product
- Map `fieldErrors` vào đúng input và giữ nguyên dữ liệu/form khi request bị từ chối
- Sau 201: chuyển sang payment-simulation handoff hiển thị chính xác `order.id`, `status`
  và `totalAmount`; giữ `orderRef` để gọi `POST /orders/{orderRef}/payments`
  theo [Payment Simulation API](./api-payment-simulation-spec.md). Không dùng
  `order.id` thay cho `orderRef`; chi tiết thanh toán nằm ở contract riêng (SF-4).

### Out of scope

- `GET /orders/{id}`, list orders, cancel order
- Payment endpoints (SF-4)
- Authenticated customer profile / `customer_id` linking
- Admin order management

---

## 8. Test Cases (SF-13, SF-46)

| # | Scenario | Expected |
|---|---|---|
| 1 | POST hợp lệ, mọi item đủ stock | 201; `status=PENDING_PAYMENT`; `deliveryStatus=NONE`; `totalAmount` đúng; items snapshot name/price |
| 2 | Sau create: `reserved_stock` tăng đúng qty; `on_hand_stock` không đổi | DB assert |
| 3 | Sau create: có `stock_movements` type `ORDER_RESERVED` per item, `reference_id` = order id | DB assert |
| 4 | Một item insufficient stock | 400; `insufficientItems` chứa product đó; **không** có order/items/reserve/movement mới |
| 5 | Nhiều item, chỉ một thiếu stock | 400; liệt kê item thiếu; không partial order |
| 6 | Product id không tồn tại | 400; `unavailableProductIds` |
| 7 | Product `active=false` | 400; `unavailableProductIds` |
| 8 | Product không có inventory row | 400 insufficient (`availableStock=0`) |
| 9 | `quantity` = 0 hoặc âm | 400 |
| 10 | `items` = `[]` | 400 |
| 11 | Duplicate `productId` trong items | 400 |
| 12 | Missing `customer.fullName` hoặc shipping required field | 400 |
| 13 | `paymentMethod=COD` hoặc giá trị invalid | 400; không tạo order/reservation/movement |
| 14 | Client gửi `unitPrice` (nếu có field lạ) | Ignored hoặc 400 theo binder; server price luôn từ DB |
| 15 | Concurrent two orders exhaust same last unit | Chỉ một 201; order kia 400 insufficient; `reserved_stock <= on_hand_stock` |
| 16 | Fraction/string cho `productId` hoặc `quantity` | 400 malformed; không coercion; không tạo order/reservation/movement |
| 17 | Customer/shipping field invalid | 400; `fieldErrors` chỉ rõ field path; form giữ dữ liệu hợp lệ |
| 18 | Total vượt `9,999,999,999` VND | 400 trước persistence; boundary `9,999,999,999` vẫn 201 |
| 19 | Create thành công trên frontend | Payment handoff hiển thị đúng id/status/total; không gọi payment API |

---

## 9. Version History

| Version | Date | Changes |
|---|---|---|
| 1.7 | 2026-11-06 | Triển khai login/ownership SF-148 trong source; giữ legacy order null owner, không auto-release. |
| 1.6 | 2026-11-04 | Thêm contract đích gắn order với account và login-required checkout SF-141; chưa triển khai. |
| 1.5 | 2026-10-12 | Duy trì contract trong repository; bổ sung CSRF, giới hạn field, orderRef và liên kết QA/payment (SF-125) |
| 1.4 | 2026-07-26 | Bổ sung `orderRef` vào response; đây là định danh dùng cho đường thanh toán |
| 1.3 | 2026-07-20 | Chặn numeric coercion, thêm field errors, total boundary và payment handoff |
| 1.2 | 2026-07-17 | Chuyển currency baseline sang VND và giữ contract CARD-only/COD rejection |
| 1.1 | 2026-07-17 | Chốt CARD-only/USD và bổ sung rejection contract cho COD |
| 1.0 | 2026-07-13 | Initial API spec: POST /orders, stock validation/reservation, concurrency expectation, error payloads |

## 10. Delta đích SF-141 — authenticated checkout

- `POST /orders` yêu cầu active authenticated account, mọi role/demo đều được
  mua; guest trả 401 trước khi lock/reserve. CSRF/Origin không hợp lệ trả 403.
- Payload và OrderResponse giữ shape ở trên. `customer.email` vẫn optional
  snapshot, không dùng lookup owner. Unknown owner field như `accountUserId`
  hoặc `userId` trong body bị từ chối 400; client không được chọn chủ đơn.
- Server gán cột mới `orders.account_user_id` từ principal.userId trong cùng
  transaction tạo order/items/reservation. Cột `customer_id` vẫn FK tới
  `customers`, không dùng làm user ID. Đơn lịch sử giữ owner null, không backfill
  theo email. Giá, whole-VND, quantity validation, locking và rollback giữ nguyên.
- GET session bootstrap CSRF trước write đầu; sau login lấy token mới, không
  chấp nhận UX request đầu phải thất bại để lấy cookie. Login password/Google
  giữ giỏ và intent checkout nhưng không tự submit order. Timeout POST không
  retry mù vì server có thể đã commit.
- Payment handoff vẫn dùng orderRef opaque, nhưng payment phải kiểm account
  owner tại server; xem [payment delta](api-payment-simulation-spec.md#8-delta-đích-sf-141--payment-ownership).
- Profile/address book/order history/cancel mới vẫn ngoài scope. Bộ kiểm thử
  legacy cần thêm principal/CSRF có chủ đích; CI-11–CI-15 trong
  [contract SF-141](api-customer-identity-spec.md) bao phủ guest denial, forged
  owner, account switch, concurrency và bảo toàn lịch sử.
