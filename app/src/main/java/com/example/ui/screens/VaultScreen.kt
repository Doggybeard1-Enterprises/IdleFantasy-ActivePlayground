package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.InventoryItemEntity
import com.example.ui.IdleFantasyUiState
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.EmeraldRune
import com.example.ui.theme.MistGrey
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.ParchmentWhite
import com.example.ui.theme.SlateBorder

@Composable
fun VaultScreen(
    uiState: IdleFantasyUiState,
    onEatFood: (InventoryItemEntity) -> Unit,
    onSellItem: (InventoryItemEntity, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = uiState.profile
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Guild Vault", style = MaterialTheme.typography.headlineMedium, color = ParchmentWhite)
                            Text(
                                text = "Assist Hits: ${profile.totalAssistHits} • Completed: ${profile.totalSessionsCompleted}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MistGrey
                            )
                        }
                        Surface(
                            color = BurnishedGold.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("${profile.gold}g", style = MaterialTheme.typography.titleMedium, color = BurnishedGold)
                            }
                        }
                    }
                }
            }

            if (uiState.inventory.isEmpty()) {
                item {
                    Surface(
                        color = ObsidianSurface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, SlateBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Inventory2, contentDescription = null, tint = MistGrey, modifier = Modifier.size(32.dp))
                            Text("Vault is empty", style = MaterialTheme.typography.titleMedium, color = ParchmentWhite)
                            Text("Complete & collect sessions in Arena to fill your vault.", style = MaterialTheme.typography.bodySmall, color = MistGrey)
                        }
                    }
                }
            } else {
                items(uiState.inventory, key = { it.itemId }) { item ->
                    VaultItemCard(
                        item = item,
                        onEat = { onEatFood(item) },
                        onSellOne = { onSellItem(item, 1) },
                        onSellAll = { onSellItem(item, item.quantity) }
                    )
                }
            }
        }
    }
}

@Composable
private fun VaultItemCard(
    item: InventoryItemEntity,
    onEat: () -> Unit,
    onSellOne: () -> Unit,
    onSellAll: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(1.dp, SlateBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${item.quantity}x ${item.name}",
                    style = MaterialTheme.typography.titleMedium,
                    color = ParchmentWhite
                )
                Text(
                    text = "${item.category} • ${item.sellValueGold}g each" +
                        if (item.healAmount > 0) " • Heals +${item.healAmount} HP" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MistGrey
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (item.healAmount > 0) {
                    Button(
                        onClick = onEat,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldRune, contentColor = ObsidianBg),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("eat_${item.itemId}")
                    ) {
                        Icon(Icons.Default.LocalHospital, contentDescription = "Eat food", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Eat")
                    }
                }
                OutlinedButton(
                    onClick = onSellOne,
                    border = BorderStroke(1.dp, SlateBorder),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("sell1_${item.itemId}")
                ) {
                    Text("Sell 1", color = ParchmentWhite)
                }
                Button(
                    onClick = onSellAll,
                    colors = ButtonDefaults.buttonColors(containerColor = ObsidianSurfaceVariant, contentColor = BurnishedGold),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("sell_all_${item.itemId}")
                ) {
                    Text("All")
                }
            }
        }
    }
}
