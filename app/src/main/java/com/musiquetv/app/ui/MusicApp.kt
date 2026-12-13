package com.musiquetv.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.*
import coil.compose.AsyncImage
import com.musiquetv.app.data.Source
import com.musiquetv.app.data.Track

private val Accent = Color(0xFF7C4DFF)

@Composable
fun MusicApp(vm: MusicViewModel, onNeedStoragePermission: () -> Unit) {
    MaterialTheme(colorScheme = darkColorScheme(primary = Accent)) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF14102A), Color(0xFF05050A)))),
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.weight(1f)) {
                    SideMenu(vm, onNeedStoragePermission)
                    Content(vm, Modifier.weight(1f))
                }
                vm.nowPlaying?.let { PlayerBar(vm, it) }
            }
        }
    }
}

@Composable
private fun SideMenu(vm: MusicViewModel, onNeedStoragePermission: () -> Unit) {
    Column(
        Modifier
            .width(230.dp)
            .fillMaxHeight()
            .background(Color(0x33000000))
            .padding(horizontal = 16.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Musique TV", style = MaterialTheme.typography.headlineSmall, color = Color.White)
        Spacer(Modifier.height(16.dp))
        Source.entries.forEach { s ->
            val selected = vm.source == s
            Button(
                onClick = {
                    if (s == Source.LOCAL) onNeedStoragePermission()
                    vm.selectSource(s)
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.colors(
                    containerColor = if (selected) Accent.copy(alpha = 0.35f) else Color.Transparent,
                    contentColor = Color.White,
                ),
            ) { Text(s.label) }
        }
    }
}

@Composable
private fun Content(vm: MusicViewModel, modifier: Modifier) {
    Column(modifier.padding(start = 32.dp, end = 32.dp, top = 28.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val album = vm.openAlbum
            if (album != null) {
                Button(onClick = vm::closeAlbum) { Text("← Retour") }
                Spacer(Modifier.width(16.dp))
                Text(album.title, style = MaterialTheme.typography.titleLarge, color = Color.White,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            } else {
                SearchField(vm)
            }
        }
        Spacer(Modifier.height(20.dp))
        when {
            vm.loading -> Text("Chargement…", color = Color.LightGray)
            vm.error != null && vm.items.isEmpty() -> Text(vm.error!!, color = Color(0xFFFF8A80))
            else -> {
                vm.error?.let { Text(it, color = Color(0xFFFF8A80)); Spacer(Modifier.height(8.dp)) }
                val list = vm.items
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(190.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    contentPadding = PaddingValues(bottom = 32.dp, top = 6.dp),
                ) {
                    items(list, key = { it.source.name + it.id }) { t ->
                        TrackCard(t, playing = vm.nowPlaying?.id == t.id) { vm.onItemClick(t, list) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchField(vm: MusicViewModel) {
    var focused by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        BasicTextField(
            value = vm.query,
            onValueChange = { vm.query = it },
            singleLine = true,
            textStyle = TextStyle(color = Color.White, fontSize = 18.sp),
            cursorBrush = SolidColor(Color.White),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { vm.search() }),
            modifier = Modifier
                .width(420.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0x22FFFFFF))
                .border(2.dp, if (focused) Color.White else Color.Transparent, RoundedCornerShape(24.dp))
                .onFocusChanged { focused = it.isFocused }
                .padding(horizontal = 20.dp, vertical = 12.dp),
            decorationBox = { inner ->
                if (vm.query.isEmpty()) Text("Rechercher dans ${vm.source.label}…", color = Color.Gray)
                inner()
            },
        )
        Spacer(Modifier.width(12.dp))
        Button(onClick = vm::search) { Text("Rechercher") }
    }
}

@Composable
private fun TrackCard(t: Track, playing: Boolean, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.width(190.dp),
        colors = CardDefaults.colors(containerColor = Color(0xFF1E1A33)),
        border = CardDefaults.border(
            focusedBorder = Border(androidx.compose.foundation.BorderStroke(3.dp, Color.White)),
        ),
    ) {
        Column {
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .background(Brush.linearGradient(listOf(Color(0xFF6A11CB), Color(0xFF2575FC)))),
                contentAlignment = Alignment.Center,
            ) {
                Text(if (t.isLive) "📻" else "♪", fontSize = 48.sp, color = Color.White)
                if (t.imageUrl != null) {
                    AsyncImage(
                        model = t.imageUrl, contentDescription = null,
                        contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
                    )
                }
                if (playing) {
                    Text("▶ En cours", color = Color.White, fontSize = 12.sp,
                        modifier = Modifier.align(Alignment.BottomStart).background(Accent).padding(6.dp, 2.dp))
                }
            }
            Column(Modifier.padding(10.dp)) {
                Text(t.title, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleSmall)
                Text(t.subtitle, color = Color.LightGray, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun PlayerBar(vm: MusicViewModel, t: Track) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Color(0xFF0D0B1A))
            .padding(horizontal = 32.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = t.imageUrl, contentDescription = null, contentScale = ContentScale.Crop,
            modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)).background(Accent),
        )
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(t.title, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(if (t.isLive) "Radio en direct" else t.subtitle, color = Color.LightGray,
                maxLines = 1, style = MaterialTheme.typography.bodySmall)
        }
        if (!t.isLive) {
            Button(onClick = vm::previous) { Text("⏮") }
            Spacer(Modifier.width(8.dp))
        }
        Button(onClick = vm::togglePlay) { Text(if (vm.isPlaying) "⏸ Pause" else "▶ Lecture") }
        if (!t.isLive) {
            Spacer(Modifier.width(8.dp))
            Button(onClick = vm::next) { Text("⏭") }
        }
        Spacer(Modifier.width(8.dp))
        Button(onClick = vm::stop) { Text("■ Stop") }
    }
}
