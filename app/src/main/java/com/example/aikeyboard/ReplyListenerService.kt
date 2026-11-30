package com.example.aikeyboard

import android.app.Notification
import android.app.RemoteInput
import android.content.Intent
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Android keyboards cannot see incoming chats. Auto-reply therefore works through
 * notifications: read the message, generate a reply, fire the notification's inline-reply action.
 */
class ReplyListenerService : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lastReplyAt = HashMap<String, Long>()
    private val myReplies = ArrayDeque<String>()

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val prefs = Prefs(this)
        if (!prefs.autoReply || sbn.packageName !in prefs.autoPackages) return

        val n = sbn.notification
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        val ex = n.extras

        // Skip group chats
        if (ex.getBoolean("android.isGroupConversation")) return
        if (ex.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE) != null) return

        val sender = ex.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: return
        val latest = ex.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: return
        if (latest in myReplies) return // don't answer our own echo

        val action = n.actions?.firstOrNull { it.remoteInputs?.isNotEmpty() == true } ?: return

        val key = "${sbn.packageName}|$sender"
        val now = System.currentTimeMillis()
        if (now - (lastReplyAt[key] ?: 0L) < prefs.cooldownSec * 1000L) return
        lastReplyAt[key] = now

        val history = buildHistory(ex, sender, latest)

        scope.launch {
            try {
                val reply = AiClient.complete(
                    this@ReplyListenerService,
                    Prompts.autoReply(prefs.autoTone, prefs.autoLength, prefs.persona),
                    history
                )
                if (reply.isBlank() || reply.trim().equals("SKIP", ignoreCase = true)) return@launch
                send(action, reply)
                myReplies.addLast(reply); if (myReplies.size > 30) myReplies.removeFirst()
            } catch (_: Exception) { /* fail silently; never spam the contact */ }
        }
    }

    private fun buildHistory(ex: Bundle, sender: String, latest: String): String {
        val msgs = ex.getParcelableArray(Notification.EXTRA_MESSAGES)
        val lines = if (msgs != null) {
            Notification.MessagingStyle.Message.getMessagesFromBundleArray(msgs).takeLast(6)
                .map { "${it.senderPerson?.name ?: sender}: ${it.text}" }
        } else listOf("$sender: $latest")
        return "Recent messages in this chat (oldest first):\n" + lines.joinToString("\n") +
            "\n\nWrite the owner's reply to the last message."
    }

    private fun send(action: Notification.Action, reply: String) {
        val inputs = action.remoteInputs ?: return
        val intent = Intent()
        val results = Bundle()
        inputs.forEach { results.putCharSequence(it.resultKey, reply) }
        RemoteInput.addResultsToIntent(inputs, intent, results)
        action.actionIntent.send(this, 0, intent)
    }

    override fun onDestroy() { scope.cancel(); super.onDestroy() }
}
