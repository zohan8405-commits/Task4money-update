package com.task4money.smartbot

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.os.Bundle
import android.widget.Toast
import kotlin.random.Random

class TaskAccessibilityService : AccessibilityService() {
    companion object {
        @Volatile var enabled = false
        @Volatile var autoCheck = false
        @Volatile var autoPrepare = true
        @Volatile var autoResendNotice = true
        @Volatile var allowedPackage: String = ""
        @Volatile private var current: TaskAccessibilityService? = null
        fun requestPrepare(): Boolean = current?.prepareOneComment() ?: false
        fun requestPost(): Boolean = current?.performNamedAction(listOf("Post", "Submit", "Publish")) ?: false
        fun requestCheck(): Boolean = current?.performNamedAction(listOf("Check", "Verify", "Submit task")) ?: false
        fun resetCheckLatch() { current?.checkTappedForCurrentAppearance = false }
    }

    private val comments = listOf(
        "Bohat hi khoob 🔥", "Kya zabardast baat 😍", "Superb work yar 👏",
        "Aap ne dil khush kiya ❤️", "Bohat hi zabardast ✨", "Iski full vibe hai 🔥",
        "MashaAllah bohat pyara 😍", "Ye to next level 👌", "Ye bohat pyara laga 💯",
        "Keep doing great bro 🔥"
    )
    private var prepared = false
    private var lastActionAt = 0L
    private var resendNoticeShown = false
    @Volatile var checkTappedForCurrentAppearance = false

    override fun onServiceConnected() {
        super.onServiceConnected()
        current = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val allowed = allowedPackage
        if (allowed.isBlank() || event.packageName?.toString() != allowed) return
        val root = rootInActiveWindow ?: return
        if (root.packageName?.toString() != allowed) return

        val resendVisible = findText(root, listOf("Resend", "Try again")) != null
        if (autoResendNotice && resendVisible && !resendNoticeShown) {
            resendNoticeShown = true
            Toast.makeText(this, "Resend option detected. Review before retrying to avoid duplicate comments.", Toast.LENGTH_LONG).show()
        } else if (!resendVisible) {
            resendNoticeShown = false
        }

        if (!enabled) return
        val now = System.currentTimeMillis()
        if (now - lastActionAt < 1200) return

        // Auto Check is opt-in and limited to an exact visible control in the allowed app.
        val checkTarget = findText(root, listOf("Check", "Verify", "Submit task"))
        if (autoCheck) {
            if (checkTarget == null) {
                checkTappedForCurrentAppearance = false
            } else if (!checkTappedForCurrentAppearance && checkTarget.isEnabled) {
                if (checkTarget.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    checkTappedForCurrentAppearance = true
                    lastActionAt = now
                    Toast.makeText(this, "Visible Check control tapped once.", Toast.LENGTH_SHORT).show()
                }
            }
        }

        if (autoPrepare && !prepared) {
            prepareOneComment()
            lastActionAt = now
        }
    }

    fun prepareOneComment(): Boolean {
            if (prepared) return false
            val root = rootInActiveWindow ?: return false
            if (root.packageName?.toString() != allowedPackage) return false
            val entry = findText(root, listOf("Add a comment", "Write a comment", "Comment"))
            if (entry != null) {
                entry.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                val edit = findEditable(rootInActiveWindow ?: root)
                if (edit != null) {
                    val chosen = comments[Random.nextInt(comments.size)]
                    val args = Bundle().apply {
                        putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, chosen)
                    }
                    if (edit.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)) {
                        prepared = true
                        Toast.makeText(this, "Comment prepared. Review it, then approve this post separately.", Toast.LENGTH_LONG).show()
                        return true
                    }
                }
                lastActionAt = System.currentTimeMillis()
            } else {
                findScrollable(root)?.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
                lastActionAt = System.currentTimeMillis()
            }
            return false
    }

    fun performNamedAction(labels: List<String>): Boolean {
        val allowed = allowedPackage
        if (allowed.isBlank()) return false
        val root = rootInActiveWindow ?: return false
        if (root.packageName?.toString() != allowed) return false
        val target = findText(root, labels) ?: return false
        val clicked = target.isEnabled && target.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        if (clicked && labels.any { it == "Post" || it == "Submit" || it == "Publish" }) {
            prepared = false
            resendNoticeShown = false
        }
        if (clicked && labels.any { it == "Check" || it == "Verify" || it == "Submit task" }) {
            checkTappedForCurrentAppearance = true
        }
        return clicked
    }

    private fun findText(node: AccessibilityNodeInfo, labels: List<String>): AccessibilityNodeInfo? {
        val text = node.text?.toString()?.trim()?.lowercase().orEmpty()
        val desc = node.contentDescription?.toString()?.trim()?.lowercase().orEmpty()
        if (labels.any { text == it.lowercase() || desc == it.lowercase() }) return node
        for (i in 0 until node.childCount) {
            val found = node.getChild(i)?.let { findText(it, labels) }
            if (found != null) return found
        }
        return null
    }

    private fun findEditable(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (node.isEditable && node.isEnabled) return node
        for (i in 0 until node.childCount) {
            val found = node.getChild(i)?.let { findEditable(it) }
            if (found != null) return found
        }
        return null
    }

    private fun findScrollable(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (node.isScrollable && node.isEnabled) return node
        for (i in 0 until node.childCount) {
            val found = node.getChild(i)?.let { findScrollable(it) }
            if (found != null) return found
        }
        return null
    }

    override fun onInterrupt() { enabled = false }
    override fun onDestroy() {
        if (current === this) current = null
        super.onDestroy()
    }
}
