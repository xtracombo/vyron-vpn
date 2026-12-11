package com.vyron.vpn

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.*
import android.net.Uri
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : Activity() {

    private val bg = Color.rgb(10, 17, 32)
    private val panel = Color.rgb(19, 30, 49)
    private val blue = Color.rgb(40, 145, 255)
    private val white = Color.WHITE
    private val muted = Color.rgb(150, 165, 185)

    private val prefs by lazy {
        getSharedPreferences("vyron_config", MODE_PRIVATE)
    }

    private lateinit var serverName: TextView
    private lateinit var serverHint: TextView

    private var selectedIndex = 0

    private fun dp(v: Int) =
        (v * resources.displayMetrics.density).toInt()

    private fun shape(color: Int, radius: Int) =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }

    private fun text(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean = false
    ) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) setTypeface(null, Typeface.BOLD)
    }

    private fun configs(): JSONArray {
        return try {
            JSONArray(prefs.getString("servers", "[]"))
        } catch (e: Exception) {
            JSONArray()
        }
    }

    private fun saveConfigs(data: JSONArray) {
        prefs.edit()
            .putString("servers", data.toString())
            .apply()
        updateServer()
    }

    private fun updateServer() {
        val data = configs()

        if (data.length() == 0) {
            serverName.text = "No server selected"
            serverHint.text = "Import your VPN configuration"
            selectedIndex = 0
            return
        }

        selectedIndex = prefs.getInt("selected", 0)
            .coerceIn(0, data.length() - 1)

        val item = data.optJSONObject(selectedIndex)
        serverName.text = item?.optString("name", "Server") ?: "Server"
        serverHint.text = item?.optString("type", "VPN") ?: "VPN"
    }

    private fun parseConfig(link: String): JSONObject? {
        val value = link.trim()
        if (!value.contains("://")) return null

        val scheme = value.substringBefore("://").lowercase()

        val supported = listOf(
            "vmess", "vless", "trojan", "ss", "shadowsocks"
        )

        if (scheme !in supported) return null

        var name = "My Server"
        var host = ""
        var port = 0

        try {
            if (scheme == "vmess") {
                val payload = value.substringAfter("://")
                    .substringBefore("#")
                    .trim()

                val decoded = try {
                    String(Base64.decode(payload, Base64.DEFAULT))
                } catch (e: Exception) {
                    String(Base64.decode(payload, Base64.URL_SAFE))
                }

                val json = JSONObject(decoded)

                host = json.optString("add")
                port = json.optInt("port")
                name = json.optString("ps", "VMess Server")

                if (host.isBlank() || json.optString("id").isBlank()) {
                    return null
                }
            } else {
                val uri = Uri.parse(value)
                host = uri.host ?: ""

                port = uri.port

                name = Uri.decode(uri.fragment ?: "")
                    .ifBlank { "${scheme.uppercase()} Server" }
            }

            if (scheme != "vmess" && scheme != "ss") {
                if (host.isBlank() || port !in 1..65535) {
                    return null
                }
            }

            if (scheme == "ss" || scheme == "shadowsocks") {
                name = name.ifBlank { "Shadowsocks Server" }
            }

            return JSONObject().apply {
                put("name", name)
                put("type", scheme.uppercase())
                put("link", value)
                put("host", host)
                put("port", port)
            }

        } catch (e: Exception) {
            return null
        }
    }

    private fun importConfig() {
        val input = EditText(this).apply {
            hint = "Paste VMess / VLESS / Trojan / SS link"
            setTextColor(white)
            setHintTextColor(muted)
            textSize = 14f
            setPadding(dp(14), dp(12), dp(14), dp(12))
            minLines = 3
            maxLines = 5
            gravity = Gravity.TOP
            background = shape(panel, 12)
        }

        AlertDialog.Builder(this)
            .setTitle("Import Configuration")
            .setMessage("Paste your VPN configuration link below.")
            .setView(input)
            .setNegativeButton("CANCEL", null)
            .setPositiveButton("IMPORT", null)
            .create()
            .apply {
                setOnShowListener {
                    getButton(AlertDialog.BUTTON_POSITIVE)
                        .setOnClickListener {
                            val config = parseConfig(
                                input.text.toString()
                            )

                            if (config == null) {
                                Toast.makeText(
                                    this@MainActivity,
                                    "Invalid configuration link",
                                    Toast.LENGTH_LONG
                                ).show()
                                return@setOnClickListener
                            }

                            val data = configs()
                            val link = config.optString("link")

                            for (i in 0 until data.length()) {
                                if (data.optJSONObject(i)
                                        ?.optString("link") == link) {
                                    Toast.makeText(
                                        this@MainActivity,
                                        "Configuration already exists",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    return@setOnClickListener
                                }
                            }

                            data.put(config)
                            saveConfigs(data)

                            if (data.length() == 1) {
                                prefs.edit().putInt("selected", 0).apply()
                                updateServer()
                            }

                            Toast.makeText(
                                this@MainActivity,
                                "Configuration imported!",
                                Toast.LENGTH_SHORT
                            ).show()

                            dismiss()
                        }
                }
                show()
            }
    }

    private fun selectServer() {
        val data = configs()

        if (data.length() == 0) {
            importConfig()
            return
        }

        val names = Array(data.length()) { i ->
            val item = data.optJSONObject(i)
            "${item?.optString("name")}  (${item?.optString("type")})"
        }

        AlertDialog.Builder(this)
            .setTitle("Select Server")
            .setItems(names) { _, which ->
                prefs.edit().putInt("selected", which).apply()
                updateServer()

                Toast.makeText(
                    this,
                    "Server selected",
                    Toast.LENGTH_SHORT
                ).show()
            }
            .setPositiveButton("CLOSE", null)
            .show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = bg
        window.navigationBarColor = bg

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(25), dp(22), dp(20))
            setBackgroundColor(bg)
        }

        val header = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
        }

        header.addView(text("V", 28f, blue, true))

        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), 0, 0, 0)
        }

        brand.addView(text("VYRON VPN", 20f, white, true))
        brand.addView(
            text("YOUR CONNECTION, YOUR FREEDOM", 9f, muted)
        )

        header.addView(brand)
        root.addView(header)

        val line = TextView(this).apply {
            setBackgroundColor(Color.rgb(35, 50, 72))
        }

        root.addView(line, LinearLayout.LayoutParams(-1, dp(1)).apply {
            topMargin = dp(22)
            bottomMargin = dp(25)
        })

        val statusTitle = text("CONNECTION STATUS", 12f, muted, true)
        statusTitle.gravity = Gravity.CENTER
        root.addView(statusTitle)

        val status = text("DISCONNECTED", 19f, Color.rgb(255, 170, 80), true)
        status.gravity = Gravity.CENTER

        root.addView(status, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(9)
        })

        val circle = FrameLayout(this).apply {
            background = shape(Color.rgb(20, 44, 75), 120)
        }

        val connectButton = TextView(this).apply {
            text = "CONNECT"
            textSize = 19f
            setTextColor(white)
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            background = shape(blue, 100)
        }

        circle.addView(
            connectButton,
            FrameLayout.LayoutParams(dp(145), dp(145), Gravity.CENTER)
        )

        root.addView(circle, LinearLayout.LayoutParams(
            dp(205), dp(205)
        ).apply {
            gravity = Gravity.CENTER
            topMargin = dp(32)
            bottomMargin = dp(20)
        })

        val info = text(
            "Your internet connection is not protected",
            12f, muted
        )
        info.gravity = Gravity.CENTER
        root.addView(info)

        val serverCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(15), dp(18), dp(15))
            background = shape(panel, 16)
            isClickable = true
            setOnClickListener { selectServer() }
        }

        serverCard.addView(text("SELECT SERVER", 11f, muted, true))

        serverName = text("No server selected", 16f, white, true)
        serverHint = text("Import your VPN configuration", 11f, muted)

        serverCard.addView(serverName, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(9)
        })

        serverCard.addView(serverHint, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(5)
        })

        root.addView(serverCard, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(28)
        })

        val importButton = TextView(this).apply {
            text = "+  IMPORT CONFIGURATION"
            textSize = 13f
            setTextColor(blue)
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            background = shape(Color.rgb(22, 42, 67), 14)
            setPadding(dp(12), dp(17), dp(12), dp(17))
            setOnClickListener { importConfig() }
        }

        root.addView(importButton, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(14)
        })

        val footer = text("VYRON VPN  •  VERSION 1.0", 10f, muted)
        footer.gravity = Gravity.CENTER

        root.addView(footer, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(25)
        })

        connectButton.setOnClickListener {
            Toast.makeText(
                this,
                "Xray VPN engine belum dipasang.",
                Toast.LENGTH_SHORT
            ).show()
        }

        setContentView(root)
        updateServer()
    }
}
