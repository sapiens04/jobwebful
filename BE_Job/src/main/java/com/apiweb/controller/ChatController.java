

package com.apiweb.controller;

import com.apiweb.repository.ApplyJobRepository;
import com.apiweb.repository.JobRepository; // Đảm bảo đã import
import com.apiweb.repository.entity.ApplyJobEntity;
import com.apiweb.repository.entity.JobEntity; // Đảm bảo đã import
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.*;
import java.util.stream.Collectors;




@RestController
@RequestMapping("/api/chat")
@CrossOrigin(origins = "*", allowedHeaders = "*")
public class ChatController {

    @Value("${gemini.api.key}")
    private String apiKey;

    @Value("${gemini.api.url}")
    private String apiUrl;

    @Autowired
    private ApplyJobRepository applyJobRepository;

    @Autowired
    private JobRepository jobRepository;

    @PostMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> getChatResponse(@RequestBody Map<String, String> payload) {
        String userMessage = payload.get("message");
        String aiReply = "Xin lỗi, tôi gặp trục trặc khi kết nối với bộ não AI.";

        try {
            // 1. Lấy dữ liệu Công việc CHI TIẾT (Bổ sung Company, Description, Benefit, v.v.)
            List<JobEntity> jobs = jobRepository.findAll();
            String jobContext = jobs.stream()
                    .map(j -> String.format(
                        "- CÔNG TY: %s\n  + Vị trí: %s\n  + Mức lương: %s\n  + Địa điểm: %s\n  + Loại hình: %s\n  + Mô tả: %s\n  + Yêu cầu: %s\n  + Quyền lợi: %s", 
                        j.getCompanyName(), j.getTitle(), j.getSalary(), j.getAddress(), 
                        j.getTypeOfJob(), j.getDescription(), j.getRequirement(), j.getBenefit()
                    ))
                    .collect(Collectors.joining("\n\n"));

            // 2. Lấy dữ liệu Ứng viên (Gắn kết chặt chẽ với tên công ty và vị trí)
            List<ApplyJobEntity> candidates = applyJobRepository.findAll();
            String candidateContext = candidates.stream()
                    .map(c -> String.format("- Ứng viên %s nộp vào vị trí %s của công ty %s (Trạng thái: %s)", 
                            c.getFullName(), 
                            (c.getJob() != null ? c.getJob().getTitle() : "N/A"),
                            (c.getJob() != null ? c.getJob().getCompanyName() : "N/A"),
                            c.getStatus()))
                    .collect(Collectors.joining("\n"));

            // 3. Xây dựng Prompt "Siêu ngữ cảnh"
            String prompt = "Bạn là trợ lý tuyển dụng AI cấp cao tên RecruiterPro. Dưới đây là dữ liệu toàn diện từ hệ thống của chúng tôi:\n\n"
                    + "=== DANH SÁCH CÔNG VIỆC VÀ CHI TIẾT CÔNG TY ===\n" + jobContext + "\n\n"
                    + "=== DANH SÁCH ỨNG VIÊN HIỆN TẠI ===\n" + candidateContext + "\n\n"
                    + "HƯỚNG DẪN TRẢ LỜI:\n"
                    + "1. Sử dụng dữ liệu trên để trả lời chi tiết về tên công ty, lương, mô tả công việc hoặc quyền lợi khi người dùng hỏi.\n"
                    + "2. Nếu người dùng hỏi về ứng viên, hãy cho biết họ nộp vào công ty nào và trạng thái ra sao.\n"
                    + "3. Trả lời bằng tiếng Việt, giọng văn chuyên nghiệp, hỗ trợ nhiệt tình.\n"
                    + "4. Nếu thông tin không có trong dữ liệu, hãy lịch sự thông báo không tìm thấy.\n\n"
                    + "CÂU HỎI CỦA NGƯỜI DÙNG: " + userMessage;

            // 4. Gọi API Gemini
            RestTemplate restTemplate = new RestTemplate();
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            Map<String, Object> requestBody = Map.of(
                "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt))))
            );

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(apiUrl + "?key=" + apiKey, entity, Map.class);
            
            if (response.getBody() != null) {
                List candidatesList = (List) response.getBody().get("candidates");
                if (candidatesList != null && !candidatesList.isEmpty()) {
                    Map firstCandidate = (Map) candidatesList.get(0);
                    Map content = (Map) firstCandidate.get("content");
                    List parts = (List) content.get("parts");
                    aiReply = (String) ((Map) parts.get(0)).get("text");
                }
            }

            // Gợi ý câu hỏi đa dạng hơn dựa trên dữ liệu mới
            return ResponseEntity.ok(Map.of(
                "reply", aiReply,
                "suggestions", List.of("Chi tiết đãi ngộ công ty A", "Top Job lương cao", "Ứng viên mới nhất")
            ));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("reply", "Lỗi xử lý AI: " + e.getMessage()));
        }
    }
}