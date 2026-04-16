package com.example.guandanassistant.logic

/**
 * 牌型识别器 - 识别手牌的组合类型
 */
object CardTypeRecognizer {
    
    /**
     * 识别一组牌的牌型
     */
    fun recognize(cards: List<Card>): CardTypeResult {
        if (cards.isEmpty()) {
            return CardTypeResult(CardType.UNKNOWN, -1, emptyList(), cards)
        }
        
        // 按点数排序
        val sorted = cards.sortedBy { it.rank }
        val rankCount = sorted.groupingBy { it.rank }.eachCount()
        val distinctRanks = rankCount.keys.sorted()
        
        return when {
            // 单张
            cards.size == 1 -> CardTypeResult(CardType.SINGLE, sorted[0].rank, emptyList(), sorted)
            
            // 对子
            cards.size == 2 && distinctRanks.size == 1 -> 
                CardTypeResult(CardType.PAIR, sorted[0].rank, emptyList(), sorted)
            
            // 三张
            cards.size == 3 && distinctRanks.size == 1 -> 
                CardTypeResult(CardType.TRIPLE, sorted[0].rank, emptyList(), sorted)
            
            // 炸弹
            cards.size == 4 && distinctRanks.size == 1 -> 
                CardTypeResult(CardType.BOMB, sorted[0].rank, emptyList(), sorted)
            
            // 王炸
            isKingBomb(sorted) -> CardTypeResult(CardType.KING_BOMB, 999, emptyList(), sorted)
            
            // 三带一
            cards.size == 4 && rankCount.containsValue(3) && rankCount.containsValue(1) -> {
                val tripleRank = rankCount.entries.find { it.value == 3 }!!.key
                val singleRank = rankCount.entries.find { it.value == 1 }!!.key
                CardTypeResult(CardType.TRIPLE_WITH_ONE, tripleRank, listOf(singleRank), sorted)
            }
            
            // 三带二（对子）
            cards.size == 5 && rankCount.containsValue(3) && rankCount.containsValue(2) -> {
                val tripleRank = rankCount.entries.find { it.value == 3 }!!.key
                val pairRank = rankCount.entries.find { it.value == 2 }!!.key
                CardTypeResult(CardType.TRIPLE_WITH_PAIR, tripleRank, listOf(pairRank), sorted)
            }
            
            // 木板（两连三）
            cards.size == 6 && rankCount.values.all { it == 3 } && isConsecutive(distinctRanks, 2) -> {
                CardTypeResult(CardType.TWO_TRIPLES, distinctRanks.last(), emptyList(), sorted)
            }
            
            // 钢板（三连三）
            cards.size == 9 && rankCount.values.all { it == 3 } && isConsecutive(distinctRanks, 3) -> {
                CardTypeResult(CardType.STEEL_PLATE, distinctRanks.last(), emptyList(), sorted)
            }
            
            // 顺子
            isStraight(sorted) -> {
                CardTypeResult(CardType.STRAIGHT, sorted.last().rank, emptyList(), sorted)
            }
            
            // 连对
            isConsecutivePairs(sorted) -> {
                CardTypeResult(CardType.CONSECUTIVE_PAIRS, distinctRanks.last(), emptyList(), sorted)
            }
            
            // 四带二
            cards.size == 6 && rankCount.containsValue(4) -> {
                val fourRank = rankCount.entries.find { it.value == 4 }!!.key
                val extraRanks = rankCount.entries.filter { it.value != 4 }.map { it.key }
                CardTypeResult(CardType.FOUR_WITH_TWO, fourRank, extraRanks, sorted)
            }
            
            // 四带两对
            cards.size == 8 && rankCount.containsValue(4) && rankCount.values.count { it == 2 } == 2 -> {
                val fourRank = rankCount.entries.find { it.value == 4 }!!.key
                val pairRanks = rankCount.entries.filter { it.value == 2 }.map { it.key }.sorted()
                CardTypeResult(CardType.FOUR_WITH_TWO_PAIRS, fourRank, pairRanks, sorted)
            }
            
            else -> CardTypeResult(CardType.UNKNOWN, -1, emptyList(), sorted)
        }
    }
    
    private fun isKingBomb(cards: List<Card>): Boolean {
        if (cards.size != 2) return false
        val hasSmallJoker = cards.any { it.rank == Card.RANK_SMALL_JOKER }
        val hasBigJoker = cards.any { it.rank == Card.RANK_BIG_JOKER }
        return hasSmallJoker && hasBigJoker
    }
    
    private fun isConsecutive(ranks: List<Int>, count: Int): Boolean {
        if (ranks.size != count) return false
        for (i in 0 until count - 1) {
            if (ranks[i + 1] - ranks[i] != 1) return false
        }
        return true
    }
    
    private fun isStraight(cards: List<Card>): Boolean {
        if (cards.size < 5) return false
        if (cards.any { it.isJoker() }) return false
        
        val ranks = cards.map { it.rank }.distinct().sorted()
        if (ranks.size != cards.size) return false
        
        // 检查是否连续（注意：A 可以作为 1 或 14）
        for (i in 0 until ranks.size - 1) {
            if (ranks[i + 1] - ranks[i] != 1) {
                // 特殊处理 A-2-3-4-5
                if (ranks.contains(Card.RANK_A) && ranks.contains(2)) {
                    val adjustedRanks = ranks.map { if (it == Card.RANK_A) 1 else it }.sorted()
                    for (j in 0 until adjustedRanks.size - 1) {
                        if (adjustedRanks[j + 1] - adjustedRanks[j] != 1) return false
                    }
                    return true
                }
                return false
            }
        }
        return true
    }
    
    private fun isConsecutivePairs(cards: List<Card>): Boolean {
        if (cards.size < 6 || cards.size % 2 != 0) return false
        
        val rankCount = cards.groupingBy { it.rank }.eachCount()
        if (!rankCount.values.all { it == 2 }) return false
        
        val distinctRanks = rankCount.keys.sorted()
        return isConsecutive(distinctRanks, distinctRanks.size)
    }
    
    /**
     * 找出所有可能的牌型组合
     */
    fun findAllPossibleTypes(cards: List<Card>): List<CardTypeResult> {
        val results = mutableListOf<CardTypeResult>()
        
        // 简单实现：只返回整体牌型
        val result = recognize(cards)
        if (result.type != CardType.UNKNOWN) {
            results.add(result)
        }
        
        return results
    }
}