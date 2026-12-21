package com.example.model

enum class NotificationKind {
    MESSAGE,
    OFFER,
    ORDER_UPDATE,
    DISPUTE,
    EXPIRING_LISTING,
    PRICE_DROP,
    FOLLOWED_SELLER,
    VERIFICATION
}

data class InAppNotificationItem(
    val id: String,
    val kind: NotificationKind,
    val title: String,
    val body: String,
    val timestampMillis: Long,
    val targetListingId: String? = null,
    val targetConversationId: String? = null,
    val openStudioTab: Int? = null
)

/**
 * Builds a unified, zero-mock notification feed directly from live app state.
 */
object InAppNotificationBuilder {
    private const val SEVEN_DAYS_MILLIS = 7L * 86_400_000L

    fun build(
        currentUserId: String,
        conversations: List<Conversation>,
        escrowOrders: List<EscrowOrder>,
        myListings: List<Listing>,
        activeListings: List<Listing>,
        savedListingIds: Set<String>,
        followedSellerIds: Set<String>,
        verificationRequests: List<VerificationRequest>,
        nowMillis: Long = System.currentTimeMillis(),
        prefs: NotificationPrefs = NotificationPrefs()
    ): List<InAppNotificationItem> {
        val items = mutableListOf<InAppNotificationItem>()

        // 1. Unread chat messages & offers
        conversations.forEach { conv ->
            val unread = conv.unreadCountFor(currentUserId)
            if (unread > 0) {
                val ts = conv.updatedAt?.let { it.seconds * 1000L + it.nanoseconds / 1_000_000L }
                    ?: conv.createdAt?.let { it.seconds * 1000L + it.nanoseconds / 1_000_000L }
                    ?: nowMillis
                val isOffer = conv.offerAmount != null
                items += InAppNotificationItem(
                    id = "${if (isOffer) "offer" else "msg"}_${conv.id}_${conv.updatedAt?.seconds ?: 0L}",
                    kind = if (isOffer) NotificationKind.OFFER else NotificationKind.MESSAGE,
                    title = if (isOffer) {
                        "$unread unread offer${if (unread == 1) "" else "s"}"
                    } else {
                        "$unread unread message${if (unread == 1) "" else "s"}"
                    },
                    body = conv.listingTitle.ifBlank { if (isOffer) "Open chat to review offer" else "Open chat to reply" },
                    timestampMillis = ts,
                    targetConversationId = conv.id
                )
            }
        }

        // 2. Active Safe-Meetup order updates & disputes
        escrowOrders.forEach { order ->
            val st = order.statusEnum
            if (st in listOf(
                    EscrowStatus.ESCROW_HELD,
                    EscrowStatus.MEETUP_SCHEDULED,
                    EscrowStatus.DELIVERED_CONFIRMED,
                    EscrowStatus.DISPUTED
                )
            ) {
                val ts = order.updatedAt?.let { it.seconds * 1000L + it.nanoseconds / 1_000_000L }
                    ?: order.createdAt?.let { it.seconds * 1000L + it.nanoseconds / 1_000_000L }
                    ?: nowMillis
                items += InAppNotificationItem(
                    id = "order_${order.id}_${st.name}",
                    kind = if (st == EscrowStatus.DISPUTED) NotificationKind.DISPUTE else NotificationKind.ORDER_UPDATE,
                    title = if (st == EscrowStatus.DISPUTED) "Order Disputed" else "Safe-Meetup: ${st.label}",
                    body = order.listingTitle.ifBlank { "Order update" },
                    timestampMillis = ts,
                    targetListingId = order.listingId.takeIf { it.isNotBlank() }
                )
            }
        }

        // 3. Expiring listings (<48h)
        myListings.forEach { listing ->
            val insight = ListingInsightsHelper.analyze(listing, nowMillis)
            if (insight.isExpiringSoon && insight.hoursUntilExpiry != null) {
                val ts = listing.expiresAt?.let { it.seconds * 1000L + it.nanoseconds / 1_000_000L } ?: nowMillis
                items += InAppNotificationItem(
                    id = "exp_${listing.id}_${insight.hoursUntilExpiry / 12L}",
                    kind = NotificationKind.EXPIRING_LISTING,
                    title = "Expiring in ${insight.hoursUntilExpiry}h",
                    body = "\"${listing.title}\" — tap to renew in Studio.",
                    timestampMillis = ts,
                    openStudioTab = 0
                )
            }
        }

        // 4. Price drops on saved listings
        activeListings
            .filter { it.id in savedListingIds && it.priceDropPercent > 0 }
            .forEach { listing ->
                val ts = listing.updatedAt?.let { it.seconds * 1000L + it.nanoseconds / 1_000_000L }
                    ?: listing.createdAt?.let { it.seconds * 1000L + it.nanoseconds / 1_000_000L }
                    ?: nowMillis
                items += InAppNotificationItem(
                    id = "drop_${listing.id}_${listing.priceDropPercent}",
                    kind = NotificationKind.PRICE_DROP,
                    title = "Price dropped -${listing.priceDropPercent}%",
                    body = "${listing.title} is now ${listing.formattedPrice}",
                    timestampMillis = ts,
                    targetListingId = listing.id
                )
            }

        // 5. Recent items from followed sellers (last 7 days)
        if (followedSellerIds.isNotEmpty()) {
            activeListings
                .filter {
                    it.sellerId in followedSellerIds &&
                        it.sellerId != currentUserId &&
                        it.effectiveStatusEnum(nowMillis) == ListingStatus.ACTIVE
                }
                .filter {
                    val createdMs = it.createdAt?.let { ts -> ts.seconds * 1000L + ts.nanoseconds / 1_000_000L } ?: 0L
                    createdMs > 0L && (nowMillis - createdMs) <= SEVEN_DAYS_MILLIS
                }
                .take(6)
                .forEach { listing ->
                    val ts = listing.createdAt?.let { it.seconds * 1000L + it.nanoseconds / 1_000_000L } ?: nowMillis
                    items += InAppNotificationItem(
                        id = "follow_${listing.id}",
                        kind = NotificationKind.FOLLOWED_SELLER,
                        title = "New from ${listing.sellerName.ifBlank { "a followed seller" }}",
                        body = "${listing.title} · ${listing.formattedPrice}",
                        timestampMillis = ts,
                        targetListingId = listing.id
                    )
                }
        }

        // 6. Verification request updates
        verificationRequests.firstOrNull()?.let { req ->
            val ts = req.updatedAt?.let { it.seconds * 1000L + it.nanoseconds / 1_000_000L }
                ?: req.createdAt?.let { it.seconds * 1000L + it.nanoseconds / 1_000_000L }
                ?: nowMillis
            items += InAppNotificationItem(
                id = "verif_${req.id}_${req.status}",
                kind = NotificationKind.VERIFICATION,
                title = "Verification: ${req.status.replace('_', ' ')}",
                body = req.decisionNote.ifBlank { "Open Plans & Biz to view details." },
                timestampMillis = ts,
                openStudioTab = 3
            )
        }

        return items
            .filter { prefs.allowsKind(it.kind) }
            .sortedByDescending { it.timestampMillis }
    }

    fun unreadCount(items: List<InAppNotificationItem>, lastSeenMillis: Long): Int {
        return items.count { it.timestampMillis > lastSeenMillis }
    }
}
