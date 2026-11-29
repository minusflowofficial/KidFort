package kidfort.rarestudio.com.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kidfort.rarestudio.com.ui.components.GlassCard
import kidfort.rarestudio.com.ui.components.KidFortTopBar
import kidfort.rarestudio.com.ui.theme.LocalKidFortColors
import androidx.compose.ui.res.stringResource
import kidfort.rarestudio.com.R

/**
 * Privacy Policy and Terms and Conditions, inside the app.
 *
 * Real KidFort text, not a placeholder link. There is no website
 * link here on purpose: the policy and terms live in the app so a
 * parent can read them without the backend or a website. Last
 * updated for the KidFort parent app by MinusFlow. If the owner
 * publishes a website privacy page later, this text stays the
 * in-app copy and the website copy must match it.
 */
@Composable
fun PrivacyPolicyScreen(onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        KidFortTopBar(title = stringResource(R.string.privacy_policy), onBackClick = onBack)
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            LegalSection(
                title = stringResource(R.string.what_kidfort_is),
                body = stringResource(R.string.kidfort_is_a_parental_control_app_by_minusflo)
            )
            LegalSection(
                title = stringResource(R.string.what_data_kidfort_collects),
                body = stringResource(R.string.parent_account_your_name_and_email_when_you_t)
            )
            LegalSection(
                title = stringResource(R.string.where_your_data_is_stored),
                body = stringResource(R.string.most_data_stays_on_this_phone_in_the_app_s_ow)
            )
            LegalSection(
                title = stringResource(R.string.how_your_data_is_used),
                body = stringResource(R.string.only_to_run_parental_control_for_your_childre)
            )
            LegalSection(
                title = stringResource(R.string.children_s_data),
                body = stringResource(R.string.children_s_profiles_and_usage_are_entered_and)
            )
            LegalSection(
                title = stringResource(R.string.how_long_data_is_kept_and_deletion),
                body = stringResource(R.string.data_stays_on_this_phone_until_you_delete_it)
            )
            LegalSection(
                title = stringResource(R.string.your_choices),
                body = stringResource(R.string.you_can_change_the_parent_name_and_email_in_p)
            )
            LegalSection(
                title = stringResource(R.string.changes_to_this_policy),
                body = stringResource(R.string.if_this_policy_changes_the_new_text_appears_h)
            )
            Text(
                stringResource(R.string.last_updated_29_november_2026_owner_minusflow),
                style = MaterialTheme.typography.bodyMedium,
                color = LocalKidFortColors.current.textMuted
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun TermsScreen(onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        KidFortTopBar(title = stringResource(R.string.terms), onBackClick = onBack)
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            LegalSection(
                title = stringResource(R.string.accepting_these_terms),
                body = stringResource(R.string.by_installing_and_using_kidfort_you_accept_th)
            )
            LegalSection(
                title = stringResource(R.string.what_kidfort_does),
                body = stringResource(R.string.kidfort_helps_a_parent_manage_a_child_s_phone)
            )
            LegalSection(
                title = stringResource(R.string.what_kidfort_does_not_do),
                body = stringResource(R.string.kidfort_does_not_guarantee_that_a_child_can_n)
            )
            LegalSection(
                title = stringResource(R.string.parent_responsibility),
                body = stringResource(R.string.you_must_only_install_kidfort_on_a_child_s_ph)
            )
            LegalSection(
                title = stringResource(R.string.subscriptions_and_purchases),
                body = stringResource(R.string.kidfort_shows_basic_premium_family_and_premiu)
            )
            LegalSection(
                title = stringResource(R.string.updates),
                body = stringResource(R.string.new_versions_are_delivered_as_a_new_apk_from)
            )
            LegalSection(
                title = stringResource(R.string.changes_to_the_app_and_these_terms),
                body = stringResource(R.string.features_may_change_as_the_app_is_developed_a)
            )
            Text(
                stringResource(R.string.last_updated_29_november_2026_owner_minusflow),
                style = MaterialTheme.typography.bodyMedium,
                color = LocalKidFortColors.current.textMuted
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun LegalSection(title: String, body: String) {
    GlassCard(modifier = Modifier.padding(bottom = 12.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium)
    }
}
