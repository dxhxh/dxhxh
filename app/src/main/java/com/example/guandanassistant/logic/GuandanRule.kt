package com.example.guandanassistant.logic

/**
 * 掼蛋游戏规则引擎
 * 实现完整的掼蛋牌型验证、比较和规则逻辑
 */
object GuandanRule {
    
    // 级牌（逢人配），默认为 2
    var levelCard: Int = Card.RANK_2
    
    // 红心级牌是否为逢人配
    var redHeartLevelIsWildcard: Boolean = true
    
    /**
     * 判断一组牌是否为合法的出牌
     */
    fun isLegalPlay(cards: List<Card>): Boolean {
        if (cards.isEmpty()) return false
        
        val result = CardTypeRecognizer.recognize(cards)
        return result.type != CardType.UNKNOWN
    }
    
    /**
     * 判断新出的牌是否能管住上家的牌
     */
    fun canBeat(newPlay: List<Card>, lastPlay: List<Card>): Boolean {
        if (newPlay.isEmpty() || lastPlay.isEmpty()) return false
        
        val newResult = CardTypeRecognizer.recognize(newPlay)
        val lastResult = CardTypeRecognizer.recognize(lastPlay)
        
        if (newResult.type == CardType.UNKNOWN) return false
        if (lastResult.type == CardType.UNKNOWN) return true
        
        return newResult.canBeat(lastResult)
    }
    
    /**
     * 获取牌的大小比较值（用于同类型牌比较）
     */
    fun getPlayValue(cards: List<Card>): Int {
        if (cards.isEmpty()) return -1
        
        val result = CardTypeRecognizer.recognize(cards)
        return when (result.type) {
            CardType.KING_BOMB -> 9999
            CardType.BOMB, CardType.FOUR_WITH_TWO, CardType.FOUR_WITH_TWO_PAIRS -> {
                1000 + result.mainRank
            }
            else -> result.mainRank
        }
    }
    
    /**
     * 判断某张牌是否为逢人配（可当作任意牌使用）
     */
    fun isWildcard(card: Card): Boolean {
        // 级牌为逢人配
        if (card.rank == levelCard) {
            // 红心级牌才是逢人配
            if (redHeartLevelIsWildcard) {
                return card.suit == Card.SUIT_HEART
            }
            return true
        }
        return false
    }
    
    /**
     * 获取牌的实际点数（考虑逢人配）
     * @param card 原始牌
     * @param asRank 当作的点数（如果是逢人配）
     */
    fun getActualRank(card: Card, asRank: Int? = null): Int {
        return if (isWildcard(card) && asRank != null) {
            asRank
        } else {
            card.rank
        }
    }
    
    /**
     * 生成所有可能的牌型组合（考虑逢人配）
     */
    fun findAllPossibleCombinations(hand: List<Card>): List<List<Card>> {
        val results = mutableListOf<List<Card>>()
        val wildcards = hand.filter { isWildcard(it) }
        val normalCards = hand.filter { !isWildcard(it) }
        
        // 简单实现：返回手牌本身
        results.add(hand)
        
        // 如果有逢人配，可以生成更多组合
        if (wildcards.isNotEmpty()) {
            // 这里可以根据需要生成更多组合
            // 例如：将逢人配与单张组成对子等
        }
        
        return results
    }
    
    /**
     * 判断是否为进贡局面
     * @param lastRoundWinner 上轮赢家
     * @param lastRoundLoser 上轮输家
     */
    fun shouldTribute(lastRoundWinner: Int, lastRoundLoser: Int): Boolean {
        // 简化实现：双下情况下需要进贡
        return lastRoundLoser != -1
    }
    
    /**
     * 获取应该进贡的牌
     */
    fun getTributeCard(hand: List<Card>): Card {
        // 返回手中最大的单张
        return hand.maxByOrNull { it.rank } ?: hand.first()
    }
    
    /**
     * 获取还贡的牌
     */
    fun getReturnCard(hand: List<Card>): Card {
        // 返回手中最小的牌（不能是级牌）
        return hand.minByOrNull { 
            if (it.rank == levelCard) Int.MAX_VALUE else it.rank 
        } ?: hand.first()
    }
    
    /**
     * 判断是否满足升级条件
     * @param currentLevel 当前级数
     * @param winnerPosition 赢家位置（1=上游，2=二游）
     * @param isPartnerWinner 赢家是否是队友
     */
    fun calculateNextLevel(
        currentLevel: Int, 
        winnerPosition: Int, 
        isPartnerWinner: Boolean
    ): Int {
        return when {
            // 双下：升 3 级
            winnerPosition == 1 && isPartnerWinner -> currentLevel + 3
            // 头游：升 2 级
            winnerPosition == 1 -> currentLevel + 2
            // 二游：升 1 级
            winnerPosition == 2 -> currentLevel + 1
            else -> currentLevel
        }
    }
    
    /**
     * 判断牌型是否连续（用于顺子、连对等）
     */
    fun isConsecutive(ranks: List<Int>): Boolean {
        if (ranks.size < 2) return false
        val sorted = ranks.sorted()
        for (i in 0 until sorted.size - 1) {
            if (sorted[i + 1] - sorted[i] != 1) {
                // 特殊处理 A-2 的情况
                if (sorted[i] == Card.RANK_A && sorted[i + 1] == 2) {
                    continue
                }
                return false
            }
        }
        return true
    }
    
    /**
     * 获取掼蛋中的所有花色
     */
    fun getAllSuits(): List<Int> {
        return listOf(
            Card.SUIT_DIAMOND,
            Card.SUIT_CLUB,
            Card.SUIT_HEART,
            Card.SUIT_SPADE,
            Card.SUIT_JOKER
        )
    }
    
    /**
     * 获取掼蛋中的所有点数（不含王）
     */
    fun getAllRanks(): List<Int> {
        return (2..Card.RANK_A).toList()
    }
    
    /**
     * 初始化一副完整的扑克牌（不含王）
     */
    fun createFullDeck(): List<Card> {
        val deck = mutableListOf<Card>()
        for (suit in getAllSuits().filter { it != Card.SUIT_JOKER }) {
            for (rank in getAllRanks()) {
                deck.add(Card(rank, suit))
            }
        }
        // 添加大小王
        deck.add(Card(Card.RANK_SMALL_JOKER, Card.SUIT_JOKER))
        deck.add(Card(Card.RANK_BIG_JOKER, Card.SUIT_JOKER))
        return deck
    }
    
    /**
     * 洗牌
     */
    fun shuffleDeck(deck: List<Card>): List<Card> {
        return deck.shuffled()
    }
    
    /**
     * 发牌（四人局）
     */
    fun dealCards(deck: List<Card>): List<List<Card>> {
        val hands = List(4) { mutableListOf<Card>() }
        deck.forEachIndexed { index, card ->
            hands[index % 4].add(card)
        }
        return hands.map { it.toList() }
    }
}