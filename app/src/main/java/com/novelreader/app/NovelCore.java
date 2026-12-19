package com.novelreader.app;

import java.util.regex.Pattern;
import java.util.regex.Matcher;
// 如果还用了 List/ArrayList 等也加上：
import java.util.List;
import java.util.ArrayList;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * 小说 txt 核心逻辑：章节切分 / 分页 / 新增章节 / 读写文件。
 * 章节规则：以“第XX章”开头且独占一行；该行之后到下一个章节行之前的内容为本章正文。
 */
public class NovelCore {

    /** 每一页显示的章节数量（超过 100 章自动分页） */
    public static final int PAGE_SIZE = 100;

    /** 章节标题行：第 + 数字/中文数字 + 章|回|节|篇 */
    private static final Pattern CHAPTER = Pattern.compile("^\\s*第\\s*[0-9零一二三四五六七八九十百千万两]+\\s*[章回节篇]\\s*.*$");

    public static class Chapter {
        public int no;          // 从 1 开始的章节序号（左边列表显示的数字）
        public String title;    // 章节标题行原文
        public String body;     // 本章正文（不含标题行）
        public int start, end;  // 在全文中的字符区间
        public String content() { return title + "\n" + (body == null ? "" : body); }
    }

    public static boolean isChapterLine(String s) {
        return s != null && CHAPTER.matcher(s).matches();
    }

    /** 从标题解析章节号：第三十三章->33，第105章->105，第一百零五章->105 */
    public static int chapterNumber(String title) {
        if (title == null) return -1;
        String t = title.replaceFirst("^\\s*第\\s*", "");
        Matcher m = Pattern.compile("^([0-9]+)").matcher(t);
        if (m.find()) return Integer.parseInt(m.group(1));
        return cn2int(t.replaceFirst("([章回节篇]).*$", ""));
    }

    private static final Map<Character, Integer> DIGIT = new HashMap<Character, Integer>();
    static {
        char[] k = {'零','一','二','三','四','五','六','七','八','九','两'};
        int[] v = {0,1,2,3,4,5,6,7,8,9,2};
        for (int i = 0; i < k.length; i++) DIGIT.put(k[i], v[i]);
    }

    private static int cn2int(String s) {
        if (s == null || s.length() == 0) return -1;
        int total = 0, section = 0, number = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            Integer d = DIGIT.get(c);
            if (d != null) number = d;
            else if (c == '十') { section += (number == 0 ? 1 : number) * 10; number = 0; }
            else if (c == '百') { section += (number == 0 ? 1 : number) * 100; number = 0; }
            else if (c == '千') { section += (number == 0 ? 1 : number) * 1000; number = 0; }
            else if (c == '万') { total += (section + number) * 10000; section = 0; number = 0; }
        }
        return total + section + number;
    }

    /** 把全文切分成章节列表；没有任何章节行时返回空列表 */
    public static List<Chapter> parse(String text) {
        List<Chapter> list = new ArrayList<Chapter>();
        if (text == null) return list;
        String[] lines = text.replace("\r\n", "\n").replace("\r", "\n").split("\n", -1);
        int pos = 0, idx = 0;
        Chapter cur = null;
        for (String line : lines) {
            int len = line.length() + 1;
            if (isChapterLine(line)) {
                cur = new Chapter();
                cur.no = ++idx;
                cur.title = line.trim();
                cur.body = "";
                cur.start = pos;
                cur.end = pos + len;
                list.add(cur);
            } else if (cur != null) {
                cur.body += line + "\n";
                cur.end = pos + len;
            }
            pos += len;
        }
        return list;
    }

    public static int pageCount(int chapterCount) {
        return Math.max(1, (chapterCount + PAGE_SIZE - 1) / PAGE_SIZE);
    }

    /** 第 no(1基) 章位于第几页(0基) */
    public static int pageOf(int no) {
        return (no - 1) / PAGE_SIZE;
    }

    /** 新增章节：标题独占一行 + 回车 + 新内容，末尾补一个换行 */
    public static String buildAppend(String title, String body) {
        StringBuilder sb = new StringBuilder();
        sb.append(title == null ? "" : title.trim()).append("\n");
        sb.append(body == null ? "" : body.replace("\r\n", "\n"));
        if (sb.length() == 0 || sb.charAt(sb.length() - 1) != '\n') sb.append("\n");
        return sb.toString();
    }

    /** 由章节列表重新拼回全文（用于整体保存） */
    public static String rewrite(List<Chapter> cs) {
        StringBuilder sb = new StringBuilder();
        for (Chapter c : cs) {
            sb.append(c.title).append("\n").append(c.body == null ? "" : c.body);
            if (sb.length() == 0 || sb.charAt(sb.length() - 1) != '\n') sb.append("\n");
        }
        return sb.toString();
    }

    /** 读取文本：UTF-8 优先，自动去掉 BOM；非合法 UTF-8 时回退 GBK */
    public static String readFile(File f) throws IOException {
        FileInputStream in = new FileInputStream(f);
        try {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            byte[] b = bo.toByteArray();
            if (b.length >= 3 && (b[0] & 0xFF) == 0xEF && (b[1] & 0xFF) == 0xBB && (b[2] & 0xFF) == 0xBF) {
                return new String(b, 3, b.length - 3, "UTF-8");
            }
            try {
                return StandardCharsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(b)).toString();
            } catch (Exception e) {
                return new String(b, "GBK");
            }
        } finally {
            in.close();
        }
    }

    /** 以 UTF-8 无 BOM 写入 */
    public static void writeFile(File f, String s) throws IOException {
        FileOutputStream out = new FileOutputStream(f, false);
        try {
            out.write(s.replace("\r\n", "\n").getBytes("UTF-8"));
            out.flush();
        } finally {
            out.close();
        }
    }

    /** 追加写入（新增章节用），UTF-8 无 BOM */
    public static void appendFile(File f, String s) throws IOException {
        FileOutputStream out = new FileOutputStream(f, true);
        try {
            out.write(s.replace("\r\n", "\n").getBytes("UTF-8"));
            out.flush();
        } finally {
            out.close();
        }
    }
}