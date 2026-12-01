package com.genesis.blog.webapp.utils;

import com.genesis.blog.model.Article;
import org.apache.commons.lang3.StringUtils;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.safety.Safelist;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 文章字段持久化边界：普通字段保持纯文本，正文按编辑器协议净化为安全 HTML。
 *
 * @author penggao4
 */
public final class ArticleSanitizer {

    // Jsoup 校验相对 URL 协议时需要基准地址；preserveRelativeLinks(true) 保证输出仍是原相对地址。
    private static final String CONTENT_BASE_URI = "https://gaopeng.fun/";

    /**
     * 正文白名单：在 Safelist.relaxed() 之上补齐 ultra-editor 的持久化产物。
     *
     * <p>Safelist 负责标签、属性名和 URL 协议；class、data-*、style 还会在清洗前做值级校验。
     * 不能只放行属性名：任意 style 可以发起外链请求或覆盖页面，任意 class 也可能命中宿主页面
     * 的全局样式与交互钩子。
     */
    private static final Safelist CONTENT_SAFELIST = buildContentSafelist();

    // 编辑器协议属性：代码语言最多 64 位，多栏布局固定支持 1 到 5 栏。
    private static final Pattern LANGUAGE = Pattern.compile("[A-Za-z0-9][A-Za-z0-9_-]{0,63}");
    private static final Pattern COLUMN_COUNT = Pattern.compile("[1-5]");

    // Tiptap 用逗号分隔的 colwidth 表示合并单元格覆盖的每一列宽度，每项限制为 1 到 9999。
    private static final Pattern COLUMN_WIDTH_ITEM = Pattern.compile("[1-9]\\d{0,3}");
    private static final Pattern TABLE_SPAN = Pattern.compile("[1-9]\\d{0,3}");

    // style 只接受编辑器会生成的颜色和尺寸字面量，不接受 url()、变量、表达式或任意 CSS 函数。
    private static final Pattern HEX_COLOR = Pattern.compile("(?i)#(?:[0-9a-f]{3}|[0-9a-f]{4}|[0-9a-f]{6}|[0-9a-f]{8})");
    private static final Pattern RGB_COLOR = Pattern.compile("(?i)rgba?\\([0-9.,%\\s/]+\\)");
    private static final Pattern DIMENSION = Pattern.compile("(?:0|[1-9]\\d{0,3})(?:\\.\\d{1,2})?(?:px|%)");
    // 表格总宽度可能是多列宽度之和，因此上限高于单列/图片尺寸，并且仅允许 px。
    private static final Pattern TABLE_DIMENSION = Pattern.compile("(?:0|[1-9]\\d{0,6})(?:\\.\\d{1,2})?px");
    private static final Pattern TABLE_CELL_ALIGNMENT = Pattern.compile("(?i)(?:left|center|right)");

    private ArticleSanitizer() {
    }

    private static Safelist buildContentSafelist() {
        return Safelist.relaxed()
                // 新版本修复了 preserveRelativeLinks 的协议绕过问题，可安全保留站内链接与图片。
                .preserveRelativeLinks(true)
                // 这里只登记允许出现的属性名，class/data/style 的属性值会在 Jsoup.clean 前进一步过滤。
                .addTags("figure", "figcaption", "hr", "s")
                .addAttributes("a", "target", "rel")
                .addAttributes("code", "class")
                .addAttributes("pre", "data-language")
                .addAttributes("figure", "class", "data-align")
                .addAttributes("img", "data-align")
                .addAttributes("div", "class", "data-cols")
                .addAttributes("table", "style")
                .addAttributes("col", "style")
                .addAttributes("tr", "style")
                .addAttributes("td", "style", "colwidth")
                .addAttributes("th", "style", "colwidth")
                .addAttributes("span", "style")
                .addAttributes("img", "style");
    }

    /**
     * 普通字段按纯文本契约存储，不在持久化时做 HTML 编解码。
     *
     * <p>标题、摘要、分类和标签由前端通过文本插值或表单 value 使用，渲染层会按上下文转义。
     * 使用 HTML Cleaner 反而会吞掉 {@code <T>} 并把比较符永久改写为实体。
     */
    public static String sanitizePlainText(String value) {
        return value;
    }

