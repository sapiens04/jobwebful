package com.apiweb.controller;

import com.apiweb.enums.ApplyStatus;
import com.apiweb.repository.ApplyJobRepository;
import com.apiweb.repository.JobRepository;
import com.apiweb.repository.UserRepository;
import com.apiweb.repository.entity.ApplyJobEntity;
import com.apiweb.repository.entity.JobEntity;
import com.apiweb.repository.entity.UserEntity;
import com.apiweb.service.FileStorageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/applications")
@CrossOrigin(origins = "*")
public class ApplyJobController {

    @Autowired
    private ApplyJobRepository applyJobRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private FileStorageService fileStorageService;

    // 1. Lấy danh sách ứng viên cho nhà tuyển dụng
    @GetMapping
    public ResponseEntity<?> getMyApplications(@RequestParam("username") String username) {
        try {
            UserEntity currentUser = userRepository.findByUsername(username)
                    .orElseThrow(() -> new RuntimeException("User not found"));
            
            // Tìm tất cả ứng viên của các Job thuộc về User này
            List<ApplyJobEntity> applications = applyJobRepository.findByJob_User_Id(currentUser.getId());
            return ResponseEntity.ok(applications);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    // 2. Đặt lịch phỏng vấn
    @PostMapping("/{id}/interview")
    public ResponseEntity<?> setInterview(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return applyJobRepository.findById(id).map(app -> {
            try {
                app.setInterviewTime(LocalDateTime.parse((String) body.get("interviewTime")));
                app.setInterviewLocation((String) body.get("location"));
                app.setInterviewLink((String) body.get("link"));
                app.setStatus(ApplyStatus.ACCEPTED);
                applyJobRepository.save(app);
                return ResponseEntity.ok("Success");
            } catch (Exception e) {
                return ResponseEntity.badRequest().body("Invalid date format");
            }
        }).orElse(ResponseEntity.notFound().build());
    }

    // 3. Cập nhật trạng thái ứng viên
    @PutMapping("/{id}/status")
    public ResponseEntity<?> updateStatus(@PathVariable Long id, @RequestBody Map<String, String> request) {
        return applyJobRepository.findById(id).map(application -> {
            try {
                String newStatus = request.get("status");
                application.setStatus(ApplyStatus.valueOf(newStatus.toUpperCase()));                applyJobRepository.save(application);
                return ResponseEntity.ok().body("Status updated to " + newStatus);
            } catch (Exception e) {
                return ResponseEntity.badRequest().body("Invalid status");
            }
        }).orElse(ResponseEntity.notFound().build());
    }

    // 4. Nộp đơn ứng tuyển và upload CV
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> createApplication(
            @RequestPart("fullName") String fullName,
            @RequestPart("email") String email,
            @RequestPart("phoneNumber") String phoneNumber,
            @RequestPart("jobId") String jobId,
            @RequestPart("username") String username,
            @RequestPart("file") MultipartFile file) {
        try {
            if (file == null || file.isEmpty() || file.getOriginalFilename() == null || file.getOriginalFilename().isEmpty()) {
            return ResponseEntity.badRequest().body("Lỗi: CV chưa được đính kèm hoặc file không hợp lệ!");
        }
            UserEntity user = userRepository.findByUsername(username)
                    .orElseThrow(() -> new RuntimeException("User not found"));
            JobEntity job = jobRepository.findById(Long.parseLong(jobId))
                    .orElseThrow(() -> new RuntimeException("Job not found"));

            // Lưu file sử dụng FileStorageService (uploads/cvs)
            String storedFileName = fileStorageService.storeFile(file);

            ApplyJobEntity application = new ApplyJobEntity();
            application.setFullName(fullName);
            application.setEmail(email);
            application.setPhoneNumber(phoneNumber);
            application.setUser(user);
            application.setJob(job);
            application.setCvFile(storedFileName); 
            application.setStatus(ApplyStatus.PENDING); 

            applyJobRepository.save(application);
            return ResponseEntity.ok("Success");

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body("Lỗi: " + e.getMessage());
        }
    }
}