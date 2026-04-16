package com.example.guandanassistant.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.example.guandanassistant.database.AppDatabase
import com.example.guandanassistant.logic.Card
import kotlinx.coroutines.launch

/**
 * 出牌历史记录页面
 */
class HistoryActivity : ComponentActivity() {
    
    private var playedCards by mutableStateOf<List<Card>>(emptyList())
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        loadPlayedCards()
        
        setContent {
            MaterialTheme {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = { 
                                Text(
                                    "出牌记录",
                                    fontWeight = FontWeight.Bold
                                ) 
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = Color(0xFF1E1E1E),
                                titleContentColor = Color.White
                            ),
                            navigationIcon = {
                                IconButton(onClick = { finish() }) {
                                    Text("←", fontSize = 24.sp, color = Color.White)
                                }
                            }
                        )
                    }
                ) { paddingValues ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues)
                            .padding(16.dp)
                    ) {
                        if (playedCards.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "暂无出牌记录",
                                    color = Color.Gray,
                                    fontSize = 16.sp
                                )
                            }
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(playedCards.reversed()) { card ->
                                    CardItem(card = card)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    
    private fun loadPlayedCards() {
        lifecycleScope.launch {
            val db = AppDatabase.getDatabase(this@HistoryActivity)
            val entities = db.cardDao().getAllPlayedCards()
            playedCards = entities.map { it.toCard() }
        }
    }
}

@Composable
fun CardItem(card: Card) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF2C2C2C)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = card.toString(),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = getSuitName(card.suit),
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
            Text(
                text = "点数：${card.rank}",
                fontSize = 14.sp,
                color = Color(0xFF00E676)
            )
        }
    }
}

fun getSuitName(suit: Int): String {
    return when (suit) {
        0 -> "♠ 黑桃"
        1 -> "♥ 红心"
        2 -> "♣ 梅花"
        3 -> "♦ 方块"
        4 -> "🃏 王牌"
        else -> "未知"
    }
}