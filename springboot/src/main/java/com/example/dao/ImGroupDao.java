package com.example.dao;

import com.example.entity.ImGroup;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

@Repository
public interface ImGroupDao extends Mapper<ImGroup> {

	List<ImGroup> findBySearch(@Param("search") ImGroup search);

	/**
	 * 搜索消息
	 * @param groupId 群聊ID
	 * @param keyword 搜索关键词
	 * @return 匹配的消息列表
	 */
		List<ImGroup> searchMessages(@Param("groupId") Integer groupId, @Param("keyword") String keyword);

		@Select("select * from (select * from imgroup where group_id = #{groupId} order by id desc limit 200) recent order by id asc")
		List<ImGroup> findRecentByGroupId(@Param("groupId") Integer groupId);

		@Select("select count(*) from imgroup")
		int countAllMessages();

		@Select("select count(*) from imgroup where time >= date_format(now(), '%Y-%m-%d 00:00:00')")
		int countTodayMessages();

}
