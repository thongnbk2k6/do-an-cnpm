# EERD mục tiêu cho hệ thống Smart PC Builder

Đây là **thiết kế dữ liệu mục tiêu cho bản đầy đủ**, điều chỉnh từ EERD trong report và bổ sung combo dựng sẵn. Thiết kế bao gồm cả chức năng dự kiến sau Sprint 1; không có nghĩa mọi bảng đã tồn tại hoặc phải được code trong MVP. Sơ đồ dùng Mermaid ER để trình bày quan hệ và bảng liên kết; khi vẽ lại bằng ký pháp Chen có thể biểu diễn các bảng liên kết bằng hình thoi có thuộc tính, như trong EERD cũ. Đây là mô hình đề xuất, các quy tắc nghiệp vụ bên dưới bổ sung những ràng buộc Mermaid không thể thể hiện.

```mermaid
erDiagram
    USER {
        uuid id PK
        string full_name
        string email UK
        string password_hash
        string role
    }
    CUSTOMER {
        uuid user_id PK, FK
        string phone
    }
    STAFF {
        uuid user_id PK, FK
    }
    CUSTOMER_ADDRESS {
        uuid id PK
        uuid customer_id FK
        string street
        string ward
        string province
    }
    STAFF_PERMISSION {
        uuid staff_id PK, FK
        string permission PK
    }
    REFRESH_TOKEN {
        uuid id PK
        uuid user_id FK
        string token_hash
        datetime expires_at
        datetime revoked_at
    }
    PASSWORD_RESET_TOKEN {
        uuid id PK
        uuid user_id FK
        string token_hash
        datetime expires_at
        datetime used_at
    }
    RECOMMENDATION_REQUEST {
        uuid id PK
        uuid customer_id FK
        string prompt
        string status
        string constraints
    }
    RECOMMENDATION_BUILD {
        uuid request_id PK, FK
        uuid build_id PK, FK
        string explanation
    }
    PC_BUILD {
        uuid id PK
        uuid customer_id FK
        string name
        long target_budget
    }
    BUILD_ITEM {
        uuid build_id PK, FK
        uuid product_id PK, FK
        int quantity
    }
    COMBO {
        uuid id PK
        string name
        string description
        string use_case
        boolean is_active
    }
    COMBO_ITEM {
        uuid combo_id PK, FK
        uuid product_id PK, FK
        int quantity
    }
    CATEGORY {
        uuid id PK
        string name
        boolean is_required
    }
    PRODUCT {
        uuid id PK
        uuid category_id FK
        string sku UK
        string name
        string brand
        string description
        string image_url
        long price
        int stock_quantity
        boolean is_active
    }
    SPEC_DEFINITION {
        uuid category_id PK, FK
        string spec_key PK
        string value_type
        string unit
        boolean is_filterable
    }
    PRODUCT_SPEC_VALUE {
        uuid product_id PK, FK
        uuid category_id PK, FK
        string spec_key PK, FK
        string value
    }
    COMPATIBILITY_RULE {
        uuid id PK
        string name
        string severity
        string parameters
        boolean is_active
    }
    RULE_SPEC {
        uuid rule_id PK, FK
        uuid category_id PK, FK
        string spec_key PK, FK
    }
    CART {
        uuid id PK
        uuid customer_id FK
    }
    CART_ITEM {
        uuid cart_id PK, FK
        uuid product_id PK, FK
        int quantity
    }
    CUSTOMER_ORDER {
        uuid id PK
        uuid customer_id FK
        uuid staff_id FK
        uuid promotion_id FK
        string status
        long total
        datetime created_at
        datetime reserved_until
        string recipient_name
        string phone
        string street
        string ward
        string province
    }
    ORDER_ITEM {
        uuid order_id PK, FK
        int line_no PK
        uuid product_id FK
        string product_name
        string sku
        int quantity
        long unit_price
    }
    PROMOTION {
        uuid id PK
        string code UK
        long discount_value
        int usage_limit
        datetime valid_until
    }
    PAYMENT {
        uuid id PK
        uuid order_id FK
        string type
        string method
        long amount
        string status
        uuid original_payment_id FK
        string provider_reference
    }
    SHIPMENT {
        uuid id PK
        uuid order_id FK
        string tracking_number
        string carrier
        string status
    }
    INVENTORY_ADJUSTMENT {
        uuid id PK
        uuid product_id FK
        uuid staff_id FK
        int quantity_change
        string reason
        datetime created_at
    }
    ORDER_STATUS_HISTORY {
        uuid id PK
        uuid order_id FK
        uuid actor_user_id FK
        string previous_status
        string new_status
        datetime created_at
    }
    NOTIFICATION {
        uuid id PK
        uuid customer_id FK
        uuid order_id FK
        string channel
        string status
        datetime created_at
    }
    AUDIT_LOG {
        uuid id PK
        uuid actor_user_id FK
        string action
        string resource_type
        string resource_id
        datetime created_at
    }

    USER ||--o| CUSTOMER : "chuyên biệt hóa"
    USER ||--o| STAFF : "chuyên biệt hóa"
    CUSTOMER ||--o{ CUSTOMER_ADDRESS : "có"
    STAFF ||--o{ STAFF_PERMISSION : "có"
    USER ||--o{ REFRESH_TOKEN : "có"
    USER ||--o{ PASSWORD_RESET_TOKEN : "yêu cầu"
    CUSTOMER o|--o{ RECOMMENDATION_REQUEST : "gửi"
    CUSTOMER o|--o{ PC_BUILD : "sở hữu"
    RECOMMENDATION_REQUEST ||--o{ RECOMMENDATION_BUILD : "tạo ra"
    PC_BUILD ||--o| RECOMMENDATION_BUILD : "được đề xuất"
    PC_BUILD ||--o{ BUILD_ITEM : "gồm"
    PRODUCT ||--o{ BUILD_ITEM : "được chọn"
    COMBO ||--|{ COMBO_ITEM : "gồm"
    PRODUCT ||--o{ COMBO_ITEM : "thuộc"
    CATEGORY ||--o{ PRODUCT : "phân loại"
    CATEGORY ||--o{ SPEC_DEFINITION : "định nghĩa"
    PRODUCT ||--o{ PRODUCT_SPEC_VALUE : "có giá trị"
    SPEC_DEFINITION ||--o{ PRODUCT_SPEC_VALUE : "được gán"
    COMPATIBILITY_RULE ||--o{ RULE_SPEC : "dùng"
    SPEC_DEFINITION ||--o{ RULE_SPEC : "được kiểm tra"
    CUSTOMER ||--o| CART : "có"
    CART ||--o{ CART_ITEM : "chứa"
    PRODUCT ||--o{ CART_ITEM : "được thêm"
    CUSTOMER ||--o{ CUSTOMER_ORDER : "đặt"
    STAFF o|--o{ CUSTOMER_ORDER : "xử lý"
    PROMOTION o|--o{ CUSTOMER_ORDER : "áp dụng"
    CUSTOMER_ORDER ||--|{ ORDER_ITEM : "có dòng"
    PRODUCT ||--o{ ORDER_ITEM : "được đặt"
    CUSTOMER_ORDER ||--o{ PAYMENT : "được thanh toán"
    PAYMENT o|--o{ PAYMENT : "hoàn tiền cho"
    CUSTOMER_ORDER ||--o| SHIPMENT : "được giao"
    PRODUCT ||--o{ INVENTORY_ADJUSTMENT : "được điều chỉnh"
    STAFF ||--o{ INVENTORY_ADJUSTMENT : "thực hiện"
    CUSTOMER_ORDER ||--o{ ORDER_STATUS_HISTORY : "có lịch sử"
    USER o|--o{ ORDER_STATUS_HISTORY : "thay đổi"
    CUSTOMER ||--o{ NOTIFICATION : "nhận"
    CUSTOMER_ORDER o|--o{ NOTIFICATION : "liên quan"
    USER o|--o{ AUDIT_LOG : "thực hiện"
```

