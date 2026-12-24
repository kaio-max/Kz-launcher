package com.movtery.zalithlauncher.ui.screens.content.rpl

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.coroutine.TitledTask
import com.movtery.zalithlauncher.ui.screens.content.elements.TaskFlowListColumn
import com.movtery.zalithlauncher.viewmodel.ErrorViewModel
import com.movtery.zalithlauncher.viewmodel.LocalBackgroundViewModel

/**
 * Kz Launcher: tela de carregamento ao abrir o jogo.
 * Mostra o fundo escolhido pela pessoa (com botão para trocar) e a lista de tarefas
 * reais do lançamento, com o progresso que o launcher já mede.
 */
@Composable
fun KzLaunchLoadingScreen(
    title: String,
    tasks: List<TitledTask>,
    onCancel: () -> Unit,
    submitError: (ErrorViewModel.ThrowableMessage) -> Unit = {}
) {
    val homeWallpaper = rememberActiveHomeWallpaper()
    var showBackgroundPicker by remember { mutableStateOf(false) }
    val backgroundViewModel = LocalBackgroundViewModel.current

    Box(modifier = Modifier.fillMaxSize()) {
        if (homeWallpaper != null) {
            Image(
                bitmap = homeWallpaper,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            RplDefaultWallpaper(modifier = Modifier.fillMaxSize())
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(24.dp)
                .widthIn(max = 460.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            //Kz Launcher: cards pretos com borda branca neon, igual às configurações
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = Color.Black.copy(alpha = 0.88f),
                contentColor = Color.White,
                border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.9f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    TaskFlowListColumn(title = title, tasks = tasks)
                }
            }

            Button(
                onClick = { showBackgroundPicker = true },
                enabled = backgroundViewModel != null
            ) {
                Text(stringResource(R.string.rpl_wallpaper_chip))
            }

            TextButton(onClick = onCancel) {
                Text(stringResource(R.string.generic_cancel), color = Color.White)
            }
        }
    }

    if (showBackgroundPicker) {
        backgroundViewModel?.let { vm ->
            RplBackgroundDialog(
                backgroundViewModel = vm,
                submitError = submitError,
                onDismiss = { showBackgroundPicker = false }
            )
        }
    }
}