    /**
     * 净化正文 HTML，同时保留 ultra-editor 可往返编辑的持久化属性。
     *
     * <p>处理分为两层：先在 DOM 上过滤 class、data、style 等属性值，再由 Jsoup Safelist
     * 删除危险标签、未登记属性和 javascript 等危险 URL 协议。先做值过滤可以避免 Safelist
     * 只校验属性名而放过危险 CSS 或宿主页面 class。
     */
    public static String sanitizeContent(String value) {
        if (StringUtils.isBlank(value)) {
            return value;
        }
        Document document = Jsoup.parseBodyFragment(value);
        Element body = document.body();
        sanitizeClasses(body);
        sanitizeDataAttributes(body);
        sanitizeStyles(body);
        sanitizeLinks(body);
        // prettyPrint(false) 避免净化过程仅因格式化产生大量无意义的正文差异。
        return Jsoup.clean(
                body.html(),
                CONTENT_BASE_URI,
                CONTENT_SAFELIST,
                new Document.OutputSettings().prettyPrint(false));
    }

    /** 仅保留编辑器持久化所需的 class，避免命中宿主页面的全局样式或交互钩子。 */
    private static void sanitizeClasses(Element body) {
        for (Element element : body.select("[class]")) {
            List<String> allowed = new ArrayList<>();
            for (String className : element.classNames()) {
                if (isAllowedClass(element.tagName(), className)) {
                    allowed.add(className);
                }
            }
            if (allowed.isEmpty()) {
                element.removeAttr("class");
            } else {
                element.attr("class", String.join(" ", allowed));
            }
        }
    }

    private static boolean isAllowedClass(String tagName, String className) {
        if ("code".equals(tagName) && className.startsWith("language-")) {
            return LANGUAGE.matcher(className.substring("language-".length())).matches();
        }
        if ("figure".equals(tagName)) {
            return "ue-figure".equals(className) || "tiptap-figure".equals(className);
        }
        if ("div".equals(tagName)) {
            return "ue-columns".equals(className)
                    || "ue-column".equals(className)
                    || "tiptap-columns".equals(className)
                    || "tiptap-column".equals(className);
        }
        return false;
    }

    /** 校验代码语言、图片对齐、多栏数量和表格列宽等编辑器私有属性。 */
    private static void sanitizeDataAttributes(Element body) {
        for (Element pre : body.select("pre[data-language]")) {
            if (!LANGUAGE.matcher(pre.attr("data-language")).matches()) {
                pre.removeAttr("data-language");
            }
        }
        for (Element element : body.select("figure[data-align], img[data-align]")) {
            String align = element.attr("data-align").toLowerCase(Locale.ROOT);
            if (!"left".equals(align) && !"center".equals(align) && !"right".equals(align)) {
                element.removeAttr("data-align");
            } else {
                element.attr("data-align", align);
            }
        }
        for (Element div : body.select("div[data-cols]")) {
            boolean columnContainer = div.hasClass("ue-columns") || div.hasClass("tiptap-columns");
            if (!columnContainer || !COLUMN_COUNT.matcher(div.attr("data-cols")).matches()) {
                div.removeAttr("data-cols");
            }
        }
        // Safelist 只校验属性名，colspan/rowspan 的值必须单独限制为正整数
        for (Element cell : body.select("td[colspan], th[colspan], td[rowspan], th[rowspan]")) {
            removeInvalidSpan(cell, "colspan");
            removeInvalidSpan(cell, "rowspan");
        }
        for (Element cell : body.select("td[colwidth], th[colwidth]")) {
            if (!hasValidColumnWidths(cell)) {
                cell.removeAttr("colwidth");
            }
        }
    }

    /**
     * 校验 Tiptap 表格的 colwidth 数组。
     *
     * <p>普通单元格默认 colspan=1；合并单元格的 colwidth 项数必须与 colspan 相同。
     * 不对数组项数写死上限，因为表格可以从工具栏的初始列数继续增加列。
     */
    private static void removeInvalidSpan(Element cell, String attribute) {
        if (cell.hasAttr(attribute) && !TABLE_SPAN.matcher(cell.attr(attribute)).matches()) {
            cell.removeAttr(attribute);
        }
    }

