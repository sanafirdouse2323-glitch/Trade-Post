package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.EscrowOrder
import com.example.model.ProfileReview
import com.example.model.ReviewReasonTag
import com.example.model.ReviewRole
import com.example.model.ReviewSentiment
import com.example.model.SellerProfile
import com.example.ui.state.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SellerStudioReviewsTab(
    profile: SellerProfile,
    profileReviewsState: UiState<List<ProfileReview>>,
    reviewFilter: ReviewSentiment?,
    onSelectReviewFilter: (ReviewSentiment?) -> Unit,
    onOpenVerificationDialog: () -> Unit,
    isBusy: Boolean = false,
    onReplyToReview: (reviewId: String, replyText: String) -> Unit = { _, _ -> },
    eligibleBuyerOrdersToRateAsSeller: Map<String, List<EscrowOrder>> = emptyMap(),
    onRateBuyer: (buyerId: String, orderId: String, rating: Int, sentiment: ReviewSentiment, comment: String, reasonTag: String, onSuccess: () -> Unit) -> Unit = { _, _, _, _, _, _, _ -> }
) {
    val myReviews = (profileReviewsState as? UiState.Success)?.data.orEmpty()
    var pendingBuyerReviewOrder by remember { mutableStateOf<EscrowOrder?>(null) }
    var ratedOrderIdsSession by remember { mutableStateOf(emptySet<String>()) }
    val unratedBuyerOrders = remember(eligibleBuyerOrdersToRateAsSeller, ratedOrderIdsSession) {
        eligibleBuyerOrdersToRateAsSeller.values
            .flatten()
            .filter { it.id !in ratedOrderIdsSession }
            .sortedByDescending { it.updatedAt?.seconds ?: 0L }
    }
    val (posCount, negCount) = remember(myReviews) {
        val pos = myReviews.count { it.sentimentEnum == ReviewSentiment.POSITIVE }
        pos to (myReviews.size - pos)
    }
    val filteredReviews = remember(myReviews, reviewFilter) {
        if (reviewFilter == null) myReviews else myReviews.filter { it.sentimentEnum == reviewFilter }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Profile Reputation & Credibility", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (profile.verified) {
                                    "Verified: ${profile.verificationMethod}"
                                } else {
                                    "Not independently verified — submit an official review request"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(onClick = onOpenVerificationDialog) {
                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (profile.verified) "Verified" else "Request Audit")
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Icon(Icons.Filled.ThumbUp, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "$posCount Positive",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Icon(Icons.Filled.ThumbDown, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "$negCount Negative",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }
            }
        }

        if (unratedBuyerOrders.isNotEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.RateReview, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Text("Rate Your Buyers (${unratedBuyerOrders.size})", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = "2-way verified trust: leave honest meetup feedback for buyers from completed Safe-Meetup orders.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        unratedBuyerOrders.take(4).forEach { order ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = order.buyerName.ifBlank { "Verified Buyer" },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${order.listingTitle} · ${order.formattedAmount}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    OutlinedButton(
                                        onClick = { pendingBuyerReviewOrder = order },
                                        enabled = !isBusy,
                                        modifier = Modifier.testTag("rate_buyer_button_${order.id}")
                                    ) {
                                        Text("Rate Buyer", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = reviewFilter == null,
                    onClick = { onSelectReviewFilter(null) },
                    label = { Text("All (${myReviews.size})") }
                )
                FilterChip(
                    selected = reviewFilter == ReviewSentiment.POSITIVE,
                    onClick = {
                        onSelectReviewFilter(
                            if (reviewFilter == ReviewSentiment.POSITIVE) null else ReviewSentiment.POSITIVE
                        )
                    },
                    leadingIcon = { Icon(Icons.Filled.ThumbUp, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    label = { Text("Positive ($posCount)") }
                )
                FilterChip(
                    selected = reviewFilter == ReviewSentiment.NEGATIVE,
                    onClick = {
                        onSelectReviewFilter(
                            if (reviewFilter == ReviewSentiment.NEGATIVE) null else ReviewSentiment.NEGATIVE
                        )
                    },
                    leadingIcon = { Icon(Icons.Filled.ThumbDown, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    label = { Text("Negative ($negCount)") }
                )
            }
        }

        if (filteredReviews.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                ) {
                    Text(
                        text = if (myReviews.isEmpty()) {
                            "No buyer or community reviews yet. Complete meetups and ask buyers to leave feedback on your profile."
                        } else {
                            "No reviews match the selected sentiment filter."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(filteredReviews, key = { it.id }) { review ->
                ProfileReviewCard(
                    review = review,
                    canPostReply = true,
                    isBusy = isBusy,
                    onPostSellerReply = { replyText ->
                        onReplyToReview(review.id, replyText)
                    }
                )
            }
        }
    }

    pendingBuyerReviewOrder?.let { targetOrder ->
        RateBuyerDialog(
            order = targetOrder,
            onDismiss = { pendingBuyerReviewOrder = null },
            onSubmit = { rating, sentiment, comment, reasonTag ->
                pendingBuyerReviewOrder = null
                onRateBuyer(targetOrder.buyerId, targetOrder.id, rating, sentiment, comment, reasonTag) {
                    ratedOrderIdsSession = ratedOrderIdsSession + targetOrder.id
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RateBuyerDialog(
    order: EscrowOrder,
    onDismiss: () -> Unit,
    onSubmit: (rating: Int, sentiment: ReviewSentiment, comment: String, reasonTag: String) -> Unit
) {
    var rating by remember { mutableIntStateOf(5) }
    var sentiment by remember { mutableStateOf(ReviewSentiment.POSITIVE) }
    var selectedReasonTag by remember { mutableStateOf<ReviewReasonTag?>(null) }
    var comment by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }
    val commentInvalid = comment.trim().length < 4
    val reasonMissing = sentiment == ReviewSentiment.NEGATIVE && selectedReasonTag == null
    val buyerTags = remember(sentiment) {
        ReviewReasonTag.tagsFor(sentiment, ReviewRole.BUYER_REVIEW)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rate Buyer: ${order.buyerName.ifBlank { "Buyer" }}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Order: \"${order.listingTitle}\" (${order.formattedAmount})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    for (star in 1..5) {
                        IconButton(
                            onClick = {
                                rating = star
                                val nextSent = if (star >= 3) ReviewSentiment.POSITIVE else ReviewSentiment.NEGATIVE
                                if (nextSent != sentiment) {
                                    sentiment = nextSent
                                    selectedReasonTag = null
                                }
                            },
                            modifier = Modifier.minimumInteractiveComponentSize().size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (star <= rating) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                contentDescription = "$star stars",
                                tint = if (star <= rating) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = sentiment == ReviewSentiment.POSITIVE,
                        onClick = {
                            sentiment = ReviewSentiment.POSITIVE
                            selectedReasonTag = null
                        },
                        leadingIcon = { Icon(Icons.Filled.ThumbUp, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Positive") }
                    )
                    FilterChip(
                        selected = sentiment == ReviewSentiment.NEGATIVE,
                        onClick = {
                            sentiment = ReviewSentiment.NEGATIVE
                            selectedReasonTag = null
                        },
                        leadingIcon = { Icon(Icons.Filled.ThumbDown, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Negative") }
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (sentiment == ReviewSentiment.NEGATIVE) "Reason tag (required)" else "Reason tag (optional)",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (showError && reasonMissing) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        buyerTags.forEach { tag ->
                            FilterChip(
                                selected = selectedReasonTag == tag,
                                onClick = { selectedReasonTag = if (selectedReasonTag == tag) null else tag },
                                label = { Text(tag.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = { if (it.length <= 400) comment = it },
                    label = { Text("Meetup experience") },
                    placeholder = { Text("Punctuality, communication, fair payment...") },
                    isError = showError && commentInvalid,
                    supportingText = if (showError && commentInvalid) {
                        { Text("Please write at least 4 characters") }
                    } else null,
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rate_buyer_comment_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (commentInvalid || reasonMissing) showError = true
                    else onSubmit(rating, sentiment, comment.trim(), selectedReasonTag?.name.orEmpty())
                },
                modifier = Modifier.testTag("submit_buyer_review_button")
            ) {
                Text("Submit Review")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
