package com.emptysol.kira.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.emptysol.kira.R
import com.emptysol.kira.data.VaultKind
import com.emptysol.kira.data.nfc.NfcCardRef
import com.emptysol.kira.data.nfc.ScannedNfcTag
import com.emptysol.kira.ui.components.GlassSurface
import com.emptysol.kira.ui.components.SectionHeader
import com.emptysol.kira.ui.theme.KiraCyan
import com.emptysol.kira.ui.theme.KiraEmerald
import com.emptysol.kira.ui.theme.KiraIndigo
import com.emptysol.kira.ui.theme.ObsidianBg
import com.emptysol.kira.ui.theme.ObsidianSurface
import com.emptysol.kira.ui.theme.ObsidianSurfaceHigh

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NfcScreen(
    hasNfc: Boolean,
    nfcEnabled: Boolean,
    lastTag: ScannedNfcTag?,
    allCards: List<NfcCardRef>,
    categories: List<String>,
    onSaveCapture: (VaultKind, String, String, String, String, Int?) -> Unit,
    onAskAi: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var mode by rememberSaveable { mutableIntStateOf(0) } // 0 = Reader, 1 = 90+ Card Atlas
    var query by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    var activeCard by remember { mutableStateOf<NfcCardRef?>(null) }

    val filteredCards = remember(allCards, query, selectedCategory) {
        val q = query.trim().lowercase()
        allCards.filter { card ->
            val catOk = selectedCategory == "All" || card.category.equals(selectedCategory, ignoreCase = true)
            if (!catOk) return@filter false
            if (q.isEmpty()) return@filter true
            listOf(card.name, card.category, card.standard, card.security, card.notes, card.atqa, card.sak, card.aid)
                .any { it.lowercase().contains(q) }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "NFC & Card Atlas",
                subtitle = "Live ISO 14443/NDEF reader & ${allCards.size} reference profiles"
            )
        }

        item {
            Surface(
                color = ObsidianSurfaceHigh,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val isReader = mode == 0
                    Surface(
                        onClick = { mode = 0 },
                        color = if (isReader) KiraEmerald else ObsidianSurfaceHigh,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("nfc_tab_reader")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Nfc,
                                contentDescription = "Live Reader",
                                tint = if (isReader) ObsidianBg else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Live Reader",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isReader) ObsidianBg else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    val isAtlas = mode == 1
                    Surface(
                        onClick = { mode = 1 },
                        color = if (isAtlas) KiraCyan else ObsidianSurfaceHigh,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("nfc_tab_atlas")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.CreditCard,
                                contentDescription = "Card Atlas",
                                tint = if (isAtlas) ObsidianBg else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Card Atlas",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isAtlas) ObsidianBg else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (mode == 0) {
            item {
                GlassSurface(color = ObsidianSurfaceHigh, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_kira_empty_radar_1798024846397),
                            contentDescription = "NFC radar illustration",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(20.dp))
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = when {
                                !hasNfc -> "NFC hardware not present"
                                !nfcEnabled -> "Turn on NFC in device settings"
                                else -> "Hold an NFC tag near your device"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Kira reads 13.56 MHz ISO 14443-A/B, NTAG, MIFARE, FeliCa, and NDEF records directly when tapped.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (lastTag != null) {
                item {
                    GlassSurface(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Latest Captured Tag",
                                style = MaterialTheme.typography.titleLarge,
                                color = KiraEmerald
                            )
                            SpecRow("UID", lastTag.uidHex)
                            SpecRow("Technologies", lastTag.techList.joinToString(", "))
                            if (lastTag.atqaHex.isNotBlank()) SpecRow("ATQA", lastTag.atqaHex)
                            if (lastTag.sakHex.isNotBlank()) SpecRow("SAK", lastTag.sakHex)
                            lastTag.maxBytes?.let { SpecRow("Capacity", "$it bytes") }
                            lastTag.isWritable?.let { SpecRow("Writable", if (it) "Yes" else "Read-only") }
                            Spacer(Modifier.height(4.dp))
                            Text("NDEF Payload", style = MaterialTheme.typography.labelLarge, color = KiraCyan)
                            Text(
                                text = lastTag.ndefSummary,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        onSaveCapture(
                                            VaultKind.NFC,
                                            "NFC Tag ${lastTag.uidHex.take(11)}",
                                            lastTag.techList.joinToString(", "),
                                            lastTag.uidHex,
                                            "ATQA: ${lastTag.atqaHex}, SAK: ${lastTag.sakHex}\n${lastTag.ndefSummary}",
                                            null
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = KiraEmerald,
                                        contentColor = ObsidianBg
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("save_nfc_tag_button")
                                ) {
                                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Save")
                                }

                                Button(
                                    onClick = {
                                        onAskAi(
                                            "Identify this NFC tag: UID=${lastTag.uidHex}, ATQA=${lastTag.atqaHex}, " +
                                                "SAK=${lastTag.sakHex}, Tech=${lastTag.techList.joinToString(", ")}, NDEF=${lastTag.ndefSummary}"
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = KiraIndigo,
                                        contentColor = ObsidianBg
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("ask_ai_nfc_button")
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Ask AI")
                                }
                            }
                        }
                    }
                }
            }
        } else {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search name, ATQA, SAK, AID, standard...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = KiraCyan,
                        unfocusedBorderColor = ObsidianSurfaceHigh,
                        focusedContainerColor = ObsidianSurface,
                        unfocusedContainerColor = ObsidianSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("card_atlas_search_input")
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        val selected = selectedCategory == cat
                        FilterChip(
                            selected = selected,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.replaceFirstChar { it.uppercase() }) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = KiraCyan.copy(alpha = 0.2f),
                                selectedLabelColor = KiraCyan
                            )
                        )
                    }
                }
            }

            items(filteredCards, key = { it.id }) { card ->
                GlassSurface(
                    onClick = { activeCard = card },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(KiraCyan.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.CreditCard,
                                contentDescription = null,
                                tint = KiraCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = card.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = listOf(card.standard, card.freq).filter { it.isNotBlank() }.joinToString(" · "),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val techId = listOfNotNull(
                                card.atqa.takeIf { it.isNotBlank() }?.let { "ATQA $it" },
                                card.sak.takeIf { it.isNotBlank() }?.let { "SAK $it" },
                                card.aid.takeIf { it.isNotBlank() }?.let { "AID ${it.take(16)}" }
                            ).joinToString("  ")
                            if (techId.isNotBlank()) {
                                Text(
                                    text = techId,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KiraEmerald
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    activeCard?.let { card ->
        ModalBottomSheet(
            onDismissRequest = { activeCard = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = ObsidianSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = card.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = card.category.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = KiraCyan
                )
                Spacer(Modifier.height(4.dp))
                card.technicalSpecs.forEach { (k, v) ->
                    SpecRow(k, v)
                }
                if (card.notes.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = card.notes,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            onSaveCapture(
                                VaultKind.NFC,
                                card.name,
                                "${card.standard} · ${card.freq}",
                                listOf(card.atqa, card.sak, card.aid).filter { it.isNotBlank() }.joinToString(" / "),
                                card.notes,
                                null
                            )
                            activeCard = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = KiraEmerald, contentColor = ObsidianBg),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Save Ref")
                    }
                    Button(
                        onClick = {
                            val prompt = "Explain ${card.name} (${card.standard}, security: ${card.security}, ATQA=${card.atqa}, SAK=${card.sak}, AID=${card.aid}) and legitimate compatibility notes."
                            activeCard = null
                            onAskAi(prompt)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = KiraIndigo, contentColor = ObsidianBg),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Ask Kira AI")
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}
