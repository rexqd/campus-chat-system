package com.example.entity;

import javax.persistence.*;

/**
 * 群文件实体类
 */
@Table(name = "group_file") //对应表名
public class GroupFile {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    
    /** 群聊ID */
    @Column(name = "group_id")
    private Integer groupId;
    
    /** 文件名 */
    @Column(name = "file_name")
    private String fileName;
    
    /** 文件路径 */
    @Column(name = "file_path")
    private String filePath;
    
    /** 文件大小 */
    @Column(name = "file_size")
    private Long fileSize;
    
    /** 文件类型 */
    @Column(name = "file_type")
    private String fileType;
    
    /** 上传者ID */
    @Column(name = "uploader_id")
    private Integer uploaderId;
    
    /** 上传者姓名 */
    @Column(name = "uploader_name")
    private String uploaderName;
    
    /** 上传时间 */
    @Column(name = "upload_time")
    private String uploadTime;
    
    /** 下载次数 */
    @Column(name = "download_count")
    private Integer downloadCount;
    
    /** 文件描述 */
    @Column(name = "description")
    private String description;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getGroupId() {
        return groupId;
    }

    public void setGroupId(Integer groupId) {
        this.groupId = groupId;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public Long getFileSize() {
        return fileSize;
    }

    public void setFileSize(Long fileSize) {
        this.fileSize = fileSize;
    }

    public String getFileType() {
        return fileType;
    }

    public void setFileType(String fileType) {
        this.fileType = fileType;
    }

    public Integer getUploaderId() {
        return uploaderId;
    }

    public void setUploaderId(Integer uploaderId) {
        this.uploaderId = uploaderId;
    }

    public String getUploaderName() {
        return uploaderName;
    }

    public void setUploaderName(String uploaderName) {
        this.uploaderName = uploaderName;
    }

    public String getUploadTime() {
        return uploadTime;
    }

    public void setUploadTime(String uploadTime) {
        this.uploadTime = uploadTime;
    }

    public Integer getDownloadCount() {
        return downloadCount;
    }

    public void setDownloadCount(Integer downloadCount) {
        this.downloadCount = downloadCount;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
