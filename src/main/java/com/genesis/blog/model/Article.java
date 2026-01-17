package com.genesis.blog.model;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 
 * @author penggao4
 *
 */
@Data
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
	 * summary
	 */
	private String summary;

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

}