## Điều chỉnh từ EERD cũ

- Thêm `COMBO` với `name`, `description`, `use_case` và `is_active`. Một combo dựng sẵn được phân loại theo một nhu cầu trong MVP; đây không phải kết quả AI tự sinh.
- Thêm `PRODUCT.is_active` để thể hiện sản phẩm có còn được bán; thuộc tính này đã có trong entity `Product` hiện tại.
- Thêm quan hệ M–N giữa `COMBO` và `PRODUCT`, có thuộc tính `quantity`. Trên sơ đồ Mermaid quan hệ này được thể hiện bằng `COMBO_ITEM`; trên EERD Chen có thể vẽ bằng một hình thoi nối hai entity và gắn `quantity` vào quan hệ.
- Giữ `PC_BUILD` cho cấu hình của khách. `BUILD_ITEM` thể hiện quan hệ `Includes` cũ với thuộc tính `quantity`; `CART_ITEM` tương tự biểu diễn `Contains`.
- Giữ các phần thông số và quy tắc trong EERD cũ. `PRODUCT_SPEC_VALUE` thể hiện `Has_value`, còn `RULE_SPEC` thể hiện `Checks`.
- Các thuộc tính đa trị `addresses` và `permissions` trong EERD cũ được tách thành `CUSTOMER_ADDRESS` và `STAFF_PERMISSION` để Mermaid thể hiện rõ quan hệ. `available_quantity` vẫn là giá trị suy ra theo chính sách tồn kho, không phải thuộc tính lưu riêng trong sơ đồ này.
- `USER` là kiểu tổng quát; theo EERD cũ, chuyên biệt hóa thành `CUSTOMER` hoặc `STAFF` là **toàn phần và loại trừ nhau**, xác định theo `role`. Hai điều kiện này cần được thực thi bằng thiết kế dữ liệu hoặc nghiệp vụ vì Mermaid không thể hiện trực tiếp vòng tròn chuyên biệt hóa `d` và đường đôi.
- `RECOMMENDATION_BUILD` giữ thuộc tính `explanation` của quan hệ `Produces` trong EERD cũ. Một yêu cầu có thể tạo nhiều đề xuất; mỗi build được gắn tối đa một yêu cầu nguồn, và build thủ công không cần yêu cầu AI.
- Cho phép yêu cầu đề xuất và build chưa lưu không gắn customer để hỗ trợ khách vãng lai. Build được lưu lâu dài phải có chủ sở hữu; cơ chế lưu tạm, thời hạn xóa và gắn vào tài khoản khi đăng nhập cần được thiết kế khi triển khai.
- Bổ sung token, điều chỉnh tồn kho, lịch sử trạng thái, thông báo và audit để thể hiện chức năng bản đầy đủ. Báo cáo có thể tổng hợp từ đơn hàng, dòng đơn, sản phẩm và điều chỉnh tồn kho; chưa cần bảng report riêng.

