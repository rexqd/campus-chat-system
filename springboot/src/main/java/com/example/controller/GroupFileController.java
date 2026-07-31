package com.example.controller;

import com.example.common.JwtTokenUtils;
import com.example.common.Result;
import com.example.entity.GroupFile;
import com.example.entity.User;
import com.example.service.AuthorizationService;
import com.example.service.GroupFileService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.Arrays;
import java.util.HashSet;
import java.util.UUID;

@RestController
@RequestMapping("/groupFile")
public class GroupFileController {
    private static final long MAX_FILE_SIZE = 20L * 1024 * 1024;
    private static final Set<String> ALLOWED_EXTENSIONS = new HashSet<>(Arrays.asList(
            "png", "jpg", "jpeg", "gif", "webp", "pdf", "txt", "doc", "docx",
            "xls", "xlsx", "ppt", "pptx", "zip"
    ));

    @Resource
    private GroupFileService groupFileService;
    @Resource
    private AuthorizationService authorizationService;
    @Value("${app.group-file.storage-path:}")
    private String configuredStoragePath;
    private Path storageRoot;

    @PostConstruct
    public void initStorage() throws Exception {
        String root = configuredStoragePath == null || configuredStoragePath.trim().isEmpty()
                ? System.getProperty("user.dir") + "/files"
                : configuredStoragePath;
        storageRoot = Paths.get(root).toAbsolutePath().normalize();
        Files.createDirectories(storageRoot);
    }

    @PostMapping("/upload")
    public Result upload(@RequestParam("file") MultipartFile file,
                         @RequestParam("groupId") Integer groupId,
                         @RequestParam(value = "description", required = false) String description) {
        User currentUser = JwtTokenUtils.getCurrentUser();
        authorizationService.requireGroupMember(currentUser, groupId);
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
            String storedName = UUID.randomUUID().toString().replace("-", "") + "." + extension;
            Files.copy(file.getInputStream(), resolve(storedName), StandardCopyOption.REPLACE_EXISTING);

            GroupFile groupFile = new GroupFile();
            groupFile.setGroupId(groupId);
            groupFile.setFileName(originalName);
            groupFile.setFilePath(storedName);
            groupFile.setFileSize(file.getSize());
            groupFile.setFileType("." + extension);
            groupFile.setUploaderId(currentUser.getId());
            groupFile.setUploaderName(currentUser.getName());
            groupFile.setDescription(description == null ? null : description.substring(0, Math.min(description.length(), 500)));
            groupFileService.upload(groupFile);
            return Result.success(groupFile);
        } catch (Exception e) {
            return Result.error("文件上传失败");
        }
    }

    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Integer id) {
        User currentUser = JwtTokenUtils.getCurrentUser();
        GroupFile groupFile = groupFileService.findById(id);
        if (groupFile == null) {
            return Result.error("文件不存在");
        }
        authorizationService.requireGroupMember(currentUser, groupFile.getGroupId());
        if (!currentUser.getId().equals(groupFile.getUploaderId())
                && !authorizationService.canManageGroup(currentUser, groupFile.getGroupId())) {
            return Result.error("只有上传者或群管理员可以删除文件");
        }
        try {
            Files.deleteIfExists(resolve(groupFile.getFilePath()));
            groupFileService.delete(id);
            return Result.success();
        } catch (Exception e) {
            return Result.error("文件删除失败");
        }
    }

    @GetMapping("/list/{groupId}")
    public Result list(@PathVariable Integer groupId) {
        authorizationService.requireGroupMember(JwtTokenUtils.getCurrentUser(), groupId);
        return Result.success(groupFileService.findByGroupId(groupId));
    }

    @GetMapping("/download/{id}")
    public ResponseEntity<FileSystemResource> download(@PathVariable Integer id) {
        GroupFile groupFile = groupFileService.findById(id);
        if (groupFile == null) {
            return ResponseEntity.notFound().build();
        }
        authorizationService.requireGroupMember(JwtTokenUtils.getCurrentUser(), groupFile.getGroupId());
        try {
            Path file = resolve(groupFile.getFilePath());
            if (!Files.isRegularFile(file)) {
                return ResponseEntity.notFound().build();
            }
            groupFileService.incrementDownloadCount(id);
            String encoded = URLEncoder.encode(groupFile.getFileName(), StandardCharsets.UTF_8.name()).replace("+", "%20");
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encoded)
                    .header("X-Content-Type-Options", "nosniff")
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .contentLength(Files.size(file))
                    .body(new FileSystemResource(file));
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    private Path resolve(String fileName) {
        if (fileName == null || !Paths.get(fileName).getFileName().toString().equals(fileName)) {
            throw new IllegalArgumentException("Invalid file name");
        }
        Path result = storageRoot.resolve(fileName).normalize();
        if (!result.startsWith(storageRoot)) {
            throw new IllegalArgumentException("Invalid file path");
        }
        return result;
    }

    private String safeOriginalName(String name) {
        String value = name == null ? "" : Paths.get(name).getFileName().toString();
        value = value.replaceAll("[^\\p{L}\\p{N}._()（）-]", "_");
        if (value.isEmpty() || value.length() > 180) {
            throw new IllegalArgumentException("Invalid file name");
        }
        return value;
    }

    private String extensionOf(String name) {
        int dot = name == null ? -1 : name.lastIndexOf('.');
        return dot < 0 || dot == name.length() - 1 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
