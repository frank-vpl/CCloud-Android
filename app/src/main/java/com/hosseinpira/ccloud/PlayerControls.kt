package com.hosseinpira.ccloud

import android.graphics.Color
import android.view.*
import android.widget.*

enum class Command {
    TOGGLE,
    PLAY,
    PAUSE,
    FORWARD,
    REWIND,
    NEXT,
    PREVIOUS,
    REVEAL,
    MUTE,
    BACK,
    CAPTIONS,
    FILL,
    FULL,
    STOP,
    NONE,
}

fun command(key: Int, hud: Boolean, onBar: Boolean, center: Boolean): Command =
    with(KeyEvent::class) {
        when (key) {
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
            KeyEvent.KEYCODE_HEADSETHOOK,
            KeyEvent.KEYCODE_SPACE -> Command.TOGGLE
            KeyEvent.KEYCODE_MEDIA_PLAY -> Command.PLAY
            KeyEvent.KEYCODE_MEDIA_PAUSE -> Command.PAUSE
            KeyEvent.KEYCODE_MEDIA_STOP -> Command.STOP
            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD,
            KeyEvent.KEYCODE_MEDIA_SKIP_FORWARD -> Command.FORWARD
            KeyEvent.KEYCODE_MEDIA_REWIND,
            KeyEvent.KEYCODE_MEDIA_SKIP_BACKWARD -> Command.REWIND
            KeyEvent.KEYCODE_MEDIA_NEXT,
            KeyEvent.KEYCODE_CHANNEL_UP -> Command.NEXT
            KeyEvent.KEYCODE_MEDIA_PREVIOUS,
            KeyEvent.KEYCODE_CHANNEL_DOWN -> Command.PREVIOUS
            KeyEvent.KEYCODE_DPAD_LEFT -> if (!hud || onBar) Command.REWIND else Command.NONE
            KeyEvent.KEYCODE_DPAD_RIGHT -> if (!hud || onBar) Command.FORWARD else Command.NONE
            KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_UP -> if (!hud) Command.REVEAL else Command.NONE
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_BUTTON_A,
            KeyEvent.KEYCODE_NUMPAD_ENTER -> if (!hud || center) Command.TOGGLE else Command.NONE
            KeyEvent.KEYCODE_BACK,
            KeyEvent.KEYCODE_ESCAPE,
            KeyEvent.KEYCODE_BUTTON_B -> Command.BACK
            KeyEvent.KEYCODE_M -> Command.MUTE
            KeyEvent.KEYCODE_C,
            KeyEvent.KEYCODE_CAPTIONS -> Command.CAPTIONS
            KeyEvent.KEYCODE_Z -> Command.FILL
            KeyEvent.KEYCODE_F,
            KeyEvent.KEYCODE_F11 -> Command.FULL
            else -> Command.NONE
        }
    }

fun Stage.slider(max: Int, value: Int, description: String, change: (Int) -> Unit) =
    SeekBar(this).apply {
        rtl()
        this.max = max
        progress = value
        contentDescription = description
        minimumHeight = dp(44)
        setOnSeekBarChangeListener(
            object : SeekBar.OnSeekBarChangeListener {
                override fun onStartTrackingTouch(v: SeekBar) {}

                override fun onStopTrackingTouch(v: SeekBar) {}

                override fun onProgressChanged(v: SeekBar, p: Int, user: Boolean) {
                    if (user) change(p)
                }
            }
        )
    }

fun Stage.subtitleStyle(update: () -> Unit) {
    var color = prefs.getInt("captionColor", WHITE)
    var scale = prefs.getFloat("captionScale", 1f)
    sheet("ظاهر زیرنویس") { d ->
        val preview =
            label("نمونهٔ زیرنویس فارسی", 20, color, true, 2).apply {
                gravity = Gravity.CENTER
                background = shape(BASE, 12)
            }
        add(preview, MATCH, dp(76))
        val title = label("", 14, muted)
        fun syncPreview() {
            preview.setTextColor(color)
            preview.textSize = 20 * scale
            title.text = "اندازه   ${(scale*100).toInt()}٪"
            prefs.edit().putInt("captionColor", color).putFloat("captionScale", scale).apply()
            update()
        }
        syncPreview()
        space(8)
        val palette =
            listOf(
                WHITE to "سفید",
                GOLD to "زرد",
                0xff65ffb9.toInt() to "سبز",
                Color.CYAN to "فیروزه‌ای",
                0xffff6699.toInt() to "صورتی",
                0xffff5555.toInt() to "قرمز",
                0xffff9830.toInt() to "نارنجی",
                0xffc6a0ff.toInt() to "بنفش",
            )
        val row = row()
        val values = intArrayOf(Color.red(color), Color.green(color), Color.blue(color))
        val bars = mutableListOf<SeekBar>()
        palette.forEach { (c, name) ->
            val swatch = frame().apply { contentDescription = name }
            swatch.layer(
                View(this@subtitleStyle).apply { background = shape(c, 16) },
                dp(25),
                dp(25),
            )
            focus(swatch, 0, 20) {
                color = c
                values[0] = Color.red(c)
                values[1] = Color.green(c)
                values[2] = Color.blue(c)
                bars.forEachIndexed { i, b -> b.progress = values[i] }
                syncPreview()
            }
            row.add(swatch, 0, dp(41), 1f)
        }
        add(row)
        add(title)
        add(
            slider(40, ((scale - .5f) * 20).toInt(), "اندازهٔ زیرنویس") {
                scale = .5f + it / 20f
                syncPreview()
            }
        )
        listOf("قرمز", "سبز", "آبی").forEachIndexed { i, name ->
            val line = row()
            line.add(label(name, 13, muted), dp(56))
            val v =
                slider(255, values[i], name) {
                    values[i] = it
                    color = Color.rgb(values[0], values[1], values[2])
                    syncPreview()
                }
            bars.add(v)
            line.add(v, 0, WRAP, 1f)
            add(line)
        }
        option(d, "انجام شد", Icon.Check, true) {}
    }
}
