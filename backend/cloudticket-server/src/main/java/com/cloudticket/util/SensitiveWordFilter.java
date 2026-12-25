package com.cloudticket.util;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * 敏感词过滤器（手写 DFA 字典树）
 *
 * <p>词表来自 classpath 根目录 {@code sensitive-words.txt}（一行一个词，# 开头为注释，空行忽略），
 * 启动时 {@link PostConstruct} 一次性建树进内存，之后只读、线程安全。</p>
 *
 * <p>匹配规则：精确子串匹配，最长匹配优先；命中片段每个字符替换为 {@code *}，字符串长度不变。</p>
 */
@Slf4j
@Component
public class SensitiveWordFilter {

    private static final String WORD_FILE = "sensitive-words.txt";
    private static final char MASK = '*';

    /** 字典树节点：children 为“当前字 → 下一节点”，end 标记某个敏感词的结尾 */
    private static class Node {
        private final Map<Character, Node> children = new HashMap<>();
        private boolean end;
    }

    /** 根节点：全词表共用一棵树，建树完成后不再修改 */
    private final Node root = new Node();

    /**
     * 启动时加载词表建树（fail-fast：词表读取失败直接让应用启动失败，不带着空词表运行）
     */
    @PostConstruct
    public void init() {
        int count = 0;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new ClassPathResource(WORD_FILE).getInputStream(), StandardCharsets.UTF_8))) {
            //打开输入流
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                if (addWord(line)) {
                    count++;
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("敏感词词表加载失败: " + WORD_FILE, e);
        }
        log.info("敏感词词表加载完成，词数={}", count);
    }

    /**
     * 把单个词插入字典树（公共前缀共用路径），已有的词不重复计数
     * 为运用map来创建字典树的过程
     * @return true 表示新增了一个词；false 表示词已存在
     */
    private boolean addWord(String word) {
        Node cur = root;
        for (int i = 0; i < word.length(); i++) {
            char c = word.charAt(i);
            cur = cur.children.computeIfAbsent(c, k -> new Node());
        }
        if (cur.end) {
            return false;
        }
        cur.end = true;
        return true;
    }

    /**
     * 过滤敏感词：命中片段每个字符替换为 {@code *}（长度不变），最长匹配优先
     *
     * @param text 原始文本，可为 null
     * @return 过滤后的文本；null 原样返回
     */
    public String filter(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        char[] chars = text.toCharArray();
        int i = 0;
        while (i < chars.length) {
            Node cur = root;
            int j = i;
            int matchEnd = -1;
            // 从 i 开始沿树往下走；遇到 end 先记下位置，继续尝试更长的词（最长匹配）
            while (j < chars.length) {
                Node next = cur.children.get(chars[j]);
                if (next == null) {
                    break;
                }
                cur = next;
                if (cur.end) {
                    matchEnd = j;
                }
                j++;
            }
            if (matchEnd >= 0) {
                for (int k = i; k <= matchEnd; k++) {
                    chars[k] = MASK;
                }
                i = matchEnd + 1;   // 跳过已替换的片段，避免重复扫描
            } else {
                i++;                // 以 i 起头匹配不到任何词，换下一个字
            }
        }
        return new String(chars);
    }
}
