package com.example.guandanassistant.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface CardDao {
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCard(card: CardEntity): Long
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCards(cards: List<CardEntity>): List<Long>
    
    @Update
    suspend fun updateCard(card: CardEntity)
    
    @Delete
    suspend fun deleteCard(card: CardEntity)
    
    @Query("DELETE FROM played_cards")
    suspend fun deleteAllCards()
    
    @Query("SELECT * FROM played_cards ORDER BY timestamp DESC")
    fun getAllCards(): Flow<List<CardEntity>>
    
    @Query("SELECT * FROM played_cards ORDER BY timestamp DESC")
    suspend fun getAllPlayedCards(): List<CardEntity>
    
    @Query("SELECT * FROM played_cards ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentCards(limit: Int = 50): List<CardEntity>
    
    @Query("SELECT * FROM played_cards WHERE playerId = :playerId ORDER BY timestamp DESC")
    fun getCardsByPlayer(playerId: Int): Flow<List<CardEntity>>
    
    @Query("SELECT * FROM played_cards WHERE rank = :rank ORDER BY timestamp DESC")
    fun getCardsByRank(rank: Int): Flow<List<CardEntity>>
    
    @Query("SELECT * FROM played_cards WHERE suit = :suit ORDER BY timestamp DESC")
    fun getCardsBySuit(suit: Int): Flow<List<CardEntity>>
    
    @Query("SELECT COUNT(*) FROM played_cards WHERE rank = :rank AND playerId != 0")
    suspend fun countPlayedCardsByRank(rank: Int): Int
    
    @Query("SELECT * FROM played_cards WHERE cardType = :cardType ORDER BY timestamp DESC")
    fun getCardsByType(cardType: Int): Flow<List<CardEntity>>
    
    @Query("SELECT DISTINCT rank FROM played_cards ORDER BY rank")
    fun getAllPlayedRanks(): Flow<List<Int>>
    
    @Query("SELECT * FROM played_cards WHERE timestamp >= :startTime ORDER BY timestamp DESC")
    fun getCardsFromSession(startTime: Long): Flow<List<CardEntity>>
    
    @Query("SELECT COUNT(*) FROM played_cards")
    suspend fun getTotalCardCount(): Int
    
    @Query("SELECT * FROM played_cards GROUP BY rank HAVING COUNT(*) = 4")
    suspend fun getAllFourOfAKind(): List<CardEntity>
}