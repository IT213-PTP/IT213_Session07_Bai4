# Bài tập 4: Tối Ưu Prompt - Bóc Tách Dữ Liệu Khiếu Nại Khách Hàng Chống Ảo Tưởng

**Thông tin sinh viên:**
- **Họ và tên:** Phạm Thanh Phong
- **Mã sinh viên / Lớp:** N24DTCN120
- **Môn học:** IT213 (Phát triển ứng dụng AI với Spring Boot)
- **Session:** Session 07 - Bài tập 4
- **Hệ sinh thái:** CRM TICKET ASSISTANT (Rikkei Retail Tech)

---

## 1. Giới thiệu Bối cảnh & Yêu cầu Nghiệp vụ

Để hệ thống CRM tự động hóa việc phân loại và lưu thông tin khiếu nại, hệ thống cần bóc tách các câu chat tự do, lộn xộn từ phía khách hàng thành đối tượng dữ liệu có cấu trúc `ComplaintExtraction`:

```java
public record ComplaintExtraction(
    String orderCode, 
    String issueType, 
    int delayHours, 
    String customerDemand,
    boolean requiresUrgentEscalation
) {}
```

**Văn bản khiếu nại đầu vào của khách hàng:**
> *"Đơn hàng công nghệ mã #APP-9981 giao chậm quá. Tôi đặt từ thứ Hai mà tới giờ là thứ Sáu rồi vẫn chưa thấy tăm hơi đâu. Lúc mua nhân viên cam kết giao trong vòng 24 giờ. Trễ hẹn tới tận 4 ngày rồi! Tôi yêu cầu kiểm tra ngay, nếu do lỗi vận chuyển thì hoàn tiền lại cho tôi."*

---

## 2. Nộp Bài Theo Khung Yêu Cầu

### 2.1. Prompt đã thiết kế (Hỗ trợ BeanOutputConverter & Bẫy Dữ Liệu)

```text
[SYSTEM ROLE & TASK]
Bạn là Chuyên gia Bóc tách Dữ liệu CRM (CRM Data Extraction Specialist). 
Nhiệm vụ của bạn là phân tích văn bản khiếu nại tự do từ khách hàng và bóc tách thành dữ liệu JSON có cấu trúc chính xác theo yêu cầu.

[INPUT COMPLAINT TEXT]
{raw_text}

[STRICT EXTRACTION RULES & DATA TRAP GUIDELINES]
Hãy tuân thủ nghiêm ngặt các quy tắc bóc tách sau:

1. orderCode (Mã đơn hàng):
   - Trích xuất mã đơn hàng có trong văn bản (ví dụ: APP-9981 hoặc #APP-9981).
   - Chuẩn hóa loại bỏ ký tự '#' nếu có, chỉ lấy phần mã chữ và số (Ví dụ: "APP-9981").

2. issueType (Chuẩn hóa loại sự cố):
   - BẮT BUỘC chọn duy nhất 1 giá trị Enum từ danh sách cố định sau:
     + LATE_DELIVERY: Giao hàng chậm, trễ hẹn giao hàng.
     + DAMAGED_GOODS: Hàng hóa bị hỏng, vỡ, móp méo.
     + WRONG_ITEM: Giao sai mẫu, sai sản phẩm, thiếu hàng.
     + REFUND_REQUEST: Yêu cầu hoàn tiền đơn thuần.
     + OTHER: Sự cố khác.
   - QUY TẮC BẤY DỮ LIỆU: Nếu khách hàng đề cập đến việc trễ hẹn giao hàng (mặc dù có đòi hoàn tiền), nguyên nhân sự cố gốc rễ (Root Cause) BẮT BUỘC phải là "LATE_DELIVERY".

3. delayHours (Thời gian trễ tính theo GIỜ):
   - QUY TẮC ĐỔI ĐƠN VỊ: Tính toán quy đổi thời gian trễ ra đơn vị GIỜ (số nguyên int).
   - Quy đổi từ ngày sang giờ: 1 ngày = 24 giờ, 2 ngày = 48 giờ, 3 ngày = 72 giờ, 4 ngày = 96 giờ.
   - Ví dụ: Cụm từ "Trễ hẹn tới tận 4 ngày rồi!" -> delayHours = 96 (lấy 4 x 24 = 96).

4. customerDemand (Yêu cầu của khách hàng):
   - Tóm tắt ngắn gọn, chính xác nguyện vọng chính của khách hàng.
   - Trích xuất: "Kiểm tra đơn hàng ngay và hoàn tiền nếu do lỗi vận chuyển".

5. requiresUrgentEscalation (Đánh giá mức độ khẩn cấp):
   - Trả về true (boolean) nếu khách hàng yêu cầu hoàn tiền, đe dọa khiếu nại, hoặc thể hiện thái độ rất bức xúc/khẩn cấp.
   - Trả về false nếu khiếu nại thông thường.
   - (Trong trường hợp này, khách đòi hoàn tiền và rất bức xúc -> requiresUrgentEscalation = true).

[FORMAT INSTRUCTIONS]
{format_instructions}
```

