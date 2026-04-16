package com.example.guandanassistant.logic

/**
 * 扑克牌数据类
 * @param rank 点数：2-15 (2-10, 11=J, 12=Q, 13=K, 14=A, 15=小王，16=大王)
 * @param suit 花色：0=方片，1=梅花，2=红桃，3=黑桃，4=王
 */
data class Card(
    val rank: Int,
    val suit: Int
) {
    companion object {
        const val SUIT_DIAMOND = 0
        const val SUIT_CLUB = 1
        const val SUIT_HEART = 2
        const val SUIT_SPADE = 3
        const val SUIT_JOKER = 4
        
        const val RANK_2 = 2
        const val RANK_10 = 10
        const val RANK_J = 11
        const val RANK_Q = 12
        const val RANK_K = 13
        const val RANK_A = 14
        const val RANK_SMALL_JOKER = 15
        const val RANK_BIG_JOKER = 16
        
        // 掼蛋级牌（逢人配），默认为 2
        var levelCard = RANK_2
    }
    
    fun getDisplayName(): String {
        return when (rank) {
            in 2..10 -> rank.toString()
            RANK_J -> "J"
            RANK_Q -> "Q"
            RANK_K -> "K"
            RANK_A -> "A"
            RANK_SMALL_JOKER -> "小王"
            RANK_BIG_JOKER -> "大王"
            else -> "?"
        }
    }
    
    fun getSuitName(): String {
        return when (suit) {
            SUIT_DIAMOND -> "方片"
            SUIT_CLUB -> "梅花"
            SUIT_HEART -> "红桃"
            SUIT_SPADE -> "黑桃"
            SUIT_JOKER -> "王"
            else -> "?"
        }
    }
    
    fun isLevelCard(): Boolean {
        return rank == levelCard
    }
    
    fun isJoker(): Boolean {
        return suit == SUIT_JOKER
    }
    
    override fun toString(): String {
        return "${getDisplayName()}${getSuitName()}"
    }
}