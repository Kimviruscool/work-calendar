package web.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.File;

/**
 * 업로드된 프로필 사진을 /uploads/** 경로로 그대로 볼 수 있게 매핑한다.
 * (업로드 파일은 classpath 밖의 실제 디스크 폴더에 저장되므로 별도 매핑이 필요하다)
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Value("${app.upload.dir}")
    private String uploadDir;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        try {
            String absolutePath = new File(uploadDir).getAbsolutePath();
            System.out.printf("[WebMvcConfig] 업로드 폴더 매핑 : /uploads/** -> %s%n", absolutePath);

            registry.addResourceHandler("/uploads/**")
                    .addResourceLocations("file:" + absolutePath + File.separator);
        } catch (Exception e) {
            System.out.println("[WebMvcConfig] addResourceHandlers() Exception 발생 : " + e);
            e.printStackTrace();
        }
    }
}
