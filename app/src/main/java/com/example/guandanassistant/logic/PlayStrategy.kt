package com.example.guandanassistant.logic

/**
 * 出牌策略计算器 - 根据掼蛋规则计算最佳出牌
 */
object PlayStrategy {
    
    /**
     * 计算当前手牌的最佳出牌建议
     * @param handCards 当前手牌
     * @param lastPlayed 上家出的牌
     * @param playedHistory 已出牌历史记录
     * @param isMyTurn 是否轮到我出牌
     * @return 建议出的牌
     */
    fun calculateBestPlay(
        handCards: List<Card>,
        lastPlayed: CardTypeResult?,
        playedHistory: List<CardEntity>,
        isMyTurn: Boolean = true
    ): List<Card> {
        if (handCards.isEmpty()) {
            return emptyList()
        }
        
        // 如果是自由出牌（没有上家的牌需要管）
        if (lastPlayed == null || lastPlayed.type == CardType.UNKNOWN) {
            return playFirst(handCards)
        }
        
        // 需要管上家的牌
        return beatLastPlay(handCards, lastPlayed, playedHistory)
    }
    
    /**
     * 自由出牌时的策略
     */
    private fun playFirst(handCards: List<Card>): List<Card> {
        val sorted = handCards.sortedBy { it.rank }
        val rankCount = sorted.groupingBy { it.rank }.eachCount()
        
        // 优先出单张最小的
        val singleMinRank = rankCount.entries.find { it.value == 1 }?.key
        if (singleMinRank != null) {
            return listOf(sorted.first { it.rank == singleMinRank })
        }
        
        // 其次出对子最小的
        val pairMinRank = rankCount.entries.find { it.value == 2 }?.key
        if (pairMinRank != null) {
            return sorted.filter { it.rank == pairMinRank }
        }
        
        // 再出三张最小的
        val tripleMinRank = rankCount.entries.find { it.value == 3 }?.key
        if (tripleMinRank != null) {
            return sorted.filter { it.rank == tripleMinRank }
        }
        
        // 最后出最小的牌
        return listOf(sorted.first())
    }
    
    /**
     * 管上家的牌的策略
     */
    private fun beatLastPlay(
        handCards: List<Card>,
        lastPlay: CardTypeResult,
        playedHistory: List<CardEntity>
    ): List<Card> {
        val sorted = handCards.sortedBy { it.rank }
        
        when (lastPlay.type) {
            CardType.SINGLE -> {
                // 管单张：找比它大的最小单张
                return findMinSingleBigger(sorted, lastPlay.mainRank)
            }
            CardType.PAIR -> {
                // 管对子：找比它大的最小对子
                return findMinPairBigger(sorted, lastPlay.mainRank)
            }
            CardType.TRIPLE -> {
                // 管三张：找比它大的最小三张
                return findMinTripleBigger(sorted, lastPlay.mainRank)
            }
            CardType.BOMB, CardType.KING_BOMB -> {
                // 炸弹：可管可不管，根据策略决定
                // 这里简单实现：有更大的炸弹才管
                return findMinBombBigger(sorted, lastPlay.mainRank)
            }
            CardType.TRIPLE_WITH_ONE -> {
                // 管三带一
                return findMinTripleWithOneBigger(sorted, lastPlay.mainRank)
            }
            CardType.TRIPLE_WITH_PAIR -> {
                // 管三带二
                return findMinTripleWithPairBigger(sorted, lastPlay.mainRank)
            }
            CardType.STRAIGHT -> {
                // 管顺子
                return findMinStraightBigger(sorted, lastPlay.mainRank)
            }
            CardType.CONSECUTIVE_PAIRS -> {
                // 管连对
                return findMinConsecutivePairsBigger(sorted, lastPlay.mainRank)
            }
            else -> {
                // 其他复杂牌型，暂时过
                return emptyList()
            }
        }
    }
    
    private fun findMinSingleBigger(sorted: List<Card>, targetRank: Int): List<Card> {
        val candidate = sorted.find { it.rank > targetRank && !it.isJoker() }
        return if (candidate != null) listOf(candidate) else emptyList()
    }
    
    private fun findMinPairBigger(sorted: List<Card>, targetRank: Int): List<Card> {
        val rankCount = sorted.groupingBy { it.rank }.eachCount()
        val pairRank = rankCount.entries
            .filter { it.value >= 2 && it.key > targetRank }
            .minByOrNull { it.key }?.key
        
        return if (pairRank != null) {
            sorted.filter { it.rank == pairRank }.take(2)
        } else {
            emptyList()
        }
    }
    
    private fun findMinTripleBigger(sorted: List<Card>, targetRank: Int): List<Card> {
        val rankCount = sorted.groupingBy { it.rank }.eachCount()
        val tripleRank = rankCount.entries
            .filter { it.value >= 3 && it.key > targetRank }
            .minByOrNull { it.key }?.key
        
        return if (tripleRank != null) {
            sorted.filter { it.rank == tripleRank }.take(3)
        } else {
            emptyList()
        }
    }
    
