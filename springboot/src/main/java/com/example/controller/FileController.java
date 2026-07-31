package com.example.controller;

import com.example.common.Result;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.PostConstruct;
import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/** 通用聊天文件上传与读取。 */
@RestController
@RequestMapping("/files")
public class FileController {
    private static final Set<String> ALLOWED_EXTENSIONS = new HashSet<>(Arrays.asList(
            "png", "jpg", "jpeg", "gif", "webp", "pdf", "txt", "doc", "docx",
            "xls", "xlsx", "ppt", "pptx", "zip"
    ));
    private static final long MAX_FILE_SIZE = 20L * 1024 * 1024;

    @Value("${app.file.storage-path:}")
    private String configuredStoragePath;
    private Path storageRoot;

    @PostConstruct
    public void initStorage() throws IOException {
        String root = configuredStoragePath == null || configuredStoragePath.trim().isEmpty()
                ? System.getProperty("user.dir") + "/file"
                : configuredStoragePath;
        storageRoot = Paths.get(root).toAbsolutePath().normalize();
        Files.createDirectories(storageRoot);
    }

    @PostMapping("/upload")
    public Result upload(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return Result.error("文件不能为空");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            return Result.error("文件不能超过20MB");
        }
        try {
            String originalName = safeOriginalName(file.getOriginalFilename());
            String extension = extensionOf(originalName);
            if (!ALLOWED_EXTENSIONS.contains(extension)) {
                return Result.error("不支持该文件类型");
            }
            if (Arrays.asList("png", "jpg", "jpeg", "gif", "webp").contains(extension)
                    && !hasValidImageSignature(file, extension)) {
                return Result.error("图片文件内容与扩展名不匹配");
            }
            String storedName = UUID.randomUUID().toString().replace("-", "") + "-" + originalName;
            Path target = resolveStoredFile(storedName);
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            return Result.success(storedName);
        } catch (Exception e) {
            return Result.error("文件上传失败");
        }
    }

    /** 图片和头像使用不可执行的白名单文件类型公开读取。 */
    @GetMapping("/public/{fileName:.+}")
    public ResponseEntity<FileSystemResource> publicFile(@org.springframework.web.bind.annotation.PathVariable String fileName) {
        try {
            String extension = extensionOf(fileName);
            if (!Arrays.asList("png", "jpg", "jpeg", "gif", "webp").contains(extension)) {
                return ResponseEntity.status(403).build();
            }
            return fileResponse(fileName, false);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @GetMapping("/download")
    public ResponseEntity<FileSystemResource> download(@RequestParam String fileName) {
        try {
            return fileResponse(fileName, true);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    private ResponseEntity<FileSystemResource> fileResponse(String storedName, boolean attachment) throws IOException {
        Path file = resolveStoredFile(storedName);
        if (!Files.isRegularFile(file)) {
            return ResponseEntity.notFound().build();
        }
        String displayName = storedName.contains("-") ? storedName.substring(storedName.indexOf('-') + 1) : storedName;
        MediaType mediaType = attachment ? MediaType.APPLICATION_OCTET_STREAM : detectMediaType(file);
        ResponseEntity.BodyBuilder response = ResponseEntity.ok()
                .header("X-Content-Type-Options", "nosniff")
                .contentType(mediaType)
                .contentLength(Files.size(file));
        if (attachment) {
            String encoded = URLEncoder.encode(displayName, StandardCharsets.UTF_8.name()).replace("+", "%20");
            response.header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encoded);
        }
        return response.body(new FileSystemResource(file));
    }

    private Path resolveStoredFile(String name) {
        if (name == null || name.trim().isEmpty() || !Paths.get(name).getFileName().toString().equals(name)) {
            throw new IllegalArgumentException("Invalid file name");
        }
        Path result = storageRoot.resolve(name).normalize();
        if (!result.startsWith(storageRoot)) {
            throw new IllegalArgumentException("Invalid file path");
        }
        return result;
    }

    private String safeOriginalName(String originalName) {
        String baseName = originalName == null ? "" : Paths.get(originalName).getFileName().toString();
        baseName = baseName.replaceAll("[^\\p{L}\\p{N}._()（）-]", "_");
        if (baseName.isEmpty() || baseName.length() > 180) {
            throw new IllegalArgumentException("Invalid file name");
        }
        return baseName;
    }

    private String extensionOf(String fileName) {
        int dot = fileName == null ? -1 : fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private MediaType detectMediaType(Path file) {
        try {
            String contentType = Files.probeContentType(file);
            return contentType == null ? MediaType.APPLICATION_OCTET_STREAM : MediaType.parseMediaType(contentType);
        } catch (Exception e) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
    }

    private boolean hasValidImageSignature(MultipartFile file, String extension) throws IOException {
        byte[] header = new byte[12];
        int length;
        try (InputStream input = file.getInputStream()) {
            length = input.read(header);
        }
        if (length < 4) {
            return false;
        }
        if ("png".equals(extension)) {
            return length >= 8 && (header[0] & 0xff) == 0x89 && header[1] == 'P'
                    && header[2] == 'N' && header[3] == 'G';
        }
        if ("jpg".equals(extension) || "jpeg".equals(extension)) {
            return (header[0] & 0xff) == 0xff && (header[1] & 0xff) == 0xd8 && (header[2] & 0xff) == 0xff;
        }
        if ("gif".equals(extension)) {
            return header[0] == 'G' && header[1] == 'I' && header[2] == 'F' && header[3] == '8';
        }
        return length >= 12 && header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F'
                && header[8] == 'W' && header[9] == 'E' && header[10] == 'B' && header[11] == 'P';
    }
}
