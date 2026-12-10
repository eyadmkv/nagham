/*
 * Listen Together is BitChord's party feature; Nagham has no party server, so this is the shape its
 * sheet needs and nothing else. The sheet renders from an empty member list.
 */
package com.eyadmkv.nagham.data.listentogether

data class PartyMember(
    val id: String = "",
    val displayName: String = "",
    val isHost: Boolean = false,
    val isYou: Boolean = false,
    /** BitChord's name for [id]; the members sheet reads it. */
    val memberId: String = id,
    val avatarUrl: String? = null,
    /** Whether the member is holding a socket. Nagham has no party server, so never. */
    val connected: Boolean = false,
)
