package com.genesis.blog.webapp.utils;

import com.genesis.blog.model.Article;
import org.junit.Assert;
import org.junit.Test;

public class ArticleSanitizerTest {

    @Test
    public void shouldPreservePlainTextWithoutHtmlRewriting() {
        String value = "Java <T> 泛型、1 < 2，以及字面量 <script>alert(1)</script>";

        String cleaned = ArticleSanitizer.sanitizePlainText(value);

        // 这些字段由前端文本插值渲染；持久化层不能把技术文字吞掉或实体化。
        Assert.assertEquals(value, cleaned);
    }

    @Test
    public void shouldStripImgOnerrorFromContent() {
        String cleaned = ArticleSanitizer.sanitizeContent("<p>hi</p><img src=x onerror=alert(1)>");
        Assert.assertFalse(cleaned.toLowerCase().contains("onerror"));
        Assert.assertTrue(cleaned.contains("<p>hi</p>"));
    }

    @Test
    public void shouldKeepBenignFormattingInContent() {
        String cleaned = ArticleSanitizer.sanitizeContent("<p>hello <strong>world</strong></p>");
        Assert.assertTrue(cleaned.contains("<strong>world</strong>"));
    }

    @Test
    public void shouldStripJavascriptHrefFromContent() {
        String cleaned = ArticleSanitizer.sanitizeContent("<a href=\"javascript:alert(1)\">x</a>");
        Assert.assertFalse(cleaned.toLowerCase().contains("javascript:"));
    }

    @Test
    public void shouldHandleNullArticle() {
        ArticleSanitizer.sanitize(null);
    }

    @Test
    public void shouldSanitizeAllArticleFields() {
        Article article = new Article();
        article.setTitle("<b>t</b><script>x</script>");
        article.setSummary("<i>s</i>");
        article.setContent("<p>c</p><script>y</script>");
        article.setTag("<u>tag</u>");
        article.setModule("<em>m</em>");

        ArticleSanitizer.sanitize(article);

        Assert.assertEquals("<b>t</b><script>x</script>", article.getTitle());
        Assert.assertEquals("<i>s</i>", article.getSummary());
        Assert.assertFalse(article.getContent().toLowerCase().contains("<script"));
        Assert.assertTrue(article.getContent().contains("<p>c</p>"));
        Assert.assertEquals("<u>tag</u>", article.getTag());
        Assert.assertEquals("<em>m</em>", article.getModule());
    }

    @Test
    public void shouldReturnInputAsIsWhenBlank() {
        Assert.assertNull(ArticleSanitizer.sanitizePlainText(null));
        Assert.assertEquals("", ArticleSanitizer.sanitizePlainText(""));
        Assert.assertNull(ArticleSanitizer.sanitizeContent(null));
    }

    /*
      ================================== 此为分割线 ==================================
      以下用例锁定编辑器富文本产物必须存活，样本取自 ultra-editor 的真实输出
      ================================== 此为分割线 ==================================
     */

    @Test
    public void shouldKeepCodeBlockLanguage() {
        String cleaned = ArticleSanitizer.sanitizeContent(
                "<pre data-language=\"javascript\"><code class=\"language-javascript\">const a = 1;</code></pre>");
        // 语言有两个载体：pre 上的 data-language 与 code 上的 class，缺一都会让编辑器回落成纯文本
        Assert.assertTrue(cleaned, cleaned.contains("data-language=\"javascript\""));
        Assert.assertTrue(cleaned, cleaned.contains("class=\"language-javascript\""));
        Assert.assertTrue(cleaned, cleaned.contains("const a = 1;"));
    }

    @Test
    public void shouldKeepImageAlignmentAndCaption() {
        String cleaned = ArticleSanitizer.sanitizeContent(
                "<figure class=\"ue-figure\" data-align=\"center\">"
                        + "<img src=\"https://example.com/a.png\" alt=\"a\" width=\"320\">"
                        + "<figcaption>图注</figcaption></figure>");
        Assert.assertTrue(cleaned, cleaned.contains("<figure"));
        Assert.assertTrue(cleaned, cleaned.contains("data-align=\"center\""));
        Assert.assertTrue(cleaned, cleaned.contains("<figcaption"));
        Assert.assertTrue(cleaned, cleaned.contains("width=\"320\""));
    }

