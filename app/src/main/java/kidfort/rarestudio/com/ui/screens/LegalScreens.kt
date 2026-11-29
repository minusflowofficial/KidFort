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
        KidFortTopBar(title = "Privacy Policy", onBackClick = onBack)
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            LegalSection(
                title = "What KidFort is",
                body = "KidFort is a parental control app by MinusFlow. A parent installs it to set screen time, " +
                    "app and web rules for a child, see the child location, and receive safety alerts. " +
                    "The app is for the parent. The child phone shows a protected screen and knows protection is on."
            )
            LegalSection(
                title = "What data KidFort collects",
                body = "Parent account: your name and email when you type them in, and your Firebase login email when you sign in. " +
                    "Child profile: the child name and age you type in, and the rules you set for that child, such as the daily limit, " +
                    "blocked apps, bedtime and safe zones. Usage on this phone: how long apps were used, which apps were blocked, " +
                    "and location points when location permission is granted. Alerts: SOS, tamper and safe zone events you generate. " +
                    "KidFort does not read your messages, call history, contacts, photos, or social media messages. It does not record audio."
            )
            LegalSection(
                title = "Where your data is stored",
                body = "Most data stays on this phone, in the app's own storage. Your login is handled by Firebase Auth in the KidFort " +
                    "Firebase project, which stores your email and sign-in record. No child data is sent to any server in this build, " +
                    "because the backend is not connected yet. When the backend is connected, the app will say so here first, and only " +
                    "the data needed for parental control will be sent, under your account."
            )
            LegalSection(
                title = "How your data is used",
                body = "Only to run parental control for your children: enforcing the limits you set, showing you usage, location and " +
                    "alerts, and keeping the parent unlock working. Your data is not sold, not shared with advertisers, and not used " +
                    "for advertising. KidFort shows no ads."
            )
            LegalSection(
                title = "Children's data",
                body = "Children's profiles and usage are entered and controlled by the parent only. A child cannot change the rules, " +
                    "delete the app's data, or see another child's data. Only the parent who created the profile can see it."
            )
            LegalSection(
                title = "How long data is kept, and deletion",
                body = "Data stays on this phone until you delete it. You can delete your account from Profile, which removes your " +
                    "profile, PIN and children from this phone. Backend deletion is a separate request and is still pending while " +
                    "there is no backend. Uninstalling the app removes the data stored on this phone."
            )
            LegalSection(
                title = "Your choices",
                body = "You can change the parent name and email in Profile, change the PIN, turn rules on and off, and grant or " +
                    "remove permissions in Android settings. Removing a permission stops the feature that needs it, and the app says " +
                    "so instead of pretending it still works."
            )
            LegalSection(
                title = "Changes to this policy",
                body = "If this policy changes, the new text appears here in the app before the change applies. The date below is " +
                    "the date of the current text."
            )
            Text(
                "Last updated: 29 November 2026. Owner: MinusFlow.",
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
        KidFortTopBar(title = "Terms and Conditions", onBackClick = onBack)
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            LegalSection(
                title = "Accepting these terms",
                body = "By installing and using KidFort, you accept these terms. If you do not accept them, do not use the app. " +
                    "The parent who installs the app is responsible for how it is used."
            )
            LegalSection(
                title = "What KidFort does",
                body = "KidFort helps a parent manage a child's phone: screen time limits, app blocking and limits, web filtering " +
                    "through the VPN, location and safe zones, SOS and tamper alerts, and a parent PIN plus fingerprint or face " +
                    "unlock through Android. Features work only when the permissions they need are granted, and only on this phone " +
                    "until the backend is connected."
            )
            LegalSection(
                title = "What KidFort does not do",
                body = "KidFort does not guarantee that a child can never open a blocked app, reach a website, or uninstall the app. " +
                    "Android limits what any normal app can block, and a child with the phone in hand can change settings the parent " +
                    "has not protected. KidFort is a parental control aid, not a replacement for watching over your child. " +
                    "KidFort does not read messages, calls, or social media content, and it does not provide a hidden mode in the " +
                    "Play Store build."
            )
            LegalSection(
                title = "Parent responsibility",
                body = "You must only install KidFort on a child's phone with proper authority, for example as the child's parent or " +
                    "legal guardian, and you must tell the child that protection is on. You are responsible for the rules you set, " +
                    "the PIN you choose, and keeping the PIN safe. If you forget the PIN, the app cannot recover it for you in this build."
            )
            LegalSection(
                title = "Subscriptions and purchases",
                body = "KidFort shows Basic, Premium Family and Premium Plus plans. Purchases are not available in the app yet: " +
                    "Google Play Billing is not wired, no price is set, and tapping a plan grants nothing and takes no payment. " +
                    "When purchases go live, the price shown in Google Play at the time of purchase applies, and Play handles " +
                    "payment, refunds and cancellation under Play's own terms."
            )
            LegalSection(
                title = "Updates",
                body = "New versions are delivered as a new APK from the owner, or through Google Play once KidFort is listed there. " +
                    "The app shows the installed version in Settings and checks for a newer version when you ask it to. An update " +
                    "is never installed silently: Android's own installer shows the install screen first."
            )
            LegalSection(
                title = "Changes to the app and these terms",
                body = "Features may change as the app is developed, and these terms may be updated. The current text is always " +
                    "shown here in the app. Continuing to use KidFort after a change means you accept the changed terms."
            )
            Text(
                "Last updated: 29 November 2026. Owner: MinusFlow.",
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
