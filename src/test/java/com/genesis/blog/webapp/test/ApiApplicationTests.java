package com.genesis.blog.webapp.test;

import com.genesis.blog.service.ArticleService;
import com.genesis.blog.model.Article;
import com.genesis.blog.webapp.utils.SftpUtil;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringRunner;

import javax.annotation.Resource;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Date;
import java.util.List;

@RunWith(SpringRunner.class)
@SpringBootTest
public class ApiApplicationTests {

	/**
	 * 这是一组手工联调测试：需要本机 MySQL/SFTP，并会真实改测试库。
	 * 默认跳过，避免干净的构建机在 mvn test/package 阶段连接失败。
	 */
	@BeforeClass
	public static void requireIntegrationEnvironment() {
		Assume.assumeTrue(
				"需要本地 blog_test 库与 SFTP；使用 mvn test -DrunIntegrationTests=true 开启",
				Boolean.getBoolean("runIntegrationTests"));
	}

	@Resource
	ArticleService articleService;

	@Resource
	SftpUtil sftpUtil;

	@Test
	public void testAdd() {
		Article articles = new Article();
		articles.setAuthor("a1");
		articles.setTitle("qqq");
		articles.setContent("ssss");
		articles.setModule("FEFE");
		articles.setStatus("1");
		articles.setReviews(0);
		articles.setTag("ddd,ddd,ddd");
		articles.setCreateTime(new Date());

		Long id = articleService.add(articles);
		System.out.println("新增数据：" + id);
	}

	@Test
	public void testGet() {
		List<Article> articles = articleService.get("3");
		System.out.println(articles);
	}

	@Test
	public void testGetById() {
		Article articles = articleService.getById(3L);
		System.out.println(articles);
	}

	@Test
	public void testAddReview() {
		articleService.addReview(2L);
		articleService.addReview(2L);
		articleService.addReview(2L);
	}

	@Test
	public void testUpdate() {
		Article articles = new Article();
		articles.setId(2L);
		articles.setAuthor("HHH");
		articleService.edit(articles);
	}

	@Test
	public void testDel() {
		articleService.del(1L);
	}

	@Test
	public void testUpload() {
		String imgUrl = "https://static.zhixue.com/zhixue.png";

		try {
			URL url = new URL(imgUrl);
			HttpURLConnection connection = (HttpURLConnection) url.openConnection();

			// 设置请求属性（可选）
			connection.setRequestMethod("GET");
			connection.setConnectTimeout(5000);  // 5秒连接超时
			connection.setReadTimeout(10000);    // 10秒读取超时

			// 获取响应状态码
			int statusCode = connection.getResponseCode();
			if (statusCode != HttpURLConnection.HTTP_OK) {
				throw new IOException("HTTP响应异常: " + statusCode);
			}

			try (InputStream inputStream = connection.getInputStream()) {
				sftpUtil.upload(inputStream, "11111.jpg");
			}

		} catch (IOException e) {
			System.err.println("处理过程中发生错误: " + e.getMessage());
		}
	}

}