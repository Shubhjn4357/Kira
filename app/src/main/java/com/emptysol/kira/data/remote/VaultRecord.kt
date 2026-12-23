package com.emptysol.kira.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class VaultRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val clientKey: String = "",
    val kind: String = "NOTE",
    val title: String = "",
    val subtitle: String = "",
    val identifier: String = "",
    val details: String = "",
    val signalDbm: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
