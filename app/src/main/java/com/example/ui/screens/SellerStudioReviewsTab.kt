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
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.model.ProfileReview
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
    onOpenVerificationDialog: () -> Unit
) {
    val myReviews = (profileReviewsState as? UiState.Success)?.data.orEmpty()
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
                ProfileReviewCard(review = review)
            }
        }
    }
}