    @Test
    public void shouldKeepBareImageAlignment() {
        String cleaned = ArticleSanitizer.sanitizeContent(
                "<img src=\"https://example.com/a.png\" data-align=\"right\" width=\"200\">");
        Assert.assertTrue(cleaned, cleaned.contains("data-align=\"right\""));
    }

    @Test
    public void shouldKeepColumnLayout() {
        String cleaned = ArticleSanitizer.sanitizeContent(
                "<div class=\"ue-columns\" data-cols=\"2\">"
                        + "<div class=\"ue-column\"><p>左</p></div>"
                        + "<div class=\"ue-column\"><p>右</p></div></div>");
        Assert.assertTrue(cleaned, cleaned.contains("class=\"ue-columns\""));
        Assert.assertTrue(cleaned, cleaned.contains("data-cols=\"2\""));
        Assert.assertTrue(cleaned, cleaned.contains("class=\"ue-column\""));
    }

    @Test
    public void shouldKeepCurrentTiptapTableOutput() {
        String cleaned = ArticleSanitizer.sanitizeContent(
                "<table style=\"width: 720px\"><colgroup>"
                        + "<col style=\"width: 120px\"><col style=\"width: 120px\">"
                        + "<col style=\"width: 120px\"><col style=\"width: 120px\">"
                        + "<col style=\"width: 120px\"><col style=\"width: 120px\"></colgroup>"
                        + "<tbody><tr style=\"height: 40px\">"
                        + "<th colspan=\"6\" colwidth=\"120,120,120,120,120,120\" "
                        + "style=\"text-align: center; background-color: #51a5dc; color: #fff\">头</th>"
                        + "</tr></tbody></table>");
        Assert.assertTrue(cleaned, cleaned.contains("width: 720px"));
        Assert.assertTrue(cleaned, cleaned.contains("<col style=\"width: 120px\""));
        Assert.assertTrue(cleaned, cleaned.contains("height: 40px"));
        Assert.assertTrue(cleaned, cleaned.contains("text-align: center"));
        Assert.assertTrue(cleaned, cleaned.contains("background-color: #51a5dc"));
        Assert.assertTrue(cleaned, cleaned.contains("colspan=\"6\""));
        Assert.assertTrue(cleaned, cleaned.contains("colwidth=\"120,120,120,120,120,120\""));
    }

    @Test
    public void shouldKeepTiptapMinimumTableWidths() {
        String cleaned = ArticleSanitizer.sanitizeContent(
                "<table style=\"min-width: 200px\"><colgroup>"
                        + "<col style=\"min-width: 100px\"><col style=\"min-width: 100px\"></colgroup>"
                        + "<tbody><tr><td>左</td><td>右</td></tr></tbody></table>");

        Assert.assertTrue(cleaned, cleaned.contains("min-width: 200px"));
        Assert.assertTrue(cleaned, cleaned.contains("<col style=\"min-width: 100px\""));
    }

    @Test
    public void shouldKeepInlineTextColor() {
        String cleaned = ArticleSanitizer.sanitizeContent(
                "<p>普通<span style=\"color: #d94f3d\">红字</span></p>");
        Assert.assertTrue(cleaned, cleaned.contains("color: #d94f3d"));
    }

    @Test
    public void shouldKeepRelativeResourcesAndSafeLinkMetadata() {
        String cleaned = ArticleSanitizer.sanitizeContent(
                "<p><a href=\"/article/1#code\" target=\"_blank\" "
                        + "rel=\"nofollow custom\">站内文章</a></p>"
                        + "<img src=\"/static/a.png\" alt=\"图\">");

        Assert.assertTrue(cleaned, cleaned.contains("href=\"/article/1#code\""));
        Assert.assertTrue(cleaned, cleaned.contains("src=\"/static/a.png\""));
        Assert.assertTrue(cleaned, cleaned.contains("target=\"_blank\""));
        Assert.assertTrue(cleaned, cleaned.contains("nofollow"));
        Assert.assertTrue(cleaned, cleaned.contains("noopener"));
        Assert.assertTrue(cleaned, cleaned.contains("noreferrer"));
        Assert.assertFalse(cleaned, cleaned.contains("custom"));
    }

