package com.example.guandanassistant.logic

/**
 * 牌型枚举
 */
enum class CardType {
    UNKNOWN,        // 未知/无效
    SINGLE,         // 单张
    PAIR,           // 对子
    TRIPLE,         // 三张
    BOMB,           // 炸弹（四张）
    KING_BOMB,      // 王炸（双王）
    TRIPLE_WITH_ONE,    // 三带一
    TRIPLE_WITH_PAIR,   // 三带二
    TWO_TRIPLES,        // 木板（两连三）
    STEEL_PLATE,        // 钢板（三连三）
    STRAIGHT,           // 顺子（5+ 连续单张）
    CONSECUTIVE_PAIRS,  // 连对（3+ 连续对子）
    FOUR_WITH_TWO,      // 四带二
    FOUR_WITH_TWO_PAIRS // 四带两对
}

/**
 * 牌型结果
 */
data class CardTypeResult(
    val type: CardType,
    val mainRank: Int,        // 主点数（用于比较大小）
    val extraRanks: List<Int> = emptyList(),  // 附加牌点数
    val cards: List<Card>     // 组成该牌型的牌
) {
    fun canBeat(other: CardTypeResult): Boolean {
        if (other.type == CardType.UNKNOWN) return true
        if (this.type == CardType.UNKNOWN) return false
        
        // 王炸最大
        if (this.type == CardType.KING_BOMB) return true
        if (other.type == CardType.KING_BOMB) return false
        
        // 炸弹可以打非炸弹
        if (this.type == CardType.BOMB || this.type == CardType.FOUR_WITH_TWO || 
            this.type == CardType.FOUR_WITH_TWO_PAIRS) {
            if (other.type != CardType.BOMB && other.type != CardType.KING_BOMB &&
                other.type != CardType.FOUR_WITH_TWO && other.type != CardType.FOUR_WITH_TWO_PAIRS) {
                return true
            }
            // 都是炸弹，比较点数
            if (this.type == CardType.BOMB && other.type == CardType.BOMB) {
                return this.mainRank > other.mainRank
            }
        }
        
        // 同类型比较
        if (this.type == other.type) {
            return this.mainRank > other.mainRank
        }
        
        return false
    }
}