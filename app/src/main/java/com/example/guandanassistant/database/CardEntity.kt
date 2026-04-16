package com.example.guandanassistant.database

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 掼蛋牌面实体类
 * 用于记录已打出的牌
 */
@Entity(tableName = "played_cards")
data class CardEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    
    // 花色：0=黑桃，1=红心，2=梅花，3=方块，4=王
    val suit: Int,
    
    // 点数：1=A, 2=2, 11=J, 12=Q, 13=K, 14=小王，15=大王
    val rank: Int,
    
    // 出牌玩家：0=自己，1=对家，2=上家，3=下家
    val playerId: Int,
    
    // 出牌时间戳
    val timestamp: Long = System.currentTimeMillis(),
    
    // 牌型：0=单张，1=对子，2=三张，3=炸弹，4=同花顺，5=顺子，6=连对，7=钢板，8=四带二
    val cardType: Int = 0,
    
    // 是否为主牌
    val isTrump: Boolean = false,
    
    // 当前级牌（逢人配）
    val levelCard: Int = 2
)

// 花色常量
object Suit {
    const val SPADE = 0      // 黑桃 ♠
    const val HEART = 1      // 红心 ♥
    const val CLUB = 2       // 梅花 ♣
    const val DIAMOND = 3    // 方块 ♦
    const val JOKER = 4      // 王
}

// 牌型常量
object CardType {
    const val SINGLE = 0         // 单张
    const val PAIR = 1           // 对子
    const val TRIPLE = 2         // 三张
    const val BOMB = 3           // 炸弹
    const val STRAIGHT_FLUSH = 4 // 同花顺
    const val STRAIGHT = 5       // 顺子
    const val CONSECUTIVE_PAIRS = 6 // 连对
    const val STEEL_PLATE = 7    // 钢板（两连三）
    const val FOUR_WITH_TWO = 8  // 四带二
}

/**
 * 将 CardEntity 转换为 Card
 */
fun CardEntity.toCard(): com.example.guandanassistant.logic.Card {
    return com.example.guandanassistant.logic.Card(rank, suit)
}