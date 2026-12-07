# Product sizes and related products — SF-160

SF-160 bổ sung trang chi tiết sản phẩm và tồn kho theo từng kích cỡ. Tài liệu này
mô tả contract của thay đổi trên nhánh phát triển, chưa khẳng định đã triển khai.

## Catalog

`GET /products/{id}` trả thêm:

- `sizes`: danh sách `{ id, label, availableQuantity }`; rỗng khi sản phẩm không có size.
- `relatedProducts`: tối đa 8 sản phẩm active cùng `category`, không bao gồm sản phẩm đang xem; rỗng khi chưa có category.

Với sản phẩm có size, `stockStatus` là `IN_STOCK` khi ít nhất một size còn hàng.
Danh sách `/products` giữ hình dạng cũ. Trang chi tiết ở `/customer/products/{id}`.

## Kho và đặt hàng

- `GET /inventory` trả một dòng cho mỗi size; `sizeId` và `sizeLabel` là `null` với sản phẩm không có size. Ngưỡng cảnh báo vẫn thuộc sản phẩm.
- `POST /inventory/{productId}/adjustments` và `POST /receivings` nhận `sizeId` khi sản phẩm có size; phải chọn size thuộc đúng sản phẩm.
- Mỗi item trong `POST /orders` có thể có `sizeId`. Sản phẩm có size phải chọn size hợp lệ; sản phẩm không có size không nhận `sizeId`. Một đơn có thể có nhiều size của cùng sản phẩm.
- Server kiểm tra và giữ tồn kho theo size trong transaction. Khi thanh toán thất bại, giao hàng hoàn tất hoặc hoàn hàng, tồn kho và movement được cập nhật theo size của item. Đơn hàng lưu `sizeLabel` làm snapshot.

Migration V11 giữ nguyên hàng tồn và đơn hàng cũ ở nhánh không có size; không
tự phân bổ số lượng cũ. Không tự thêm size vào sản phẩm đã có tồn kho cũ khi
chưa có phương án chuyển đổi và đối soát. Tạo mới size và category hiện chưa có
giao diện quản trị. Dữ liệu áo và giày `[DEV]` trong profile `dev` chỉ là dữ
liệu mô phỏng; giá và số lượng không phản ánh hàng của shop thật.
