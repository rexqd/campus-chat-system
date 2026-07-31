package com.example.dao;

import com.example.entity.GroupFile;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.springframework.stereotype.Repository;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

@Repository
public interface GroupFileDao extends Mapper<GroupFile> {

    /**
     * 根据群聊ID查询文件列表（按上传时间倒序）
     */
    @Select("SELECT * FROM group_file WHERE group_id = #{groupId} ORDER BY upload_time DESC")
    List<GroupFile> findByGroupId(@Param("groupId") Integer groupId);
    
    /**
     * 增加下载次数
     */
    @Update("UPDATE group_file SET download_count = download_count + 1 WHERE id = #{id}")
    void incrementDownloadCount(@Param("id") Integer id);
}