---

### 2.2. Cấu trúc JSON Schema / Format Instructions giả định

Format Instructions được sinh ra tự động từ `BeanOutputConverter<ComplaintExtraction>` trong Spring AI:

```json
{
  "$schema": "https://json-schema.org/draft/2020-12/schema",
  "type": "object",
  "properties": {
    "orderCode": {
      "type": "string",
      "description": "Mã đơn hàng trích xuất từ khiếu nại (ví dụ: APP-9981)"
    },
    "issueType": {
      "type": "string",
      "enum": ["LATE_DELIVERY", "DAMAGED_GOODS", "WRONG_ITEM", "REFUND_REQUEST", "OTHER"],
      "description": "Loại sự cố đã chuẩn hóa"
    },
    "delayHours": {
      "type": "integer",
      "description": "Số giờ trễ hẹn được quy đổi từ số ngày (1 ngày = 24 giờ)"
    },
    "customerDemand": {
      "type": "string",
      "description": "Tóm tắt nguyện vọng/yêu cầu cụ thể của khách hàng"
    },
    "requiresUrgentEscalation": {
      "type": "boolean",
      "description": "Đánh giá nhu cầu chuyển tiếp khẩn cấp (true nếu đòi hoàn tiền hoặc bức xúc)"
    }
  },
  "required": ["orderCode", "issueType", "delayHours", "customerDemand", "requiresUrgentEscalation"]
}
```

---

### 2.3. Kết quả JSON AI sinh ra khớp với yêu cầu

```json
{
  "orderCode": "APP-9981",
  "issueType": "LATE_DELIVERY",
  "delayHours": 96,
  "customerDemand": "Kiểm tra đơn hàng ngay và hoàn tiền nếu do lỗi vận chuyển",
  "requiresUrgentEscalation": true
}
```

---

## 3. Phân Tích Kỹ Thuật Xử Lý Bẫy Dữ Liệu

1. **Bẫy đổi đơn vị thời gian (`delayHours = 96`)**:
   - Khách hàng nói *"Trễ hẹn tới tận 4 ngày rồi!"*. Prompt hướng dẫn rõ quy tắc nhân 24h ($4 \times 24 = 96$), giúp LLM thực hiện đúng phép nhân thay vì trả về `4` hoặc chuỗi `"4 ngày"`.
2. **Bẫy phân loại loại sự cố (`issueType = "LATE_DELIVERY"`)**:
   - Đoạn chat vừa có yếu tố "giao chậm" vừa có "hoàn tiền". Quy tắc phân loại nguyên nhân gốc rễ (Root cause rule) trong prompt buộc AI ưu tiên `LATE_DELIVERY` thay vì nhầm sang `REFUND_REQUEST`.
3. **Bẫy đánh giá khẩn cấp (`requiresUrgentEscalation = true`)**:
   - Yêu cầu hoàn tiền và thái độ bức xúc của khách hàng kích hoạt cờ `true`, giúp hệ thống tự động đẩy ticket này vào hàng chờ xử lý ưu tiên high-priority của CRM.