    private static boolean hasValidColumnWidths(Element cell) {
        String[] widths = cell.attr("colwidth").split(",", -1);
        int colspan = 1;
        if (cell.hasAttr("colspan")) {
            String value = cell.attr("colspan");
            if (!TABLE_SPAN.matcher(value).matches()) {
                return false;
            }
            colspan = Integer.parseInt(value);
        }
        if (widths.length != colspan) {
            return false;
        }
        for (String width : widths) {
            if (!COLUMN_WIDTH_ITEM.matcher(width).matches()) {
                return false;
            }
        }
        return true;
    }

    /**
     * 逐条重建 style，只留下标签、属性和值三者组合均在白名单中的声明。
     * 任一非法声明只会被单独丢弃，不影响同一 style 中其它安全声明。
     */
    private static void sanitizeStyles(Element body) {
        for (Element element : body.select("[style]")) {
            List<String> allowed = new ArrayList<>();
            for (String declaration : element.attr("style").split(";")) {
                int separator = declaration.indexOf(':');
                if (separator <= 0) {
                    continue;
                }
                String property = declaration.substring(0, separator).trim().toLowerCase(Locale.ROOT);
                String value = declaration.substring(separator + 1).trim();
                if (isAllowedStyle(element.tagName(), property, value)) {
                    allowed.add(property + ": " + value);
                }
            }
            if (allowed.isEmpty()) {
                element.removeAttr("style");
            } else {
                element.attr("style", String.join("; ", allowed));
            }
        }
    }

    /** 按编辑器真实输出限定每种标签可用的 CSS 属性和值。 */
    private static boolean isAllowedStyle(String tagName, String property, String value) {
        if (("table".equals(tagName) || "col".equals(tagName))
                && ("width".equals(property) || "min-width".equals(property))) {
            return TABLE_DIMENSION.matcher(value).matches();
        }
        if ("tr".equals(tagName) && "height".equals(property)) {
            return DIMENSION.matcher(value).matches();
        }
        if (("td".equals(tagName) || "th".equals(tagName)) && "text-align".equals(property)) {
            return TABLE_CELL_ALIGNMENT.matcher(value).matches();
        }
        if (("td".equals(tagName) || "th".equals(tagName))
                && ("background-color".equals(property) || "color".equals(property))) {
            return isColor(value);
        }
        if ("span".equals(tagName) && "color".equals(property)) {
            return isColor(value);
        }
        return "img".equals(tagName)
                && ("width".equals(property) || "height".equals(property))
                && DIMENSION.matcher(value).matches();
    }

    private static boolean isColor(String value) {
        return HEX_COLOR.matcher(value).matches() || RGB_COLOR.matcher(value).matches();
    }

    /**
     * 规范链接窗口和 rel 元数据：只允许新窗口目标，并强制补齐反向标签页劫持防护。
     */
    private static void sanitizeLinks(Element body) {
        for (Element link : body.select("a[target], a[rel]")) {
            boolean opensNewWindow = "_blank".equalsIgnoreCase(link.attr("target"));
            if (link.hasAttr("target")) {
                if (opensNewWindow) {
                    link.attr("target", "_blank");
                } else {
                    link.removeAttr("target");
                }
            }

            Set<String> rel = new LinkedHashSet<>();
            for (String token : link.attr("rel").toLowerCase(Locale.ROOT).split("\\s+")) {
                if ("nofollow".equals(token) || "noopener".equals(token) || "noreferrer".equals(token)) {
                    rel.add(token);
                }
            }
            if (opensNewWindow) {
                rel.add("noopener");
                rel.add("noreferrer");
            }
            if (rel.isEmpty()) {
                link.removeAttr("rel");
            } else {
                link.attr("rel", String.join(" ", rel));
            }
        }
    }

    /** 在文章写入边界统一处理普通字段与富文本字段。 */
    public static void sanitize(Article article) {
        if (article == null) {
            return;
        }
        article.setTitle(sanitizePlainText(article.getTitle()));
        article.setSummary(sanitizePlainText(article.getSummary()));
        article.setTag(sanitizePlainText(article.getTag()));
        article.setModule(sanitizePlainText(article.getModule()));
        article.setContent(sanitizeContent(article.getContent()));
    }
}
