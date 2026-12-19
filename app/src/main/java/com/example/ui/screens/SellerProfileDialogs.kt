package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.CheckoutReceipt
import com.example.model.Listing
import com.example.model.MonetizationPlan
import com.example.model.PromotionTier
import com.example.model.SellerProfile
import com.example.model.VerificationMethodOption

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
internal fun ScreenCaptureProtectionEffect() {
    val context = LocalContext.current
    DisposableEffect(context) {
        val window = context.findActivity()?.window
        val hadSecureFlag = ((window?.attributes?.flags ?: 0) and WindowManager.LayoutParams.FLAG_SECURE) != 0
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose {
            if (!hadSecureFlag) {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun VerificationRequestDialog(
    activeCountry: String,
    onDismiss: () -> Unit,
    onSubmit: (VerificationMethodOption, String, String) -> Unit
) {
    ScreenCaptureProtectionEffect()
    var selectedOption by remember { mutableStateOf(VerificationMethodOption.ID_DOCUMENT) }
    var submissionNote by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Request Independent Verification") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Self-verification is disabled to protect buyers. Submit a verification audit request; a badge is only granted after independent server-side review.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text("Verification Method", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VerificationMethodOption.entries.forEach { method ->
                        FilterChip(
                            selected = selectedOption == method,
                            onClick = { selectedOption = method },
                            label = { Text(method.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Text(
                    text = selectedOption.description,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                OutlinedTextField(
                    value = submissionNote,
                    onValueChange = { if (it.length <= 240) submissionNote = it },
                    label = { Text("Business Registry / Reference Note") },
                    placeholder = { Text("e.g. Business Registry ID, tax certificate, or storefront details") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(selectedOption, submissionNote, activeCountry) },
                modifier = Modifier.testTag("submit_verification_request_button")
            ) {
                Text("Submit for Review")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlanUpgradeCheckoutDialog(
    plan: MonetizationPlan,
    activeCurrency: String,
    activeCountry: String,
    onDismiss: () -> Unit,
    onConfirm: (MonetizationPlan, String, String, String) -> Unit
) {
    val paymentMethods = remember { listOf("Google Pay", "Credit / Debit Card", "SEPA / Local Bank") }
    var selectedPaymentMethod by remember(plan) { mutableStateOf(paymentMethods.first()) }
    val localFee = remember(plan, activeCurrency, activeCountry) {
        plan.localizedMonthlyLabel(activeCurrency, activeCountry)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Request Plan Upgrade") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${plan.label} · $localFee ($activeCurrency)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${plan.perks}. Planned billing: Lemon Squeezy (Merchant of Record handling local VAT / sales tax / GST & invoices) for digital platform fees only — no live card charge occurs in this build. Where statutory cooling-off rights apply (EU/UK), immediate digital delivery waives withdrawal once started upon confirmation.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text("Preferred Payment Method (when billing launches)", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    paymentMethods.forEach { method ->
                        FilterChip(
                            selected = selectedPaymentMethod == method,
                            onClick = { selectedPaymentMethod = method },
                            label = { Text(method, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(plan, activeCurrency, activeCountry, selectedPaymentMethod) },
                modifier = Modifier.testTag("confirm_plan_checkout_button")
            ) {
                Icon(Icons.Filled.Payment, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Request Plan ($localFee)")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
internal fun BoostListingDialog(
    target: Listing,
    profile: SellerProfile,
    activeCountry: String,
    onDismiss: () -> Unit,
    onPromoteListing: (Listing, PromotionTier, Boolean, String) -> Unit
) {
    val itemCurrency = target.effectiveCurrencyCode
    val itemCountry = target.countryCode.ifBlank { activeCountry }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Boost \"${target.title}\"") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Available credits: ${profile.promoCredits} cr · Local currency: $itemCurrency",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                listOf(PromotionTier.SPOTLIGHT, PromotionTier.FEATURED_TOP).forEach { tier ->
                    val hasCredits = profile.promoCredits >= tier.creditCost
                    val fee = tier.localizedOneTimePriceLabel(itemCurrency, itemCountry)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(tier.label, style = MaterialTheme.typography.titleSmall)
                            Text(tier.localizedSummary(itemCurrency, itemCountry), style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onPromoteListing(target, tier, false, "Plan Credits") },
                                    enabled = hasCredits,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Use ${tier.creditCost} cr")
                                }
                                Button(
                                    onClick = { onPromoteListing(target, tier, true, CheckoutReceipt.PENDING_BILLING_LABEL) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(fee)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
internal fun DeleteListingConfirmDialog(
    target: Listing,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete Listing?") },
        text = { Text("Remove \"${target.title}\" permanently from LocalTrust?") },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text("Delete")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
internal fun PrivacyNoticeDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Privacy & AI Disclosure") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "• Location Privacy: Public listings, seller profiles, and business storefronts round GPS coordinates to ~1.1 km (2 decimal places). Any exact GPS coordinates are stored only in your private user record.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "• Gemini AI Features: When you use AI Auto-Fill, AI Assistant, Flyer Studio, or Voice/Chat Translation, only the prompt, photo, PDF, or audio clip you submit is sent to Google Gemini via Firebase AI Logic. Do not submit sensitive ID documents, bank numbers, or passwords.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "• Local vs Cloud Storage: Guest mode stores data on your device in Room. Signing in with Google syncs your profile, ads, and messages to Cloud Firestore.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "• Account Deletion: Deleting your account removes your seller profile, business page, active listings, media, saved bookmarks, blocked list, private GPS record, and checkout requests. Completed meetup order records and safety reports are retained for counterparty integrity.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "• Legal, Cookies & Privacy Hub: Open Seller Studio → Policies, Cookies & Legal Hub to view rules matched to your country (EU/EEA, UK, US, Canada, Australia, Switzerland, Singapore, Malaysia, India, or Global), manage cookies/opt-out, and export your data as JSON.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_privacy_notice_button")
            ) {
                Text("Got it")
            }
        }
    )
}

@Composable
internal fun DeleteAccountConfirmDialog(
    isCloudSignedIn: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (isCloudSignedIn) "Delete LocalTrust Account?" else "Clear Local Data?")
        },
        text = {
            Text(
                text = if (isCloudSignedIn) {
                    "This permanently deletes your Google-linked LocalTrust profile, business page, listings, saved items, private location record, and checkout requests. Google may ask you to confirm your sign-in before deletion."
                } else {
                    "This permanently deletes your local guest profile, business page, ads, saved items, and checkout requests stored on this device."
                },
                style = MaterialTheme.typography.bodySmall
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier.testTag("confirm_delete_account_button")
            ) {
                Text(if (isCloudSignedIn) "Delete Account" else "Clear Data")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
