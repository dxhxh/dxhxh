package com.example.guandanassistant.repository

import com.example.guandanassistant.database.CardDao
import com.example.guandanassistant.database.CardEntity
import kotlinx.coroutines.flow.Flow

/**
 * 卡片数据仓库 - 封装数据库操作
 */
class CardRepository(private val cardDao: CardDao) {
    
    val allCards: Flow<List<CardEntity>> = cardDao.getAllCards()
    
    suspend fun insertCard(card: CardEntity): Long {
        return cardDao.insertCard(card)
    }
    
    suspend fun insertCards(cards: List<CardEntity>): List<Long> {
        return cardDao.insertCards(cards)
    }
    
    suspend fun updateCard(card: CardEntity) {
        cardDao.updateCard(card)
    }
    
    suspend fun deleteCard(card: CardEntity) {
        cardDao.deleteCard(card)
    }
    
    suspend fun deleteAllCards() {
        cardDao.deleteAllCards()
    }
    
    suspend fun getRecentCards(limit: Int = 50): List<CardEntity> {
        return cardDao.getRecentCards(limit)
    }
    
    fun getCardsByPlayer(playerId: Int): Flow<List<CardEntity>> {
        return cardDao.getCardsByPlayer(playerId)
    }
    
    fun getCardsByRank(rank: Int): Flow<List<CardEntity>> {
        return cardDao.getCardsByRank(rank)
    }
    
    fun getCardsBySuit(suit: Int): Flow<List<CardEntity>> {
        return cardDao.getCardsBySuit(suit)
    }
    
    suspend fun countPlayedCardsByRank(rank: Int): Int {
        return cardDao.countPlayedCardsByRank(rank)
    }
    
    suspend fun getTotalCardCount(): Int {
        return cardDao.getTotalCardCount()
    }
}