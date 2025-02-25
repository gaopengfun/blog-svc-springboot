package com.genesis.blog.service.model;

import java.io.Serializable;
import java.util.Date;

/**
 * 
 * @author penggao4
 *
 */
public class Article implements Serializable {

	/**
	 * UID
	 */
	private static final long serialVersionUID = 1175278344326236407L;

	/**
	 * id
	 */
	private Long id;

	/**
	 * author
	 */
	private String author;

	/**
	 * title
	 */
	private String title;

	/**
	 * content
	 */
	private String content;

	/**
	 * module
	 */
	private String module;

	/**
	 * status
	 */
	private String status;

	/**
	 * tag
	 */
	private String tag;

	/**
	 * reviews
	 */
	private Integer reviews;

	/**
	 * createTime
	 */
	private Date createTime;

	/**
	 * updateTime
	 */
	private Date updateTime;

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getAuthor() {
		return author;
	}

	public void setAuthor(String author) {
		this.author = author;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public String getContent() {
		return content;
	}

	public void setContent(String content) {
		this.content = content;
	}

	public String getModule() {
		return module;
	}

	public void setModule(String module) {
		this.module = module;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public String getTag() {
		return tag;
	}

	public void setTag(String tag) {
		this.tag = tag;
	}

	public Integer getReviews() {
		return reviews;
	}

	public void setReviews(Integer reviews) {
		this.reviews = reviews;
	}

	public Date getCreateTime() {
		return createTime;
	}

	public void setCreateTime(Date createTime) {
		this.createTime = createTime;
	}

	public Date getUpdateTime() {
		return updateTime;
	}

	public void setUpdateTime(Date updateTime) {
		this.updateTime = updateTime;
	}

}
