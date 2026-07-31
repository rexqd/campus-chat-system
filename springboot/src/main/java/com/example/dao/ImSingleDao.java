package com.example.dao;

import com.example.entity.ImSingle;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.springframework.stereotype.Repository;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

@Repository
public interface ImSingleDao extends Mapper<ImSingle> {

	@Select("select * from imsingle where (fromuser = #{fromUser} and touser = #{toUser}) or (fromuser = #{toUser} and touser = #{fromUser})")
		List<ImSingle> findByUsername(@Param("fromUser") String fromUser, @Param("toUser") String toUser);

		@Select("select * from (select * from imsingle where (fromuser = #{fromUser} and touser = #{toUser}) or (fromuser = #{toUser} and touser = #{fromUser}) order by id desc limit 200) recent order by id asc")
		List<ImSingle> findRecentByUsername(@Param("fromUser") String fromUser, @Param("toUser") String toUser);

	@Select("select * from imsingle where touser = #{toUser} and readed = 0")
		List<ImSingle> findByToUsername(String toUser);

		@Update("update imsingle set readed = 1 where touser = #{toUser} and fromuser = #{fromUser} and readed = 0")
		void markConversationRead(@Param("toUser") String toUser, @Param("fromUser") String fromUser);

		@Select("select count(*) from imsingle")
		int countAllMessages();

		@Select("select count(*) from imsingle where time >= date_format(now(), '%Y-%m-%d 00:00:00')")
		int countTodayMessages();

	/**
	 * 搜索消息
	 * @param fromUser 发送方
	 * @param toUser 接收方
	 * @param keyword 搜索关键词
	 * @return 匹配的消息列表
	 */
	@Select("select * from imsingle where ((fromuser = #{fromUser} and touser = #{toUser}) or (fromuser = #{toUser} and touser = #{fromUser})) and content like concat('%', #{keyword}, '%') and recalled != 1 order by time asc")
	List<ImSingle> searchMessages(@Param("fromUser") String fromUser, @Param("toUser") String toUser, @Param("keyword") String keyword);
}
