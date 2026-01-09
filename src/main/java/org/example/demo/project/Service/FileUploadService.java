package org.example.demo.project.Service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

@Service
public class FileUploadService {

    private final String uploadDir = "src/main/resources/static/uploads/categories/";

    public String uploadImage(MultipartFile file) {
        try {
            String fileName = System.currentTimeMillis() + "_" + file.getOriginalFilename();
            Path path = Paths.get(uploadDir + fileName);
            Files.createDirectories(path.getParent());
            Files.write(path, file.getBytes());
            return "http://localhost:8080/uploads/categories/" + fileName;
        } catch (Exception e) {
            throw new RuntimeException("Failed to upload image");
        }
    }

    public List<String> uploadMultipleImages(List<MultipartFile> files) {
        List<String> imageUrls = new ArrayList<>();

        for (MultipartFile file : files) {
            String url = uploadImage(file);
            imageUrls.add(url);
        }

        return imageUrls;
    }

}