    @Test
    public void shouldKeepOnlyEditorClassValues() {
        String cleaned = ArticleSanitizer.sanitizeContent(
                "<pre data-language=\"java\"><code class=\"language-java fixed evil\">x</code></pre>"
                        + "<figure class=\"ue-figure modal\"><img src=\"/a.png\"></figure>"
                        + "<div class=\"tiptap-columns overlay\" data-cols=\"5\">"
                        + "<div class=\"tiptap-column hidden\"><p class=\"global\">x</p></div></div>");

        Assert.assertTrue(cleaned, cleaned.contains("class=\"language-java\""));
        Assert.assertTrue(cleaned, cleaned.contains("class=\"ue-figure\""));
        Assert.assertTrue(cleaned, cleaned.contains("class=\"tiptap-columns\""));
        Assert.assertTrue(cleaned, cleaned.contains("class=\"tiptap-column\""));
        Assert.assertTrue(cleaned, cleaned.contains("data-cols=\"5\""));
        Assert.assertFalse(cleaned, cleaned.contains("fixed"));
        Assert.assertFalse(cleaned, cleaned.contains("modal"));
        Assert.assertFalse(cleaned, cleaned.contains("overlay"));
        Assert.assertFalse(cleaned, cleaned.contains("hidden"));
        Assert.assertFalse(cleaned, cleaned.contains("global"));
    }

    @Test
    public void shouldKeepOnlySafeEditorStyleValues() {
        String cleaned = ArticleSanitizer.sanitizeContent(
                "<p><span style=\"color:#d94f3d; background-image:url(https://evil.example/t); "
                        + "position:fixed; inset:0\">文字</span></p>"
                        + "<table><tbody><tr style=\"height:80px;position:fixed\">"
                        + "<td style=\"text-align:right;background-color:rgb(17, 17, 17);"
                        + "color:#fff;z-index:999\">格</td>"
                        + "</tr></tbody></table>"
                        + "<img src=\"/a.png\" style=\"width:expression(alert(1));height:100px\">");

        Assert.assertTrue(cleaned, cleaned.contains("color: #d94f3d"));
        Assert.assertTrue(cleaned, cleaned.contains("height: 80px"));
        Assert.assertTrue(cleaned, cleaned.contains("text-align: right"));
        Assert.assertTrue(cleaned, cleaned.contains("background-color: rgb(17, 17, 17)"));
        Assert.assertTrue(cleaned, cleaned.contains("height: 100px"));
        Assert.assertFalse(cleaned, cleaned.contains("evil.example"));
        Assert.assertFalse(cleaned, cleaned.contains("position"));
        Assert.assertFalse(cleaned, cleaned.contains("inset"));
        Assert.assertFalse(cleaned, cleaned.contains("z-index"));
        Assert.assertFalse(cleaned, cleaned.contains("expression"));
    }

    @Test
    public void shouldStripInvalidEditorAttributeValues() {
        String cleaned = ArticleSanitizer.sanitizeContent(
                "<pre data-language=\"../../js\"><code>x</code></pre>"
                        + "<figure class=\"ue-figure\" data-align=\"middle\"><img src=\"/a.png\"></figure>"
                        + "<div class=\"ue-columns\" data-cols=\"99\"><div class=\"ue-column\"><p>x</p></div></div>"
                        + "<table><tbody><tr><td colwidth=\"1,2,99999\">x</td></tr></tbody></table>");

        Assert.assertFalse(cleaned, cleaned.contains("data-language"));
        Assert.assertFalse(cleaned, cleaned.contains("data-align"));
        Assert.assertFalse(cleaned, cleaned.contains("data-cols"));
        Assert.assertFalse(cleaned, cleaned.contains("colwidth"));
    }

    @Test
    public void shouldStripInvalidTableSpans() {
        String cleaned = ArticleSanitizer.sanitizeContent(
                "<table><tbody><tr>"
                        + "<td colspan=\"999999999999999999999\">x</td>"
                        + "<td rowspan=\"-1\">y</td>"
                        + "<td colspan=\"6\" rowspan=\"3\">z</td>"
                        + "</tr></tbody></table>");

        // Safelist 只校验属性名，colspan/rowspan 的值必须单独校验
        Assert.assertFalse(cleaned, cleaned.contains("999999999999999999999"));
        Assert.assertFalse(cleaned, cleaned.contains("rowspan=\"-1\""));
        Assert.assertTrue(cleaned, cleaned.contains("colspan=\"6\""));
        Assert.assertTrue(cleaned, cleaned.contains("rowspan=\"3\""));
    }

