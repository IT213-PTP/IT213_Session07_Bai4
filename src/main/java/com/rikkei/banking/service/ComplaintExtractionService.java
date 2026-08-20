package com.rikkei.banking.service;

import com.rikkei.banking.dto.ComplaintExtraction;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Service bóc tách dữ liệu khiếu nại khách hàng sử dụng Spring AI BeanOutputConverter.
 */
@Service
public class ComplaintExtractionService {

    private final ChatClient chatClient;

    @Autowired
    public ComplaintExtractionService(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
    }

    public ComplaintExtraction extractComplaint(String rawText) {
        BeanOutputConverter<ComplaintExtraction> converter = new BeanOutputConverter<>(ComplaintExtraction.class);

        String templateText = """
                [SYSTEM ROLE & TASK]
                Bạn là Chuyên gia Bóc tách Dữ liệu CRM (CRM Data Extraction Expert). 
                Nhiệm vụ của bạn là phân tích tin nhắn khiếu nại tự do từ khách hàng và bóc tách thành dữ liệu JSON có cấu trúc chính xác tuyệt đối.

                [INPUT COMPLAINT TEXT]
                {raw_text}

                [STRICT EXTRACTION RULES & DATA TRAP HANDLING]
                1. orderCode: Trích xuất mã đơn hàng (ví dụ: APP-9981 hoặc #APP-9981). Loại bỏ dấu # nếu có, trả về chuỗi ngắn gọn (ví dụ: "APP-9981").
                2. issueType: Chuẩn hóa bắt buộc thuộc danh sách Enum cố định sau:
                   - LATE_DELIVERY: Giao hàng chậm, trễ hẹn delivery.
                   - DAMAGED_GOODS: Hàng hóa bị hỏng, móp méo, vỡ.
                   - WRONG_ITEM: Giao sai sản phẩm, thiếu hàng.
                   - REFUND_REQUEST: Yêu cầu hoàn tiền đơn thuần.
                   - OTHER: Các sự cố khác.
                   (Lưu ý: Nếu khiếu nại nói về trễ hẹn/giao chậm dù có đòi hoàn tiền, nguyên nhân gốc rễ (Root Cause) vẫn là LATE_DELIVERY).
                3. delayHours: Tính toán chính xác thời gian trễ ra đơn vị GIỜ (Integer):
                   - Đổi từ các cụm từ chỉ ngày sang giờ: 1 ngày = 24 giờ, 2 ngày = 48 giờ, 3 ngày = 72 giờ, 4 ngày = 96 giờ, v.v.
                   - Ví dụ: "Trễ hẹn 4 ngày" -> 96.
                4. customerDemand: Tóm tắt yêu cầu chính của khách hàng (ví dụ: "Kiểm tra ngay và hoàn tiền nếu do lỗi vận chuyển").
                5. requiresUrgentEscalation: Đánh giá Boolean (true/false):
                   - Trả về true nếu khách hàng yêu cầu hoàn tiền (refund), đe dọa khiếu nại, hoặc thể hiện thái độ rất bức xúc/khẩn cấp.
                   - Ngược lại trả về false.

                [FORMAT INSTRUCTIONS]
                {format_instructions}
                """;

        PromptTemplate promptTemplate = new PromptTemplate(templateText);
        Prompt prompt = promptTemplate.create(Map.of(
                "raw_text", rawText,
                "format_instructions", converter.getFormatOptions()
        ));

        String response = chatClient.prompt(prompt).call().content();
        return converter.convert(response);
    }
}
