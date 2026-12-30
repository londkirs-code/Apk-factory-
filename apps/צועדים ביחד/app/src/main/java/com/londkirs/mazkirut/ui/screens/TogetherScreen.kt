package com.londkirs.mazkirut.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.londkirs.mazkirut.data.model.Person
import com.londkirs.mazkirut.data.model.PersonStatus
import com.londkirs.mazkirut.data.sync.ShareManager
import com.londkirs.mazkirut.ui.viewmodel.MainViewModel
import com.londkirs.mazkirut.util.Members

/** "ביחד": people I am connected to, requests, shared lists, and what happened lately. */
@Composable
fun TogetherScreen(
    contentPadding: PaddingValues,
    vm: MainViewModel,
    onOpenAccount: () -> Unit,
    onOpenList: (Long) -> Unit,
    toast: (String) -> Unit,
) {
    val user by vm.user.collectAsStateWithLifecycle()
    val people by vm.people.collectAsStateWithLifecycle()
    val activity by vm.activity.collectAsStateWithLifecycle()
    val handoffs by vm.handoffs.collectAsStateWithLifecycle()
    val lists by vm.lists.collectAsStateWithLifecycle()
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    var confirmDisconnect by remember { mutableStateOf<Person?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (user == null) {
            SignedOut(vm.shareConfigured, onOpenAccount)
            return@Column
        }
        val me = user!!.uid

        val asking = people.filter { it.status == PersonStatus.ASKED_ME.name }
        if (asking.isNotEmpty()) {
            Header("בקשות חיבור")
            asking.forEach { p ->
                Panel {
                    Text("${p.name.ifBlank { p.email }} רוצה להתחבר איתך", style = MaterialTheme.typography.titleMedium)
                    if (p.email.isNotBlank() && p.name.isNotBlank()) Small(p.email)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { vm.acceptPerson(p) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("לאשר") }
                        OutlinedButton(onClick = { vm.disconnect(p) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("לא עכשיו") }
                    }
                }
            }
        }

        val shared = lists.filter { it.shared }
        Header("רשימות משותפות")
        if (shared.isEmpty()) Small("עוד אין. ברשימה: ⋮ ← \"שיתוף עם אנשים\". או בכל משימה: \"שתף\".")
        shared.forEach { l ->
            val open = tasks.count { it.listId == l.id && !it.done }
            val others = Members.decode(l.members).filterKeys { it != me }.values.map { Members.shortName(it) }
            Panel(onClick = { onOpenList(l.id) }) {
                Text(l.name, style = MaterialTheme.typography.titleMedium)
                Small((if (others.isEmpty()) "" else others.joinToString(", ") + " · ") + "$open פתוחות")
            }
        }

        val connected = people.filter { it.status == PersonStatus.ACCEPTED.name }
        val waiting = people.filter { it.status == PersonStatus.I_ASKED.name }
        Header("אנשים")
        if (connected.isEmpty() && waiting.isEmpty()) Small("מתחברים לפי מייל, והחיבור נוצר רק אחרי שהשני מאשר.")
        connected.forEach { p ->
            val fromMe = handoffs.count { it.peerUid == p.uid && it.outgoing && !it.done }
            val toMe = handoffs.count { it.peerUid == p.uid && !it.outgoing && !it.done }
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(p.name.ifBlank { p.email }, style = MaterialTheme.typography.titleMedium)
                        Small("$fromMe ממני · $toMe אליי")
                    }
                    TextButton(onClick = { confirmDisconnect = p }, modifier = Modifier.heightIn(min = 48.dp)) { Text("ניתוק") }
                }
            }
        }
        waiting.forEach { p ->
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(p.name.ifBlank { p.email }, style = MaterialTheme.typography.titleMedium)
                        Small("ממתין לאישור")
                    }
                    TextButton(onClick = { vm.disconnect(p) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("ביטול") }
                }
            }
        }
        Invite(vm, toast)

        if (activity.isNotEmpty()) {
            Header("פעילות אחרונה")
            activity.take(15).forEach { a ->
                Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                    Text(a.text, style = MaterialTheme.typography.bodyLarge)
                    Small(com.londkirs.mazkirut.util.TaskHistory.stamp(a.at))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Small("כשהאפליקציה פתוחה אצל השני, מה ששלחת מגיע מיד. כשהיא סגורה, תוך כרבע שעה.")
        Spacer(Modifier.height(16.dp))
    }

    confirmDisconnect?.let { p ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmDisconnect = null },
            title = { Text("להתנתק מ${Members.shortName(p.name)}?") },
            text = { Text("לא תוכלו לשלוח זה לזה משימות. רשימות משותפות נשארות עד שיוצאים מהן.") },
            confirmButton = { TextButton(onClick = { vm.disconnect(p); confirmDisconnect = null }) { Text("ניתוק", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { confirmDisconnect = null }) { Text("ביטול") } },
        )
    }
}

@Composable
private fun Invite(vm: MainViewModel, toast: (String) -> Unit) {
    var email by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    Panel {
        Text("להזמין לפי מייל", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = email, onValueChange = { email = it }, singleLine = true,
            label = { Text("המייל שאיתו הוא נכנס לצועדים ביחד") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            enabled = !busy && Members.looksLikeEmail(email),
            onClick = {
                busy = true
                vm.invite(email) { r ->
                    busy = false
                    toast(
                        when (r) {
                            ShareManager.InviteResult.Sent -> "נשלחה בקשת חיבור".also { email = "" }
                            ShareManager.InviteResult.NotFound -> "המייל הזה עוד לא נכנס לצועדים ביחד. אחרי שייכנס פעם אחת, אפשר להזמין."
                            ShareManager.InviteResult.Self -> "זה המייל שלך"
                            ShareManager.InviteResult.Already -> "כבר מחוברים, או שיש בקשה פתוחה"
                            is ShareManager.InviteResult.Failed -> "לא הצליח: ${r.message}"
                        }
                    )
                }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) { Text(if (busy) "שולח…" else "לשלוח בקשת חיבור") }
    }
}

@Composable
private fun SignedOut(configured: Boolean, onOpenAccount: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Outlined.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(72.dp))
        Spacer(Modifier.height(16.dp))
        Text("ביחד", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(8.dp))
        Text(
            "רשימות משותפות, העברת משימות למישהו קרוב, והקפצת התראה. בשביל זה נכנסים לחשבון Google, ומתחברים לאנשים לפי מייל.",
            style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Spacer(Modifier.height(16.dp))
        if (configured) Button(onClick = onOpenAccount, modifier = Modifier.heightIn(min = 48.dp)) { Text("לכניסה לחשבון") }
        else Text(
            "הכניסה עוד לא הוגדרה באפליקציה הזו.", style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun Header(text: String) {
    Text(
        text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 12.dp).semantics { heading() },
    )
}

@Composable
private fun Small(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Panel(onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().let { if (onClick != null) it.clickable(onClick = onClick) else it },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { content() }
    }
}
