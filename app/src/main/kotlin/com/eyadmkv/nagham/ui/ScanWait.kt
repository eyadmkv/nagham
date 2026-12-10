package com.eyadmkv.nagham.ui

/** What a create request that is waiting for a library scan should do next. */
internal enum class ScanWait { Wait, Create, Retry }

/**
 * Decides from library state alone, so a scan that settles before Compose processes it is not
 * missed.
 *
 * [attemptsSince] counts the scans that completed after the request started waiting and [scanned]
 * says whether the library now holds a successful scan. More than one completed attempt means the
 * one this request waited on cannot be told apart from the ones that followed it, so the request
 * asks for another tap rather than guessing and creating a playlist the user never confirmed.
 */
internal fun scanWait(attemptsSince: Int, scanned: Boolean): ScanWait = when {
    attemptsSince <= 0 -> ScanWait.Wait
    attemptsSince == 1 && scanned -> ScanWait.Create
    else -> ScanWait.Retry
}
