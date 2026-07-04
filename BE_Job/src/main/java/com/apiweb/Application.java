
package com.apiweb;

import io.github.cdimascio.dotenv.Dotenv;
import jakarta.annotation.PostConstruct;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.TimeZone;

@SpringBootApplication
public class Application implements WebMvcConfigurer {

    public static void main(String[] args) {
        // Nạp file .env
        Dotenv dotenv = Dotenv.configure().ignoreIfMissing().load();
    
        // Kiểm tra thủ công xem có đọc được không (In ra console để debug)
        String dbUrl = dotenv.get("DB_URL");
        if (dbUrl == null || dbUrl.isEmpty()) {
            System.err.println("LỖI: Không tìm thấy biến DB_URL trong file .env!");
        } else {
            System.out.println("Đã nạp thành công DB_URL: " + dbUrl);
        }
    
        // Đẩy vào System Properties
        dotenv.entries().forEach(entry -> {
            System.setProperty(entry.getKey(), entry.getValue());
        });
    
        SpringApplication.run(Application.class, args);
    }

    // Thiết lập múi giờ Việt Nam
    @PostConstruct
    public void init() {
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
    }

    // Cấu hình để xem được file ảnh/CV qua URL (ví dụ: localhost:8080/uploads/cv.pdf)
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // Lấy giá trị STATIC_LOCATIONS đã nạp từ .env
        String staticLocations = System.getProperty("STATIC_LOCATIONS");

        if (staticLocations == null || staticLocations.isBlank()) {
            // Fallback: trỏ tới thư mục uploads ở gốc project
            // user.dir hiện tại là D:\jobwweb-main\BE_Job khi chạy từ module BE_Job
            String userDir = System.getProperty("user.dir");
            java.nio.file.Path projectRoot = java.nio.file.Paths.get(userDir);
            if (userDir.endsWith("BE_Job")) {
                projectRoot = projectRoot.getParent();
            }
            String uploadUri = projectRoot.resolve("uploads").toAbsolutePath().toUri().toString();
            staticLocations = uploadUri; // ví dụ: file:/D:/jobwweb-main/uploads/
        }

        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(staticLocations)
                .setCachePeriod(0);

        registry.addResourceHandler("/**")
                .addResourceLocations("classpath:/static/");
    }
}