## Ba luồng sử dụng dữ liệu

1. **Mua lẻ:** `CUSTOMER` xem `PRODUCT`, thêm vào `CART` qua `CART_ITEM`, sau đó đặt `CUSTOMER_ORDER` gồm các `ORDER_ITEM`.
2. **Tự build:** `CUSTOMER` chọn sản phẩm vào `PC_BUILD` qua `BUILD_ITEM`. Service dùng thông số và quy tắc để trả cảnh báo; khi khách thêm vào giỏ, service sao chép các sản phẩm và số lượng vào `CART_ITEM`.
3. **Combo theo nhu cầu:** khách lọc `COMBO` theo `use_case`, xem sản phẩm qua `COMBO_ITEM`, sau đó service thêm toàn bộ sản phẩm và số lượng vào `CART_ITEM`.

Cả ba luồng dùng chung giỏ hàng và checkout COD. Chuyển sản phẩm từ build hoặc combo vào giỏ là thao tác của service; sơ đồ không lưu liên kết nguồn trong `CART_ITEM` hoặc `ORDER_ITEM`. Vì vậy giỏ và đơn không xác định được một dòng đến từ build hay combo nào. Tổng giá build/combo được tính từ giá sản phẩm hiện tại; giá mua được lưu ở `ORDER_ITEM.unit_price`.

## Quy tắc nghiệp vụ cho MVP

- Khách được chọn bất kỳ số loại linh kiện nào trong build, không bắt buộc hoàn chỉnh. `CATEGORY.is_required` chỉ dùng để thông báo những loại còn thiếu nếu muốn hiển thị độ hoàn chỉnh; không chặn mua.
- Kiểm tra CPU–mainboard theo socket và RAM–mainboard theo loại RAM khi đã chọn cả hai sản phẩm tương ứng. Thiếu dữ liệu được báo là chưa xác minh; không khớp được hiển thị thành cảnh báo. Cả hai trường hợp đều không chặn thêm build vào giỏ.
- Backend kiểm tra sản phẩm còn hoạt động và số lượng khả dụng trước khi thêm vào giỏ. Thao tác thêm nhiều dòng từ build/combo cần thực hiện trọn vẹn trong một transaction; nếu một dòng không hợp lệ thì không thêm dòng nào. Checkout kiểm tra lại giá và tồn kho.
- Mỗi dòng build, combo hoặc giỏ có số lượng dương; mỗi cặp build–product, combo–product và cart–product là duy nhất. Chỉ cho thêm build không rỗng; combo đang bán phải có ít nhất một sản phẩm. Các quy tắc này cần được bảo đảm bởi database và service khi triển khai.
- `PRODUCT_SPEC_VALUE` phải tham chiếu định nghĩa thông số thuộc cùng category với product; quan hệ khóa ngoại và/hoặc service cần kiểm tra điều này.

