package com.task4money.smartbot

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.provider.Settings
import android.view.View
import android.widget.*

class MainActivity : Activity() {
    private lateinit var packageInput: EditText
    private lateinit var manualPrepareButton: Button
    private lateinit var manualCheckButton: Button
    private lateinit var statusText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("secure_settings", MODE_PRIVATE)
        TaskAccessibilityService.allowedPackage = prefs.getString("allowed_package", "") ?: ""
        TaskAccessibilityService.autoPrepare = prefs.getBoolean("auto_prepare", true)
        TaskAccessibilityService.autoCheck = prefs.getBoolean("auto_check", false)

        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(32, 28, 32, 24) }
        layout.addView(TextView(this).apply { text = "Task4Money Smart Bot\n\nAutomation preferences"; textSize = 21f })
        layout.addView(TextView(this).apply { text = "\n1. Allowed app package"; textSize = 15f })
        packageInput = EditText(this).apply { hint = "Example: com.example.taskapp"; setSingleLine(true); setText(prefs.getString("allowed_package", "") ?: "") }
        layout.addView(packageInput)
        layout.addView(Button(this).apply {
            text = "Save allowed app"
            setOnClickListener {
                val pkg = packageInput.text.toString().trim()
                if (pkg.isBlank() || !pkg.matches(Regex("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+"))) Toast.makeText(this@MainActivity, "Enter a valid app package name.", Toast.LENGTH_LONG).show()
                else { prefs.edit().putString("allowed_package", pkg).apply(); TaskAccessibilityService.allowedPackage = pkg; Toast.makeText(this@MainActivity, "Allowed app saved.", Toast.LENGTH_SHORT).show() }
            }
        })

        layout.addView(TextView(this).apply { text = "\n2. Comment preparation mode"; textSize = 16f })
        val prepareGroup = addModeGroup(layout, prefs.getBoolean("auto_prepare", true), "Auto: prepare one comment when a comment field appears", "Manual: prepare only when I tap the button") { auto ->
            prefs.edit().putBoolean("auto_prepare", auto).apply(); TaskAccessibilityService.autoPrepare = auto
            manualPrepareButton.visibility = if (auto) View.GONE else View.VISIBLE
        }
        manualPrepareButton = Button(this).apply {
            text = "Prepare one comment (Manual)"
            setOnClickListener { val ok = TaskAccessibilityService.requestPrepare(); Toast.makeText(this@MainActivity, if (ok) "One comment prepared for review." else "Comment field not found in the allowed app.", Toast.LENGTH_LONG).show() }
        }
        layout.addView(manualPrepareButton)
        manualPrepareButton.visibility = if (prefs.getBoolean("auto_prepare", true)) View.GONE else View.VISIBLE

        layout.addView(TextView(this).apply { text = "\n3. Comment posting mode"; textSize = 16f })
        addModeGroup(layout, prefs.getBoolean("auto_post_approval", true), "Auto: queue the reviewed comment and ask me to approve each post", "Manual: I decide when to tap Post") { auto -> prefs.edit().putBoolean("auto_post_approval", auto).apply() }
        layout.addView(Button(this).apply {
            text = "Approve & Post this one comment"
            setOnClickListener { val ok = TaskAccessibilityService.requestPost(); Toast.makeText(this@MainActivity, if (ok) "Approved comment posted." else "Post button not found in the allowed app.", Toast.LENGTH_LONG).show() }
        })
        layout.addView(TextView(this).apply { text = "Auto mode never publishes repeatedly in the background: every public comment still needs this separate approval."; textSize = 12f })

        layout.addView(TextView(this).apply { text = "\n4. Task check mode"; textSize = 16f })
        addModeGroup(layout, prefs.getBoolean("auto_check", false), "Auto: tap an exact visible Check / Verify control once per appearance", "Manual: check only when I tap the button") { auto ->
            prefs.edit().putBoolean("auto_check", auto).apply(); TaskAccessibilityService.autoCheck = auto; TaskAccessibilityService.resetCheckLatch(); manualCheckButton.visibility = if (auto) View.GONE else View.VISIBLE
        }
        manualCheckButton = Button(this).apply { text = "Check completed task (Manual)"; setOnClickListener { val ok = TaskAccessibilityService.requestCheck(); Toast.makeText(this@MainActivity, if (ok) "Check tapped." else "Check button not found in the allowed app.", Toast.LENGTH_LONG).show() } }
        layout.addView(manualCheckButton)
        manualCheckButton.visibility = if (prefs.getBoolean("auto_check", false)) View.GONE else View.VISIBLE

        layout.addView(TextView(this).apply { text = "\n5. Resend / retry handling"; textSize = 16f })
        addModeGroup(layout, prefs.getBoolean("auto_resend_notice", true), "Auto: detect Resend / Try again and show a warning only", "Manual: do not monitor; I handle retries myself") { auto -> prefs.edit().putBoolean("auto_resend_notice", auto).apply(); TaskAccessibilityService.autoResendNotice = auto }
        layout.addView(TextView(this).apply { text = "For safety, the bot never clicks Resend automatically. Check the result first to avoid duplicate actions."; textSize = 12f })

        layout.addView(Button(this).apply { text = "Open Accessibility Settings"; setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) } })
        layout.addView(Button(this).apply {
            text = "Start helper"
            setOnClickListener {
                val pkg = prefs.getString("allowed_package", "") ?: ""
                if (pkg.isBlank()) Toast.makeText(this@MainActivity, "Save the allowed app first.", Toast.LENGTH_LONG).show()
                else { TaskAccessibilityService.allowedPackage = pkg; TaskAccessibilityService.autoPrepare = prefs.getBoolean("auto_prepare", true); TaskAccessibilityService.autoCheck = prefs.getBoolean("auto_check", false); TaskAccessibilityService.autoResendNotice = prefs.getBoolean("auto_resend_notice", true); TaskAccessibilityService.enabled = true; statusText.text = "Status: Running — restricted to $pkg"; Toast.makeText(this@MainActivity, "Helper started.", Toast.LENGTH_SHORT).show() }
            }
        })
        layout.addView(Button(this).apply { text = "Stop helper"; setOnClickListener { TaskAccessibilityService.enabled = false; statusText.text = "Status: Stopped"; Toast.makeText(this@MainActivity, "Helper stopped.", Toast.LENGTH_SHORT).show() } })
        statusText = TextView(this).apply { text = if (TaskAccessibilityService.enabled) "Status: Running" else "Status: Stopped"; textSize = 14f }
        layout.addView(statusText)
        layout.addView(TextView(this).apply { text = "\nHow it works\n• Each section has its own Auto / Manual setting.\n• Auto comment preparation inserts one draft and pauses for review.\n• Every public post requires a separate approval tap, in either mode.\n• Auto Check taps an exact visible Check / Verify / Submit task control once per appearance, only in the allowed app.\n• Auto Resend mode only warns; it never retries or taps Resend.\n• Android Accessibility is a powerful permission. The app filter narrows scope but is not a guarantee of total device security."; textSize = 13f })
        setContentView(ScrollView(this).apply { addView(layout) })
    }

    private fun addModeGroup(layout: LinearLayout, autoSelected: Boolean, autoLabel: String, manualLabel: String, changed: (Boolean) -> Unit): RadioGroup {
        val group = RadioGroup(this).apply { orientation = RadioGroup.VERTICAL }
        val auto = RadioButton(this).apply { id = View.generateViewId(); text = autoLabel }
        val manual = RadioButton(this).apply { id = View.generateViewId(); text = manualLabel }
        group.addView(auto); group.addView(manual); group.check(if (autoSelected) auto.id else manual.id)
        group.setOnCheckedChangeListener { _, id -> changed(id == auto.id) }
        layout.addView(group)
        return group
    }
}
