package com.voicenotes.app.domain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface TextProcessor {
    suspend fun extractKeyPoints(text: String, prompt: String): String
}

class LocalTextProcessor : TextProcessor {
    override suspend fun extractKeyPoints(text: String, prompt: String): String = withContext(Dispatchers.IO) {
        if (text.isBlank()) return@withContext ""

        val sentences = splitIntoSentences(text)
        val keySentences = extractKeySentences(sentences)
        val keywords = extractKeywords(text)

        buildString {
            appendLine("## 核心重点")
            keySentences.forEachIndexed { index, sentence ->
                appendLine("${index + 1}. $sentence")
            }
            if (keywords.isNotEmpty()) {
                appendLine("")
                appendLine("## 关键词")
                appendLine(keywords.joinToString(" · "))
            }
            appendLine("")
            appendLine("## 统计")
            appendLine("原文字数: ${text.length}")
            appendLine("句子数: ${sentences.size}")
            appendLine("提炼句子数: ${keySentences.size}")
        }
    }

    private fun splitIntoSentences(text: String): List<String> {
        return text.split(Regex("[。！？.!?]")).filter { it.trim().isNotEmpty() }.map { it.trim() }
    }

    private fun extractKeySentences(sentences: List<String>): List<String> {
        if (sentences.size <= 5) return sentences

        val scored = sentences.mapIndexed { index, sentence ->
            val positionScore = if (index < 3) 1.0 else if (index >= sentences.size - 2) 0.8 else 0.5
            val lengthScore = (sentence.length / 100.0).coerceAtMost(1.0)
            val keywordScore = calculateKeywordScore(sentence)
            Pair(sentence, positionScore + lengthScore + keywordScore)
        }.sortedByDescending { it.second }

        return scored.take(5).map { it.first }.sortedBy { sentences.indexOf(it) }
    }

    private fun calculateKeywordScore(sentence: String): Double {
        val keywords = listOf("重要", "关键", "核心", "总结", "建议", "结论", "问题", "解决", "方案", "计划", "目标", "结果", "发现", "分析", "建议")
        return keywords.count { sentence.contains(it) } * 0.3
    }

    private fun extractKeywords(text: String): List<String> {
        val stopWords = setOf("的", "了", "在", "是", "我", "有", "和", "就", "不", "人", "都", "一", "一个", "上", "也", "很", "到", "说", "要", "去", "你", "会", "着", "没有", "看", "好", "自己", "这", "那", "里", "就是", "什么", "可以", "这个", "那个", "然后", "因为", "所以", "但是", "不过", "如果", "虽然", "而且", "或者", "或者是", "还是", "都是", "还有", "那些", "这些", "那些", "这样的", "那些")
        val words = text.split(Regex("\\s+|[，、。！？,.!?；;：:\\(\\)\\[\\]\\{\\}]")).filter { it.length >= 2 && it !in stopWords }
        val freq = words.groupingBy { it }.eachCount()
        return freq.entries.sortedByDescending { it.value }.take(10).map { it.key }
    }
}