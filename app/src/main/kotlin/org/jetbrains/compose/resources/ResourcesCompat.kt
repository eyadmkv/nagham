/*
 * Written for Nagham on 2026-12-10 for the BitChord player port.
 *
 * BitChord uses Compose Resources (`org.jetbrains.compose.resources`), which Nagham does not have.
 * Its screens call four functions from it. This gives those four the same names over Nagham's own
 * resources: a drawable id is Android's, and a string key is resolved by
 * `com.eyadmkv.nagham.sharedui.resources.stringResource`.
 */
package org.jetbrains.compose.resources

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource as androidPainterResource
import androidx.compose.ui.res.vectorResource

@Composable
fun painterResource(id: Int): Painter = androidPainterResource(id)

@Composable
fun vectorResource(id: Int): ImageVector = ImageVector.vectorResource(id)

/** Compose Resources' `DrawableResource`, which on Android is a drawable id. */
typealias DrawableResource = Int

/** Compose Resources' `FontResource`, which here is Nagham's own font id. */
typealias FontResource = Int

/** `Font(Res.font.x)`, taken as Nagham's font resource. */
fun Font(resource: FontResource): androidx.compose.ui.text.font.Font =
    androidx.compose.ui.text.font.Font(resource)

@Composable
fun stringResource(key: String): String =
    com.eyadmkv.nagham.sharedui.resources.stringResource(key)

@Composable
fun stringArrayResource(vararg keys: String): List<String> =
    com.eyadmkv.nagham.sharedui.resources.stringArrayResource(*keys)
