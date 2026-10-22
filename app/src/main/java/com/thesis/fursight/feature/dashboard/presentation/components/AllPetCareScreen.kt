package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.thesis.fursight.BottomTab
import com.thesis.fursight.core.ui.components.AppBottomBar
import com.thesis.fursight.feature.dashboard.presentation.state.CarePriority
import com.thesis.fursight.feature.dashboard.presentation.state.PetCareCardState
import com.thesis.fursight.feature.dashboard.presentation.state.PetGalleryFilter
import com.thesis.fursight.feature.dashboard.presentation.state.filterPetGallery

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AllPetCareScreen(
    cards: List<PetCareCardState>,
    onBack: () -> Unit,
    onPetSelected: (PetCareCardState) -> Unit,
    onAddPet: () -> Unit,
    onTabSelected: (BottomTab) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var query by rememberSaveable { mutableStateOf("") }
    var priority by rememberSaveable { mutableStateOf<CarePriority?>(null) }
    var compactGrid by rememberSaveable { mutableStateOf(true) }
    var filterMenuOpen by remember { mutableStateOf(false) }
    val visible = remember(cards, query, priority) {
        filterPetGallery(cards, query, PetGalleryFilter.ALL, priority)
    }
    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = { Text("Your pets", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Home")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background)
            )
        },
        bottomBar = { AppBottomBar(selected = BottomTab.Home, onSelect = onTabSelected) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddPet,
                shape = CircleShape,
                containerColor = colors.primary,
                contentColor = colors.onPrimary
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add pet")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding)
                .background(Brush.verticalGradient(
                    listOf(colors.background, colors.surfaceContainerLowest, colors.background)
                ))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    placeholder = { Text("Search pets") },
                    shape = RoundedCornerShape(20.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.surfaceContainerLow,
                        unfocusedContainerColor = colors.surfaceContainerLow,
                        focusedBorderColor = colors.primary,
                        unfocusedBorderColor = colors.outlineVariant.copy(alpha = 0.5f)
                    )
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceContainerLow,
                    border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.55f))
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { compactGrid = false }, modifier = Modifier.size(42.dp)) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ViewList,
                                contentDescription = "List view",
                                tint = if (compactGrid) colors.onSurfaceVariant else colors.primary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (compactGrid) colors.primary else Color.Transparent
                        ) {
                            IconButton(onClick = { compactGrid = true }, modifier = Modifier.size(42.dp)) {
                                Icon(
                                    Icons.Rounded.GridView,
                                    contentDescription = "Compact grid view",
                                    tint = if (compactGrid) colors.onPrimary else colors.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                Box {
                    IconButton(onClick = { filterMenuOpen = true }) {
                        Icon(Icons.Rounded.FilterList, contentDescription = "Filter care status",
                            tint = if (priority == null) colors.onSurfaceVariant else colors.primary)
                    }
                    DropdownMenu(
                        expanded = filterMenuOpen,
                        onDismissRequest = { filterMenuOpen = false }
                    ) {
                        DropdownMenuItem(text = { Text("All care statuses") }, onClick = {
                            priority = null
                            filterMenuOpen = false
                        })
                        CarePriority.entries.forEach { option ->
                            DropdownMenuItem(text = { Text(option.sectionTitle) }, onClick = {
                                priority = option
                                filterMenuOpen = false
                            })
                        }
                    }
                }
            }
            if (visible.isEmpty() && (query.isNotBlank() || priority != null)) {
                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null,
                        tint = colors.primary, modifier = Modifier.size(32.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("No pets match these filters", style = MaterialTheme.typography.titleMedium)
                    Text("Try another name or care status.",
                        style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
            } else if (compactGrid) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.weight(1f),
                    state = rememberLazyGridState(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(visible, key = { it.pet.id }) { card ->
                        PetGalleryGridCard(card = card, onClick = { onPetSelected(card) })
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(visible, key = { it.pet.id }) { card ->
                        PetGalleryListCard(card = card, onClick = { onPetSelected(card) })
                    }
                }
            }
        }
    }
}

@Composable
private fun PetGalleryGridCard(card: PetCareCardState, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val accent = careAccent(card.priority)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = tween(140),
        label = "Pet gallery card press"
    )
    val hasCareCue = card.priority != CarePriority.ON_TRACK
    val pulse = careHintPulseState(hasCareCue)
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = Modifier.fillMaxWidth()
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
            .drawWithContent {
                drawContent()
                if (hasCareCue && pulse.value > 0f) {
                    val inset = 2.dp.toPx()
                    drawRoundRect(
                        color = accent.copy(alpha = 0.30f * pulse.value),
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2f, size.height - inset * 2f),
                        cornerRadius = CornerRadius(17.dp.toPx()),
                        style = Stroke(width = 7.dp.toPx())
                    )
                }
            },
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(
            if (hasCareCue) 2.dp else 1.dp,
            accent.copy(alpha = if (hasCareCue) 0.78f else 0.32f)
        ),
        shadowElevation = if (card.priority == CarePriority.ATTENTION) 5.dp else 2.dp
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(105.dp)) {
                PetGalleryPhoto(card = card, modifier = Modifier.fillMaxSize())
                Surface(
                    modifier = Modifier.padding(5.dp).align(Alignment.TopStart),
                    shape = CircleShape,
                    color = accent.copy(alpha = 0.92f)
                ) {
                    Icon(Icons.Rounded.Pets, contentDescription = null,
                        tint = MaterialTheme.colorScheme.surface, modifier = Modifier.padding(5.dp).size(14.dp))
                }
            }
            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)) {
                Text(card.pet.name, style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    shortCareLabel(card.priority),
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PetGalleryListCard(card: PetCareCardState, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val accent = careAccent(card.priority)
    val hasCareCue = card.priority != CarePriority.ON_TRACK
    val pulse = careHintPulseState(hasCareCue)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.985f else 1f,
        animationSpec = tween(140),
        label = "Pet list card press"
    )
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = Modifier.fillMaxWidth()
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
            .drawWithContent {
                drawContent()
                if (hasCareCue && pulse.value > 0f) {
                    val inset = 2.dp.toPx()
                    drawRoundRect(
                        color = accent.copy(alpha = 0.26f * pulse.value),
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2f, size.height - inset * 2f),
                        cornerRadius = CornerRadius(19.dp.toPx()),
                        style = Stroke(width = 6.dp.toPx())
                    )
                }
            },
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(
            if (hasCareCue) 1.5.dp else 1.dp,
            accent.copy(alpha = if (hasCareCue) 0.72f else 0.28f)
        ),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PetGalleryPhoto(card = card, modifier = Modifier.size(68.dp).clip(RoundedCornerShape(14.dp)))
            Column(modifier = Modifier.weight(1f)) {
                Text(card.pet.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(card.pet.breed, style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(card.priority.sectionTitle, style = MaterialTheme.typography.labelMedium, color = accent)
            }
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = colors.primary)
        }
    }
}

@Composable
private fun PetGalleryPhoto(card: PetCareCardState, modifier: Modifier = Modifier) {
    val accent = careAccent(card.priority)
    if (card.pet.imageUri.isNullOrBlank()) {
        Box(
            modifier = modifier.background(
                Brush.linearGradient(listOf(accent.copy(alpha = 0.32f), accent.copy(alpha = 0.10f)))
            ),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Pets, contentDescription = null, tint = accent, modifier = Modifier.size(34.dp))
        }
    } else {
        AsyncImage(
            model = card.pet.imageUri,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    }
}

private fun shortCareLabel(priority: CarePriority): String = when (priority) {
    CarePriority.ATTENTION -> "Review"
    CarePriority.FOLLOW_UP -> "Follow-up"
    CarePriority.CHECK_IN -> "Care today"
    CarePriority.ON_TRACK -> "On track"
}
