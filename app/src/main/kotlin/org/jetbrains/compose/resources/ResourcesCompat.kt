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
import androidx.compose.ui.res.vectorResource as androidVectorResource

@Composable
fun painterResource(id: Int): Painter = androidPainterResource(id)

@Composable
fun vectorResource(id: Int): ImageVector = androidVectorResource(id)

@Composable
fun stringResource(key: String): String =
    com.eyadmkv.nagham.sharedui.resources.stringResource(key)

@Composable
fun stringArrayResource(vararg keys: String): List<String> =
    com.eyadmkv.nagham.sharedui.resources.stringArrayResource(*keys)