    private fun findMinBombBigger(sorted: List<Card>, targetRank: Int): List<Card> {
        val rankCount = sorted.groupingBy { it.rank }.eachCount()
        
        // 先找普通炸弹
        val bombRank = rankCount.entries
            .filter { it.value == 4 && it.key > targetRank }
            .minByOrNull { it.key }?.key
        
        if (bombRank != null) {
            return sorted.filter { it.rank == bombRank }
        }
        
        // 如果上家是王炸，无法管
        if (targetRank >= 999) {
            return emptyList()
        }
        
        // 否则可以用王炸
        val hasSmallJoker = sorted.any { it.rank == Card.RANK_SMALL_JOKER }
        val hasBigJoker = sorted.any { it.rank == Card.RANK_BIG_JOKER }
        if (hasSmallJoker && hasBigJoker) {
            return sorted.filter { it.isJoker() }
        }
        
        return emptyList()
    }
    
    private fun findMinTripleWithOneBigger(sorted: List<Card>, targetRank: Int): List<Card> {
        val rankCount = sorted.groupingBy { it.rank }.eachCount()
        val tripleRank = rankCount.entries
            .filter { it.value >= 3 && it.key > targetRank }
            .minByOrNull { it.key }?.key
        
        if (tripleRank != null) {
            val triple = sorted.filter { it.rank == tripleRank }.take(3)
            val single = sorted.find { it.rank != tripleRank }
            return if (single != null) triple + single else emptyList()
        }
        return emptyList()
    }
    
    private fun findMinTripleWithPairBigger(sorted: List<Card>, targetRank: Int): List<Card> {
        val rankCount = sorted.groupingBy { it.rank }.eachCount()
        val tripleRank = rankCount.entries
            .filter { it.value >= 3 && it.key > targetRank }
            .minByOrNull { it.key }?.key
        
        if (tripleRank != null) {
            val triple = sorted.filter { it.rank == tripleRank }.take(3)
            val pairRank = rankCount.entries
                .filter { it.value >= 2 && it.key != tripleRank }
                .minByOrNull { it.key }?.key
            
            if (pairRank != null) {
                val pair = sorted.filter { it.rank == pairRank }.take(2)
                return triple + pair
            }
        }
        return emptyList()
    }
    
    private fun findMinStraightBigger(sorted: List<Card>, targetRank: Int): List<Card> {
        // 简化实现：找到比目标大的最小顺子
        val nonJokerCards = sorted.filter { !it.isJoker() }
        val distinctRanks = nonJokerCards.map { it.rank }.distinct().sorted()
        
        for (startRank in distinctRanks) {
            if (startRank <= targetRank) continue
            if (startRank > Card.RANK_A - 4) break // 顺子最大到 A
            
            val straightRanks = (startRank until startRank + 5).toList()
            if (straightRanks.all { it in distinctRanks }) {
                return straightRanks.mapNotNull { rank -> 
                    nonJokerCards.find { it.rank == rank } 
                }
            }
        }
        return emptyList()
    }
    
    private fun findMinConsecutivePairsBigger(sorted: List<Card>, targetRank: Int): List<Card> {
        val rankCount = sorted.groupingBy { it.rank }.eachCount()
        val pairRanks = rankCount.entries
            .filter { it.value >= 2 }
            .map { it.key }
            .sorted()
        
        // 找连续的三个对子
        for (i in pairRanks.indices) {
            if (pairRanks[i] <= targetRank) continue
            
            val consecutivePairs = mutableListOf<Int>()
            var currentRank = pairRanks[i]
            
            while (currentRank in pairRanks && consecutivePairs.size < 3) {
                consecutivePairs.add(currentRank)
                currentRank++
            }
            
            if (consecutivePairs.size >= 3) {
                return consecutivePairs.flatMap { rank ->
                    sorted.filter { it.rank == rank }.take(2)
                }
            }
        }
        return emptyList()
    }
    
    /**
     * 分析已出牌历史，计算剩余牌的概率
     */
    fun analyzeRemainingCards(playedHistory: List<CardEntity>): Map<Int, Int> {
        val remaining = mutableMapOf<Int, Int>()
        
        // 初始化每种点数有 4 张
        for (rank in 2..Card.RANK_A) {
            remaining[rank] = 4
        }
        remaining[Card.RANK_SMALL_JOKER] = 1
        remaining[Card.RANK_BIG_JOKER] = 1
        
        // 减去已出的牌
        playedHistory.forEach { card ->
            remaining[card.rank] = (remaining[card.rank] ?: 0) - 1
        }
        
        return remaining.filterValues { it > 0 }
    }
}