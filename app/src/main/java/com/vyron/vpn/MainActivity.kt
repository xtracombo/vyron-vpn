package com.vyron.vpn

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.*

class MainActivity : Activity() {

    private val bg = Color.rgb(10, 17, 32)
    private val panel = Color.rgb(19, 30, 49)
    private val blue = Color.rgb(40, 145, 255)
    private val white = Color.WHITE
    private val muted = Color.rgb(150, 165, 185)

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun shape(color: Int, radius: Int): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }
    }

    private fun text(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean = false
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(null, Typeface.BOLD)
        }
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
            orientation = LinearLayout.HORIZONTAL
        }

        val logo = text("V", 28f, blue, true)
        header.addView(logo)

        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), 0, 0, 0)
        }

        brand.addView(text("VYRON VPN", 20f, white, true))
        brand.addView(text("YOUR CONNECTION, YOUR FREEDOM", 9f, muted))

        header.addView(brand)
        root.addView(header)

        val line = View(this).apply {
            setBackgroundColor(Color.rgb(35, 50, 72))
        }

        val lineParams = LinearLayout.LayoutParams(
            -1, dp(1)
        ).apply {
            topMargin = dp(22)
            bottomMargin = dp(25)
        }

        root.addView(line, lineParams)

        val statusTitle = text("CONNECTION STATUS", 12f, muted, true)
        statusTitle.gravity = Gravity.CENTER
        root.addView(statusTitle)

        val status = text("DISCONNECTED", 19f, Color.rgb(255, 170, 80), true)
        status.gravity = Gravity.CENTER

        val statusParams = LinearLayout.LayoutParams(-1, -2)
        statusParams.topMargin = dp(9)
        root.addView(status, statusParams)

        val circle = FrameLayout(this).apply {
            background = shape(Color.rgb(20, 44, 75), 120)
            elevation = dp(8).toFloat()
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

        val circleParams = LinearLayout.LayoutParams(
            dp(205), dp(205)
        ).apply {
            gravity = Gravity.CENTER
            topMargin = dp(32)
            bottomMargin = dp(20)
        }

        root.addView(circle, circleParams)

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
        }

        serverCard.addView(text("SELECT SERVER", 11f, muted, true))

        val serverName = text("No server selected", 16f, white, true)
        val serverParams = LinearLayout.LayoutParams(-1, -2)
        serverParams.topMargin = dp(9)
        serverCard.addView(serverName, serverParams)

        val serverHint = text("Import your VPN configuration", 11f, muted)
        val hintParams = LinearLayout.LayoutParams(-1, -2)
        hintParams.topMargin = dp(5)
        serverCard.addView(serverHint, hintParams)

        val cardParams = LinearLayout.LayoutParams(-1, -2)
        cardParams.topMargin = dp(28)
        root.addView(serverCard, cardParams)

        val importButton = TextView(this).apply {
            text = "+  IMPORT CONFIGURATION"
            textSize = 13f
            setTextColor(blue)
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            background = shape(Color.rgb(22, 42, 67), 14)
            setPadding(dp(12), dp(17), dp(12), dp(17))
        }

        val importParams = LinearLayout.LayoutParams(-1, -2)
        importParams.topMargin = dp(14)
        root.addView(importButton, importParams)

        val footer = text(
            "VYRON VPN  •  VERSION 1.0",
            10f, muted
        )
        footer.gravity = Gravity.CENTER

        val footerParams = LinearLayout.LayoutParams(-1, -2)
        footerParams.topMargin = dp(25)
        root.addView(footer, footerParams)

        connectButton.setOnClickListener {
            Toast.makeText(
                this,
                "VPN engine belum dipasang.",
                Toast.LENGTH_SHORT
            ).show()
        }

        importButton.setOnClickListener {
            Toast.makeText(
                this,
                "Fitur import konfigurasi akan dibuat berikutnya.",
                Toast.LENGTH_SHORT
            ).show()
        }

        setContentView(root)
    }
}
