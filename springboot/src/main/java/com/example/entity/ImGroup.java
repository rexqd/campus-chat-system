package com.example.entity;

import javax.persistence.*;

/**
 * 群组聊天
 */
@Table(name = "imgroup")
public class ImGroup {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
	/** 内容 */
	@Column(name = "content")
	private String content;
	/** 用户名 */
	@Column(name = "name")
	private String name;
	/** 头像 */
	@Column(name = "avatar")
	private String avatar;
	/** 时间 */
	@Column(name = "time")
	private String time;
	/** 类型 */
	@Column(name = "type")
	private String type;
	/** 引用的消息ID */
	@Column(name = "reply_id")
	private Integer replyId;
	/** 引用的消息内容 */
	@Column(name = "reply_content")
	private String replyContent;
	/** 引用消息的发送者 */
	@Column(name = "reply_user")
	private String replyUser;
	/** 被@的用户列表 */
	@Column(name = "mentioned_users")
	private String mentionedUsers;
	/** 是否撤回 0-未撤回 1-已撤回 */
	@Column(name = "recalled")
	private Integer recalled;
	/** 所属群聊ID */
	@Column(name = "group_id")
	private Integer groupId;
	/** 是否转发 0-原消息 1-转发消息 */
	@Column(name = "forwarded")
	private Integer forwarded;
	/** 转发来源用户 */
	@Column(name = "forward_from")
	private String forwardFrom;
	/** 原消息ID */
	@Column(name = "forward_msg_id")
	private Integer forwardMsgId;

	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		this.id = id;
	}

	public String getContent() {
		return content;
	}

	public void setContent(String content) {
		this.content = content;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getAvatar() {
		return avatar;
	}

	public void setAvatar(String avatar) {
		this.avatar = avatar;
	}

	public String getTime() {
		return time;
	}

	public void setTime(String time) {
		this.time = time;
	}

	public String getType() {
		return type;
	}

	public void setType(String type) {
		this.type = type;
	}

	public Integer getReplyId() {
		return replyId;
	}

	public void setReplyId(Integer replyId) {
		this.replyId = replyId;
	}

	public String getReplyContent() {
		return replyContent;
	}

	public void setReplyContent(String replyContent) {
		this.replyContent = replyContent;
	}

	public String getReplyUser() {
		return replyUser;
	}

	public void setReplyUser(String replyUser) {
		this.replyUser = replyUser;
	}

	public String getMentionedUsers() {
		return mentionedUsers;
	}

	public void setMentionedUsers(String mentionedUsers) {
		this.mentionedUsers = mentionedUsers;
	}

	public Integer getRecalled() {
		return recalled;
	}

	public void setRecalled(Integer recalled) {
		this.recalled = recalled;
	}

	public Integer getGroupId() {
		return groupId;
	}

	public void setGroupId(Integer groupId) {
		this.groupId = groupId;
	}

	public Integer getForwarded() {
		return forwarded;
	}

	public void setForwarded(Integer forwarded) {
		this.forwarded = forwarded;
	}

	public String getForwardFrom() {
		return forwardFrom;
	}

	public void setForwardFrom(String forwardFrom) {
		this.forwardFrom = forwardFrom;
	}

	public Integer getForwardMsgId() {
		return forwardMsgId;
	}

	public void setForwardMsgId(Integer forwardMsgId) {
		this.forwardMsgId = forwardMsgId;
	}
}
