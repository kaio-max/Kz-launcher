/*
 * Kz Launcher (unofficial modified version of Zalith Launcher 2)
 * Added by kaio-max, December 2026
 * Copyright (C) 2026 kaio-max
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.txt>.
 */

package com.movtery.zalithlauncher.ui.screens.content.rpl

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.setting.LauncherSettings
import java.text.Normalizer

/**
 * "Doação" dialog: shows the Pix key with a copy button and, when name and city are filled in,
 * a "Pix copia e cola" code that banking apps understand. The data is typed here and kept on the device.
 */
@Composable
fun RplPixDialog(
    onDismiss: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val context = LocalContext.current
    val savedKey = LauncherSettings.rplPixKey.state
    val savedName = LauncherSettings.rplPixName.state
    val savedCity = LauncherSettings.rplPixCity.state

    var editing by remember { mutableStateOf(savedKey.isBlank()) }
    var key by remember { mutableStateOf(savedKey) }
    var name by remember { mutableStateOf(savedName) }
    var city by remember { mutableStateOf(savedCity) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.7f)
                .widthIn(max = 520.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.rpl_pix_title),
                    style = MaterialTheme.typography.titleLarge
                )

                if (editing) {
                    Text(
                        modifier = Modifier.alpha(0.7f),
                        text = stringResource(R.string.rpl_pix_edit_hint),
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = key,
                        onValueChange = { key = it },
                        singleLine = true,
                        label = { Text(stringResource(R.string.rpl_pix_key)) }
                    )
                    OutlinedTextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = name,
                        onValueChange = { name = it },
                        singleLine = true,
                        label = { Text(stringResource(R.string.rpl_pix_name)) }
                    )
                    OutlinedTextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = city,
                        onValueChange = { city = it },
                        singleLine = true,
                        label = { Text(stringResource(R.string.rpl_pix_city)) }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            enabled = key.isNotBlank(),
                            onClick = {
                                LauncherSettings.rplPixKey.save(key.trim())
                                LauncherSettings.rplPixName.save(name.trim())
                                LauncherSettings.rplPixCity.save(city.trim())
                                editing = false
                            }
                        ) { Text(stringResource(R.string.rpl_pix_save)) }
                        if (savedKey.isNotBlank()) {
                            OutlinedButton(onClick = {
                                key = savedKey; name = savedName; city = savedCity
                                editing = false
                            }) { Text(stringResource(R.string.generic_cancel)) }
                        }
                    }
                } else {
                    Text(
                        modifier = Modifier.alpha(0.7f),
                        text = stringResource(R.string.rpl_pix_key),
                        style = MaterialTheme.typography.labelMedium
                    )
                    SelectionContainer {
                        Text(text = savedKey, style = MaterialTheme.typography.titleMedium)
                    }
                    FilledTonalButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { copyText(context, "Pix", savedKey) }
                    ) { Text(stringResource(R.string.rpl_pix_copy_key)) }

                    if (savedName.isNotBlank() && savedCity.isNotBlank()) {
                        OutlinedButton(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { copyText(context, "Pix", pixCopyPaste(savedKey, savedName, savedCity)) }
                        ) { Text(stringResource(R.string.rpl_pix_copy_code)) }
                    } else {
                        Text(
                            modifier = Modifier.alpha(0.7f),
                            text = stringResource(R.string.rpl_pix_code_missing),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    OutlinedButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { editing = true }
                    ) { Text(stringResource(R.string.rpl_pix_edit)) }
                }

                Row(
                    modifier = Modifier.align(Alignment.End),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TextButton(onClick = onOpenProfile) { Text(stringResource(R.string.rpl_pix_github)) }
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.generic_close)) }
                }
            }
        }
    }
}

private fun copyText(context: Context, label: String, text: String) {
    val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    manager.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, R.string.rpl_pix_copied, Toast.LENGTH_SHORT).show()
}

/** A phone number (10 or 11 digits) becomes +55..., other keys (email, CPF in text form, random key) are kept */
private fun normalizeKey(raw: String): String {
    val trimmed = raw.trim()
    val digits = trimmed.filter { it.isDigit() }
    val phoneLike = trimmed.none { it.isLetter() } && digits.length in 10..11
    return when {
        phoneLike -> "+55$digits"
        trimmed.startsWith("+") && trimmed.none { it.isLetter() } -> "+$digits"
        else -> trimmed
    }
}

private fun ascii(text: String, max: Int): String =
    Normalizer.normalize(text, Normalizer.Form.NFD)
        .filter { it.code in 32..126 }
        .uppercase()
        .take(max)

private fun tlv(id: String, value: String): String = id + value.length.toString().padStart(2, '0') + value

private fun crc16(text: String): String {
    var crc = 0xFFFF
    for (byte in text.toByteArray(Charsets.US_ASCII)) {
        crc = crc xor ((byte.toInt() and 0xFF) shl 8)
        repeat(8) {
            crc = if (crc and 0x8000 != 0) (crc shl 1) xor 0x1021 else crc shl 1
            crc = crc and 0xFFFF
        }
    }
    return crc.toString(16).uppercase().padStart(4, '0')
}

/** Static Pix "copia e cola" code (BR Code) with no fixed amount */
private fun pixCopyPaste(key: String, name: String, city: String): String {
    val account = tlv("00", "BR.GOV.BCB.PIX") + tlv("01", normalizeKey(key))
    val body = tlv("00", "01") +
        tlv("26", account) +
        tlv("52", "0000") +
        tlv("53", "986") +
        tlv("58", "BR") +
        tlv("59", ascii(name, 25).ifBlank { "KZ" }) +
        tlv("60", ascii(city, 15).ifBlank { "BRASIL" }) +
        tlv("62", tlv("05", "***")) +
        "6304"
    return body + crc16(body)
}