    @Test
    public void shouldStripMismatchedColumnWidths() {
        String cleaned = ArticleSanitizer.sanitizeContent(
                "<table><tbody><tr>"
                        + "<td colspan=\"6\" colwidth=\"100,100,100,100,100\">少一项</td>"
                        + "<td colspan=\"2\" colwidth=\"100,99999\">越界</td>"
                        + "</tr></tbody></table>");

        Assert.assertFalse(cleaned, cleaned.contains("colwidth"));
    }

    @Test
    public void shouldStripUnsafeTableStyles() {
        String cleaned = ArticleSanitizer.sanitizeContent(
                "<table style=\"width:100%;position:fixed;background-image:url(https://evil.example/t)\">"
                        + "<colgroup><col style=\"width:expression(alert(1));position:fixed\"></colgroup>"
                        + "<tbody><tr><td style=\"text-align:justify;position:fixed\">格</td></tr></tbody></table>");

        Assert.assertFalse(cleaned, cleaned.contains("width: 100%"));
        Assert.assertFalse(cleaned, cleaned.contains("position"));
        Assert.assertFalse(cleaned, cleaned.contains("evil.example"));
        Assert.assertFalse(cleaned, cleaned.contains("expression"));
        Assert.assertFalse(cleaned, cleaned.contains("text-align"));
    }

    @Test
    public void shouldBeIdempotent() {
        String input = "<div class=\"ue-columns\" data-cols=\"2\">"
                + "<div class=\"ue-column\"><p><span style=\"color:#51a5dc\">左</span></p></div>"
                + "<div class=\"ue-column\"><p>右</p></div></div>";

        String once = ArticleSanitizer.sanitizeContent(input);
        String twice = ArticleSanitizer.sanitizeContent(once);

        Assert.assertEquals(once, twice);
    }

    /*
      ================================== 此为分割线 ==================================
      放宽白名单后,以下攻击面必须仍然关闭
      ================================== 此为分割线 ==================================
     */

    @Test
    public void shouldStillStripEventHandlerAttributes() {
        String cleaned = ArticleSanitizer.sanitizeContent(
                "<p onclick=\"alert(1)\" class=\"x\">hi</p>"
                        + "<img src=\"a.png\" onerror=\"alert(1)\" data-align=\"left\">"
                        + "<div class=\"ue-column\" onmouseover=\"alert(1)\">x</div>");
        String lower = cleaned.toLowerCase();
        Assert.assertFalse(cleaned, lower.contains("onclick"));
        Assert.assertFalse(cleaned, lower.contains("onerror"));
        Assert.assertFalse(cleaned, lower.contains("onmouseover"));
        // 放行 class/data-* 不等于放行事件处理器,正常属性仍应留下
        Assert.assertTrue(cleaned, cleaned.contains("data-align=\"left\""));
    }

    @Test
    public void shouldStillStripDangerousTags() {
        String cleaned = ArticleSanitizer.sanitizeContent(
                "<p>hi</p><script>alert(1)</script><iframe src=\"//evil.com\"></iframe>"
                        + "<style>body{display:none}</style><form><input name=\"pwd\"></form>");
        String lower = cleaned.toLowerCase();
        Assert.assertFalse(cleaned, lower.contains("<script"));
        Assert.assertFalse(cleaned, lower.contains("<iframe"));
        Assert.assertFalse(cleaned, lower.contains("<style"));
        Assert.assertFalse(cleaned, lower.contains("<form"));
        Assert.assertFalse(cleaned, lower.contains("<input"));
        Assert.assertTrue(cleaned, cleaned.contains("<p>hi</p>"));
    }

    @Test
    public void shouldStillStripJavascriptUrlsInRichContent() {
        String cleaned = ArticleSanitizer.sanitizeContent(
                "<figure class=\"ue-figure\"><img src=\"javascript:alert(1)\" data-align=\"left\"></figure>"
                        + "<a href=\"javascript:alert(1)\" class=\"x\">x</a>"
                        + "<a href=\"java\tscript:alert(2)\">control</a>");
        Assert.assertFalse(cleaned, cleaned.toLowerCase().contains("javascript:"));
        Assert.assertFalse(cleaned, cleaned.toLowerCase().contains("java\tscript:"));
    }
}
