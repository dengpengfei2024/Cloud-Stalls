package com.cloudstalls.ops.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.cloudstalls.ops.entity.OpsKnowledge;
import com.cloudstalls.ops.mapper.OpsKnowledgeMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 运维知识库检索（RAG 的检索层）。
 * <p>当前用「问题二元组 + 标题/标签加权」的关键词检索，保证零外部依赖可演示；
 * 后续接 Spring AI 时，把 query() 换成 Embedding 相似度检索 + ChatClient 生成答案，
 * 返回结构保持 {title, snippet, score, source} 不变即可。</p>
 */
@Service
@RequiredArgsConstructor
public class KnowledgeService {

    private final OpsKnowledgeMapper knowledgeMapper;

    public List<OpsKnowledge> list() {
        return knowledgeMapper.selectList(Wrappers.<OpsKnowledge>lambdaQuery()
                .orderByAsc(OpsKnowledge::getId));
    }

    public List<Map<String, Object>> query(String question) {
        if (question == null || question.isBlank()) {
            return List.of();
        }
        List<OpsKnowledge> docs = knowledgeMapper.selectList(null);
        Set<String> tokens = tokens(question);
        List<Map<String, Object>> scored = new ArrayList<>();
        for (OpsKnowledge doc : docs) {
            double score = score(doc, tokens);
            if (score <= 0) {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", doc.getId());
            item.put("title", doc.getTitle());
            item.put("snippet", snippet(doc.getContent()));
            item.put("score", Math.round(score * 100) / 100.0);
            item.put("source", "t_ops_knowledge#" + doc.getId());
            scored.add(item);
        }
        scored.sort(Comparator.comparingDouble((Map<String, Object> item) ->
                ((Number) item.get("score")).doubleValue()).reversed());
        return scored.stream().limit(3).toList();
    }

    private double score(OpsKnowledge doc, Set<String> tokens) {
        String title = doc.getTitle() == null ? "" : doc.getTitle();
        String content = doc.getContent() == null ? "" : doc.getContent();
        String tags = doc.getTags() == null ? "" : doc.getTags();
        double score = 0;
        for (String token : tokens) {
            if (title.contains(token)) {
                score += 3;
            }
            if (tags.contains(token)) {
                score += 2;
            }
            if (content.contains(token)) {
                score += 1;
            }
        }
        return score;
    }

    private Set<String> tokens(String question) {
        Set<String> tokens = new LinkedHashSet<>();
        for (String part : question.split("[\\s,，。？?！!、；;：:]+")) {
            if (part.length() < 2) {
                continue;
            }
            for (int i = 0; i + 2 <= part.length(); i++) {
                tokens.add(part.substring(i, i + 2));
            }
        }
        return tokens;
    }

    private String snippet(String content) {
        if (content == null) {
            return "";
        }
        return content.length() <= 160 ? content : content.substring(0, 160) + "...";
    }
}