## Phạm vi MVP và các phần để sau

| Khả năng | Phạm vi Sprint 1 | Phạm vi đầy đủ |
|---|---|---|
| Tài khoản, catalog, giỏ, đơn | Dùng các thực thể hiện có; đặt COD và xem đơn | Khôi phục tài khoản, quản lý địa chỉ và phân quyền đầy đủ |
| Tự build | `PC_BUILD`, `BUILD_ITEM`; kiểm tra socket và loại RAM | Nhiều build, chỉnh sửa và các quy tắc tương thích mở rộng |
| Combo | `COMBO`, `COMBO_ITEM`; combo chuẩn bị sẵn theo nhu cầu | Quản trị combo và mở rộng phân loại theo nhu cầu |
| Thông số và quy tắc | Có thể dùng JSONB và quy tắc trong service như code hiện tại | `SPEC_DEFINITION`, `PRODUCT_SPEC_VALUE`, `COMPATIBILITY_RULE`, `RULE_SPEC` theo sơ đồ mục tiêu |
| AI, thanh toán online, vận chuyển | Chưa cần tích hợp | `RECOMMENDATION_REQUEST`, `RECOMMENDATION_BUILD`, `PAYMENT`, `SHIPMENT` và tích hợp tương ứng |
| Vận hành | Dùng những chức năng đã có khi cần | Promotion, điều chỉnh tồn kho, thông báo, lịch sử trạng thái và audit |

Đơn COD không bắt buộc có `PAYMENT` hoặc `SHIPMENT`; các quan hệ này là tùy chọn. `PAYMENT.type` phân biệt thanh toán và hoàn tiền; khi hoàn tiền, `original_payment_id` tham chiếu giao dịch gốc. Nếu hỗ trợ giữ hàng cho thanh toán online, thời hạn giữ nằm ở `CUSTOMER_ORDER.reserved_until`; cách tính số lượng đang giữ, khóa giao dịch và giải phóng giữ hàng phải được xác định và kiểm thử khi triển khai. Mỗi đơn chụp lại địa chỉ giao và giá/tên/SKU của từng dòng để thay đổi catalog hoặc hồ sơ sau này không làm thay đổi lịch sử đơn.

Quy tắc trong report cũ yêu cầu build đầy đủ và hợp lệ trước khi thêm giỏ. Thiết kế nghiệp vụ mới ở trên cho phép khách thêm build chưa đầy đủ hoặc có cảnh báo; cần cập nhật FR-14, FR-19, UC-01 và activity diagram để thống nhất. Các trạng thái nghiêm ngặt hơn có thể tiếp tục áp dụng khi công bố một đề xuất AI là cấu hình hoàn chỉnh và hợp lệ.

## Đối chiếu với code hiện tại

Schema trong `backend/db/init` và các entity JPA đã được triển khai theo sơ đồ trên, với các lựa chọn sau:

- `USER` chuyên biệt hóa thành `CUSTOMER` / `STAFF` (OWNER là một Staff). Tính loại trừ được ép ở DB bằng khóa ngoại `(user_id, role) -> users(id, role)`; tính toàn phần do service bảo đảm (đăng ký tạo Customer, tạo nhân viên tạo Staff). Chỉ Customer có Cart, Order, PCBuild nên tài khoản Staff/Owner không mua hàng được (API trả 403).
- Thông số lưu ở `SPEC_DEFINITION` / `PRODUCT_SPEC_VALUE` (đã bỏ cột JSONB). API vẫn trả `specifications` dạng map, giá trị được giải mã theo `value_type`. Quy tắc tương thích đọc từ `COMPATIBILITY_RULE` (kiểu `MATCH`, `AT_LEAST`).
- Produces (RecommendationRequest 1 - N PCBuild) được hiện thực bằng khóa ngoại `recommendation_request_id` và thuộc tính `explanation` trên `pc_builds`, thay cho bảng `RECOMMENDATION_BUILD`.
- Trạng thái trước của đơn không còn lưu trên `customer_orders` mà lấy từ `ORDER_STATUS_HISTORY`; phương thức thanh toán lấy từ `PAYMENT`.
- `PROMOTION`, `SHIPMENT`, `NOTIFICATION`, `AUDIT_LOG`, `PASSWORD_RESET_TOKEN`, `RECOMMENDATION_REQUEST` đã có bảng, entity và repository nhưng chưa có service/API sử dụng.
